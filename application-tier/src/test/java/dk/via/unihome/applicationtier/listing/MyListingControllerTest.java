package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher.NotificationsCreatedEvent;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingType;
import dk.via.unihome.generated.Unit;
import dk.via.unihome.generated.UpdateListingResponse;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MyListingController.class)
@Import({ListingServiceImpl.class, ListingValidator.class, HeaderCurrentUserProvider.class})
class MyListingControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ListingClient listingClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  @Test
  void returnsTheCallersListingsWithApartmentDetails() throws Exception {
    when(listingClient.getLandlordListings(7)).thenReturn(List.of(Listing.newBuilder()
        .setId(5).setLandlordId(7).setType(ListingType.BUILDING).setTitle("Kollegiehuset").setCity("Horsens")
        .addUnits(Unit.newBuilder().setName("2-room apartment").setNumberOfRooms(2).setQuantity(3)
            .addAllApartmentNumbers(List.of("1", "2", "3"))
            .setMonthlyRentOre(650000).setFixedUtilitiesOre(45000))
        .build()));

    mvc.perform(get("/api/my-listings").header("X-User-Id", 7))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].title").value("Kollegiehuset"))
        .andExpect(jsonPath("$[0].units[0].quantity").value(3))
        .andExpect(jsonPath("$[0].units[0].apartmentNumbers[2]").value("3"))
        .andExpect(jsonPath("$[0].units[0].monthlyTotal").value(6950.00));

    verify(listingClient).getLandlordListings(7);
  }

  @Test
  void aTenantIsRefusedWith403() throws Exception {
    when(listingClient.getLandlordListings(12)).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(get("/api/my-listings").header("X-User-Id", 12))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("Only landlords have posted listings."));
  }

  @Test
  void missingUserHeaderIs400() throws Exception {
    mvc.perform(get("/api/my-listings"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(listingClient);
  }

  private static final String EDIT_JSON = """
      {"landlordId": 999, "type": "APARTMENT", "title": "Renovated flat", "description": "New kitchen",
       "street": "Examplevej 1", "postalCode": "8700", "city": "Horsens", "country": "Denmark",
       "universityName": " VIA University College ", "universityDistanceKm": 2.5,
       "units": [{"id": 10, "name": "Entire apartment", "sizeM2": 50, "furnished": true, "numberOfRooms": 2,
                  "monthlyRent": 6500, "fixedUtilities": 400, "deposit": 19500, "quantity": 1,
                  "apartmentNumbers": [], "periods": [{"id": 100, "startDate": "2026-01-01", "endDate": "2027-01-01"}]}]}
      """;

  @Test
  void landlordEditsOwnListingKeepingIds() throws Exception {
    when(listingClient.updateListing(eq(7), any())).thenAnswer(call ->
        UpdateListingResponse.newBuilder().setListing(call.<Listing>getArgument(1)).build());

    mvc.perform(put("/api/my-listings/5").header("X-User-Id", 7)
            .contentType(MediaType.APPLICATION_JSON).content(EDIT_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("Renovated flat"))
        .andExpect(jsonPath("$.universityName").value("VIA University College"))
        .andExpect(jsonPath("$.universityDistanceKm").value(2.5));

    verify(notificationEvents, never()).notificationsCreated(any());

    var sent = ArgumentCaptor.forClass(Listing.class);
    verify(listingClient).updateListing(eq(7), sent.capture());
    assertEquals(5, sent.getValue().getId());
    assertEquals(10, sent.getValue().getUnits(0).getId());
    assertEquals(100, sent.getValue().getUnits(0).getPeriods(0).getId());
    assertEquals(650000, sent.getValue().getUnits(0).getMonthlyRentOre());
  }

  @Test
  void editThatFreesUpARentedListingPublishesTheNotifications() throws Exception {
    when(listingClient.updateListing(eq(7), any())).thenAnswer(call -> UpdateListingResponse.newBuilder()
        .setListing(call.<Listing>getArgument(1)).addAllNotifiedTenantIds(List.of(2, 4)).build());

    mvc.perform(put("/api/my-listings/5").header("X-User-Id", 7)
            .contentType(MediaType.APPLICATION_JSON).content(EDIT_JSON))
        .andExpect(status().isOk());

    verify(notificationEvents).notificationsCreated(new NotificationsCreatedEvent(5, List.of(2, 4)));
  }

  @Test
  void invalidEditIs400AndNotSent() throws Exception {
    mvc.perform(put("/api/my-listings/5").header("X-User-Id", 7)
            .contentType(MediaType.APPLICATION_JSON).content(EDIT_JSON.replace("Renovated flat", " ")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("title"));

    verify(listingClient, never()).updateListing(anyInt(), any());
  }

  @Test
  void editingSomeoneElsesListingIs404() throws Exception {
    when(listingClient.updateListing(eq(7), any())).thenThrow(Status.NOT_FOUND.asRuntimeException());

    mvc.perform(put("/api/my-listings/5").header("X-User-Id", 7)
            .contentType(MediaType.APPLICATION_JSON).content(EDIT_JSON))
        .andExpect(status().isNotFound());
  }

  @Test
  void editNotConfirmedIs503() throws Exception {
    when(listingClient.updateListing(eq(7), any())).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    mvc.perform(put("/api/my-listings/5").header("X-User-Id", 7)
            .contentType(MediaType.APPLICATION_JSON).content(EDIT_JSON))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void landlordDeletesOwnListing() throws Exception {
    mvc.perform(delete("/api/my-listings/5").header("X-User-Id", 7))
        .andExpect(status().isNoContent());

    verify(listingClient).deleteListing(7, 5);
  }

  @Test
  void deletingSomeoneElsesListingIs404() throws Exception {
    doThrow(Status.NOT_FOUND.asRuntimeException()).when(listingClient).deleteListing(7, 5);

    mvc.perform(delete("/api/my-listings/5").header("X-User-Id", 7))
        .andExpect(status().isNotFound());
  }

  @Test
  void tenantCannotDeleteIs403() throws Exception {
    doThrow(Status.PERMISSION_DENIED.asRuntimeException()).when(listingClient).deleteListing(12, 5);

    mvc.perform(delete("/api/my-listings/5").header("X-User-Id", 12))
        .andExpect(status().isForbidden());
  }

  @Test
  void deletingARentedListingIs409WithTheReason() throws Exception {
    doThrow(Status.FAILED_PRECONDITION.withDescription("This listing is rented until 2027-07-01, so it can't be changed or deleted.")
        .asRuntimeException()).when(listingClient).deleteListing(7, 5);

    mvc.perform(delete("/api/my-listings/5").header("X-User-Id", 7))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("This listing is rented until 2027-07-01, so it can't be changed or deleted."));
  }

  @Test
  void deleteWhenDataTierIsDownIs503() throws Exception {
    doThrow(Status.UNAVAILABLE.asRuntimeException()).when(listingClient).deleteListing(7, 5);

    mvc.perform(delete("/api/my-listings/5").header("X-User-Id", 7))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("The listing could not be confirmed as deleted."));
  }
}
