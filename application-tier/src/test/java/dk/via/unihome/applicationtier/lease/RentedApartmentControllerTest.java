package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.generated.RentedApartment;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RentedApartmentController.class)
@Import({LeaseServiceImpl.class, HeaderCurrentUserProvider.class})
class RentedApartmentControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private LeaseClient leaseClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  @Test
  void landlordSeesWhoRentsWhat() throws Exception {
    when(leaseClient.getRentedApartments(3)).thenReturn(List.of(RentedApartment.newBuilder()
        .setPeriodId(8).setApartmentNumber("2").setTenantName("Anna Hansen")
        .setStartDate("2027-01-01").setEndDate("2027-03-31").build()));

    mvc.perform(get("/api/my-listings/rented-apartments").header("X-User-Id", 3))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].periodId").value(8))
        .andExpect(jsonPath("$[0].apartmentNumber").value("2"))
        .andExpect(jsonPath("$[0].tenantName").value("Anna Hansen"))
        .andExpect(jsonPath("$[0].startDate").value("2027-01-01"))
        .andExpect(jsonPath("$[0].endDate").value("2027-03-31"));
  }

  @Test
  void tenantIsForbidden() throws Exception {
    when(leaseClient.getRentedApartments(12)).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(get("/api/my-listings/rented-apartments").header("X-User-Id", 12))
        .andExpect(status().isForbidden());
  }

  @Test
  void requestWithoutUserIsRejected() throws Exception {
    mvc.perform(get("/api/my-listings/rented-apartments"))
        .andExpect(status().isBadRequest());
  }
}
