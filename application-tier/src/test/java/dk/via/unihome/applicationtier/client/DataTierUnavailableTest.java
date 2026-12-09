package dk.via.unihome.applicationtier.client;

import dk.via.unihome.applicationtier.auth.AuthController;
import dk.via.unihome.applicationtier.auth.AuthServiceImpl;
import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.lease.LeaseServiceImpl;
import dk.via.unihome.applicationtier.lease.MyLeaseController;
import dk.via.unihome.applicationtier.listing.ListingController;
import dk.via.unihome.applicationtier.listing.ListingServiceImpl;
import dk.via.unihome.applicationtier.listing.ListingValidator;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ListingController.class, AuthController.class, MyLeaseController.class})
@Import({ListingServiceImpl.class, ListingValidator.class, AuthServiceImpl.class, LeaseServiceImpl.class,
    HeaderCurrentUserProvider.class})
class DataTierUnavailableTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ListingClient listingClient;

  @MockitoBean
  private AccountClient accountClient;

  @MockitoBean
  private LeaseClient leaseClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  private void listingsFailWith(Status status) {
    when(listingClient.getListingsPage(anyInt(), anyInt(), anyString(), anyLong(), anyString()))
        .thenThrow(status.asRuntimeException());
  }

  @Test
  void browseHomesWhenDataTierIsDownIs503() throws Exception {
    listingsFailWith(Status.UNAVAILABLE);

    mvc.perform(get("/api/listings/page"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("The service is not available right now. Try again later."));
  }

  @Test
  void dataTierTooSlowIs503() throws Exception {
    listingsFailWith(Status.DEADLINE_EXCEEDED);

    mvc.perform(get("/api/listings/page"))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void otherDataTierErrorIsNotTurnedInto503() {
    listingsFailWith(Status.INTERNAL);

    assertThrows(Exception.class, () -> mvc.perform(get("/api/listings/page")));
  }

  @Test
  void myLeasesWhenDataTierIsDownIs503() throws Exception {
    when(leaseClient.getTenantLeases(2)).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    mvc.perform(get("/api/my-leases").header("X-User-Id", 2))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("The service is not available right now. Try again later."));
  }

  @Test
  void loginWhenDataTierIsDownIs503() throws Exception {
    when(accountClient.findAccount(any())).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\": \"anna@example.test\", \"password\": \"secret1\"}"))
        .andExpect(status().isServiceUnavailable());
  }
}
