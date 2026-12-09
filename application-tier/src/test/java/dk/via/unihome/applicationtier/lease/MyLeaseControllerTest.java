package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher.NotificationsCreatedEvent;
import dk.via.unihome.generated.Invoice;
import dk.via.unihome.generated.LeaseCancellation;
import dk.via.unihome.generated.LeasePayments;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MyLeaseController.class)
@Import({LeaseServiceImpl.class, HeaderCurrentUserProvider.class})
class MyLeaseControllerTest {

  private static final String CONFIRMED = "{\"confirmed\": true}";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private LeaseClient leaseClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  private static Invoice.Builder month(LocalDate start) {
    return Invoice.newBuilder().setLeaseId(7)
        .setPeriodStart(start.toString()).setPeriodEnd(start.plusMonths(1).toString())
        .setDueDate(start.toString()).setRentOre(500000).setUtilitiesOre(50000);
  }

  @Test
  void paymentsShowPaidMonthsAndTheNextDueMonth() throws Exception {
    var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));
    when(leaseClient.getPayments(12, 7)).thenReturn(LeasePayments.newBuilder()
        .addInvoices(month(today.minusMonths(1)).setId(1).setDepositOre(1000000).setPaidAt("2027-01-01T10:00:00Z"))
        .setNextPayment(month(today.plusDays(3)))
        .setNextPaymentPayable(true).build());

    mvc.perform(get("/api/my-leases/7/payments").header("X-User-Id", 12))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.payments[0].status").value("PAID"))
        .andExpect(jsonPath("$.payments[0].total").value(15500.00))
        .andExpect(jsonPath("$.nextPayment.status").value("DUE"))
        .andExpect(jsonPath("$.nextPayment.total").value(5500.00));
  }

  @Test
  void unpaidMonthPastItsDueDateIsOverdue() throws Exception {
    var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));
    when(leaseClient.getPayments(12, 7)).thenReturn(LeasePayments.newBuilder()
        .setNextPayment(month(today.minusDays(2))).setNextPaymentPayable(true).build());

    mvc.perform(get("/api/my-leases/7/payments").header("X-User-Id", 12))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nextPayment.status").value("OVERDUE"));
  }

  @Test
  void tenantPaysNextMonth() throws Exception {
    when(leaseClient.payNextMonth(12, 7)).thenReturn(
        month(LocalDate.of(2027, 2, 1)).setId(2).setPaidAt("2027-01-20T10:00:00Z").build());

    mvc.perform(post("/api/my-leases/7/payments").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content(CONFIRMED))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("PAID"))
        .andExpect(jsonPath("$.total").value(5500.00));
  }

  @Test
  void paymentMustBeConfirmed() throws Exception {
    mvc.perform(post("/api/my-leases/7/payments").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content("{\"confirmed\": false}"))
        .andExpect(status().isBadRequest());

    verify(leaseClient, never()).payNextMonth(anyInt(), anyInt());
  }

  @Test
  void futureMonthCannotBePaidYet() throws Exception {
    when(leaseClient.payNextMonth(12, 7)).thenThrow(Status.FAILED_PRECONDITION
        .withDescription("The next month can be paid from 2027-03-01.").asRuntimeException());

    mvc.perform(post("/api/my-leases/7/payments").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content(CONFIRMED))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("The next month can be paid from 2027-03-01."));
  }

  @Test
  void anotherTenantsLeaseIsNotFound() throws Exception {
    when(leaseClient.payNextMonth(13, 7)).thenThrow(Status.NOT_FOUND.asRuntimeException());

    mvc.perform(post("/api/my-leases/7/payments").header("X-User-Id", 13)
            .contentType(MediaType.APPLICATION_JSON).content(CONFIRMED))
        .andExpect(status().isNotFound());
  }

  @Test
  void cancelShowsTheRefund() throws Exception {
    when(leaseClient.cancel(12, 7)).thenReturn(LeaseCancellation.newBuilder().setLeaseId(7)
        .setEndDate("2027-05-31").setDepositOre(1000000).setUnpaidOre(550000).setRefundOre(450000).build());

    mvc.perform(post("/api/my-leases/7/cancellation").header("X-User-Id", 12))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.endDate").value("2027-05-31"))
        .andExpect(jsonPath("$.unpaid").value(5500.00))
        .andExpect(jsonPath("$.refund").value(4500.00));

    verify(notificationEvents, never()).notificationsCreated(any());
  }

  @Test
  void cancelThatFreesARentedListingTellsTheTenantsWhoSavedIt() throws Exception {
    when(leaseClient.cancel(12, 7)).thenReturn(LeaseCancellation.newBuilder().setLeaseId(7).setListingId(5)
        .addAllNotifiedTenantIds(List.of(2, 4)).setEndDate("2027-05-31").build());

    mvc.perform(post("/api/my-leases/7/cancellation").header("X-User-Id", 12))
        .andExpect(status().isOk());

    verify(notificationEvents).notificationsCreated(new NotificationsCreatedEvent(5, List.of(2, 4)));
  }

  @Test
  void leaseWithLessThanTwoMonthsLeftCannotBeCancelled() throws Exception {
    when(leaseClient.previewCancel(12, 7)).thenThrow(Status.FAILED_PRECONDITION
        .withDescription("There are less than 2 months left of your lease.").asRuntimeException());

    mvc.perform(get("/api/my-leases/7/cancellation").header("X-User-Id", 12))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("There are less than 2 months left of your lease."));
  }

  @Test
  void anotherTenantCannotCancelTheLease() throws Exception {
    when(leaseClient.cancel(13, 7)).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(post("/api/my-leases/7/cancellation").header("X-User-Id", 13))
        .andExpect(status().isForbidden());
  }
}
