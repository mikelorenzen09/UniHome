package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.generated.Listing;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// POST /api/listings: the landlord is the signed-in user from the X-User-Id header, with the data tier mocked.
@WebMvcTest(ListingController.class)
@Import({ListingServiceImpl.class, ListingValidator.class, HeaderCurrentUserProvider.class})
class CreateListingControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ListingClient listingClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  // "landlordId" in the body is an old field: it must be ignored, not used as the landlord
  private static final String CREATE_JSON = """
      {"landlordId": 999, "type": "APARTMENT", "title": "Studio near VIA", "description": "Own kitchen",
       "street": "Examplevej 1", "postalCode": "8700", "city": "Horsens", "country": "Denmark",
       "units": [{"name": "Entire apartment", "sizeM2": 30, "furnished": true, "numberOfRooms": 1,
                  "monthlyRent": 5000, "fixedUtilities": 400, "deposit": 15000, "quantity": 1,
                  "apartmentNumbers": [], "periods": [{"startDate": "2099-01-01", "endDate": "2100-01-01"}]}]}
      """;

  @Test
  void landlordComesFromTheHeaderNotTheBody() throws Exception {
    when(listingClient.createListing(eq(7), any()))
        .thenAnswer(call -> ((Listing) call.getArgument(1)).toBuilder().setId(42).setLandlordId(7).build());

    mvc.perform(post("/api/listings").header("X-User-Id", 7)
            .contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(42))
        .andExpect(jsonPath("$.landlordId").value(7));

    verify(listingClient).createListing(eq(7), any());
  }

  @Test
  void withoutTheHeaderNothingIsCreated() throws Exception {
    mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
        .andExpect(status().isBadRequest());

    verify(listingClient, never()).createListing(anyInt(), any());
  }
}
