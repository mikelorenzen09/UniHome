package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingType;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// HTTP behaviour of the saved listings API, with the data tier (gRPC client) mocked.
@WebMvcTest(SavedListingController.class)
@Import({ListingServiceImpl.class, ListingValidator.class, HeaderCurrentUserProvider.class})
class SavedListingControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ListingClient listingClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  @Test
  void getReturnsTheCallersSavedListings() throws Exception {
    when(listingClient.getSavedListings(12)).thenReturn(List.of(Listing.newBuilder()
        .setId(3).setLandlordId(1).setType(ListingType.APARTMENT).setTitle("Room near VIA").setCity("Horsens").build()));

    mvc.perform(get("/api/saved-listings").header("X-User-Id", 12))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(3))
        .andExpect(jsonPath("$[0].title").value("Room near VIA"));
  }

  @Test
  void saveReturns204() throws Exception {
    mvc.perform(put("/api/saved-listings/3").header("X-User-Id", 12))
        .andExpect(status().isNoContent());

    verify(listingClient).saveListing(12, 3);
  }

  @Test
  void savingAnUnknownListingIs404() throws Exception {
    doThrow(Status.NOT_FOUND.asRuntimeException()).when(listingClient).saveListing(12, 99);

    mvc.perform(put("/api/saved-listings/99").header("X-User-Id", 12))
        .andExpect(status().isNotFound());
  }

  @Test
  void landlordIs403() throws Exception {
    doThrow(Status.PERMISSION_DENIED.asRuntimeException()).when(listingClient).saveListing(5, 3);
    when(listingClient.getSavedListings(5)).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(put("/api/saved-listings/3").header("X-User-Id", 5))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("Only tenants can save listings."));
    mvc.perform(get("/api/saved-listings").header("X-User-Id", 5))
        .andExpect(status().isForbidden());
  }

  @Test
  void unsaveReturns204() throws Exception {
    mvc.perform(delete("/api/saved-listings/3").header("X-User-Id", 12))
        .andExpect(status().isNoContent());

    verify(listingClient).unsaveListing(12, 3);
  }

  @Test
  void missingUserHeaderIs400() throws Exception {
    mvc.perform(put("/api/saved-listings/3"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(listingClient);
  }
}
