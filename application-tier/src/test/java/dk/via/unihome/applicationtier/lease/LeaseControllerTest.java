package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.generated.ApartmentStartDate;
import dk.via.unihome.generated.Lease;
import dk.via.unihome.generated.RentOption;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LeaseController.class)
@Import({LeaseServiceImpl.class, HeaderCurrentUserProvider.class})
class LeaseControllerTest {

  private static final String ACCEPTED = """
      {"periodId": 4, "apartmentNumber": "2", "contractAccepted": true}
      """;

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private LeaseClient leaseClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  @Test
  void rentOptionsTellWhenEachApartmentCanBeRented() throws Exception {
    when(leaseClient.getRentOptions(3)).thenReturn(List.of(RentOption.newBuilder()
        .setUnitId(10).setPeriodId(4).addApartmentNumbers("1").addApartmentNumbers("2")
        .addStartDates(ApartmentStartDate.newBuilder().setApartmentNumber("1").setStartDate("2027-01-01"))
        .addStartDates(ApartmentStartDate.newBuilder().setApartmentNumber("2").setStartDate("2027-03-31"))
        .build()));

    mvc.perform(get("/api/listings/3/rent-options"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].apartmentNumbers[1]").value("2"))
        .andExpect(jsonPath("$[0].startDates.1").value("2027-01-01"))
        .andExpect(jsonPath("$[0].startDates.2").value("2027-03-31"));
  }

  @Test
  void tenantRentsAndPaysDepositAndFirstMonth() throws Exception {
    when(leaseClient.rent(12, 3, 4, "2")).thenReturn(Lease.newBuilder()
        .setId(7).setPeriodId(4).setTenantId(12).setApartmentNumber("2")
        .setStartDate("2027-01-01").setEndDate("2027-07-01")
        .setMonthlyRentOre(500000).setFixedUtilitiesOre(50000).setDepositOre(1000000).build());

    mvc.perform(post("/api/listings/3/leases").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content(ACCEPTED))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(7))
        .andExpect(jsonPath("$.paidNow").value(15500.00));
  }

  @Test
  void contractMustBeAccepted() throws Exception {
    mvc.perform(post("/api/listings/3/leases").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"periodId\": 4, \"apartmentNumber\": \"2\", \"contractAccepted\": false}"))
        .andExpect(status().isBadRequest());

    verify(leaseClient, never()).rent(anyInt(), anyInt(), anyInt(), anyString());
  }

  @Test
  void landlordCannotRent() throws Exception {
    when(leaseClient.rent(1, 3, 4, "2")).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(post("/api/listings/3/leases").header("X-User-Id", 1)
            .contentType(MediaType.APPLICATION_JSON).content(ACCEPTED))
        .andExpect(status().isForbidden());
  }

  @Test
  void alreadyRentedApartmentIs409() throws Exception {
    when(leaseClient.rent(12, 3, 4, "2")).thenThrow(Status.FAILED_PRECONDITION
        .withDescription("This apartment is already rented for this period.").asRuntimeException());

    mvc.perform(post("/api/listings/3/leases").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content(ACCEPTED))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("This apartment is already rented for this period."));
  }
}
