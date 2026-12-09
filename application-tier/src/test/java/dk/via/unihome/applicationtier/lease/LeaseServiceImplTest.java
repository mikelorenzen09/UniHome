package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.generated.Invoice;
import dk.via.unihome.generated.LeasePayments;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeaseServiceImplTest {

  private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Copenhagen"));

  private final LeaseClient leaseClient = mock(LeaseClient.class);
  private final LeaseService leaseService = new LeaseServiceImpl(leaseClient,
      mock(NotificationEventPublisher.class));

  private static Invoice.Builder monthDue(LocalDate dueDate) {
    return Invoice.newBuilder().setId(1).setLeaseId(7).setPeriodStart(dueDate.toString())
        .setPeriodEnd(dueDate.plusMonths(1).toString()).setDueDate(dueDate.toString())
        .setRentOre(500000).setUtilitiesOre(50000);
  }

  private String nextPaymentStatus(Invoice.Builder next, boolean payable) {
    when(leaseClient.getPayments(2, 7)).thenReturn(LeasePayments.newBuilder()
        .setNextPayment(next).setNextPaymentPayable(payable).build());
    return leaseService.getPayments(2, 7).nextPayment().status();
  }

  @Test
  void noPaymentsAndNothingToPay() {
    when(leaseClient.getPayments(2, 7)).thenReturn(LeasePayments.getDefaultInstance());

    var payments = leaseService.getPayments(2, 7);

    assertEquals(List.of(), payments.payments());
    assertNull(payments.nextPayment());
  }

  @Test
  void onePaidMonthIsPaidAndInDkk() {
    when(leaseClient.getPayments(2, 7)).thenReturn(LeasePayments.newBuilder()
        .addInvoices(monthDue(TODAY.minusMonths(1)).setDepositOre(1000000).setPaidAt("2026-11-01T12:00Z"))
        .build());

    var paid = leaseService.getPayments(2, 7).payments().get(0);

    assertEquals("PAID", paid.status());
    assertEquals(new BigDecimal("5000.00"), paid.rent());
    assertEquals(new BigDecimal("15500.00"), paid.total());
  }

  @Test
  void manyPaidMonthsKeepTheirOrder() {
    when(leaseClient.getPayments(2, 7)).thenReturn(LeasePayments.newBuilder()
        .addInvoices(monthDue(TODAY.minusMonths(3)).setId(1).setPaidAt("x"))
        .addInvoices(monthDue(TODAY.minusMonths(2)).setId(2).setPaidAt("x"))
        .addInvoices(monthDue(TODAY.minusMonths(1)).setId(3).setPaidAt("x"))
        .build());

    var payments = leaseService.getPayments(2, 7).payments();

    assertEquals(List.of(1, 2, 3), payments.stream().map(PaymentDto::id).toList());
    assertTrue(payments.stream().allMatch(payment -> "PAID".equals(payment.status())));
  }

  @Test
  void monthDueYesterdayIsOverdue() {
    assertEquals("OVERDUE", nextPaymentStatus(monthDue(TODAY.minusDays(1)), true));
  }

  @Test
  void monthDueTodayIsDue() {
    assertEquals("DUE", nextPaymentStatus(monthDue(TODAY), true));
  }

  @Test
  void payableMonthIsDue() {
    assertEquals("DUE", nextPaymentStatus(monthDue(TODAY.plusMonths(1)), true));
  }

  @Test
  void monthThatCannotBePaidYetIsNotDueYet() {
    assertEquals("NOT_DUE_YET", nextPaymentStatus(monthDue(TODAY.plusMonths(1).plusDays(1)), false));
  }

  @Test
  void paymentsOfAnUnknownLease() {
    when(leaseClient.getPayments(2, 7)).thenThrow(Status.NOT_FOUND.asRuntimeException());

    assertThrows(LeaseNotFoundException.class, () -> leaseService.getPayments(2, 7));
  }

  @Test
  void dataTierDownBecomesDataTierUnavailable() {
    when(leaseClient.getPayments(2, 7)).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    assertThrows(DataTierUnavailableException.class, () -> leaseService.getPayments(2, 7));
  }

  @Test
  void otherDataTierErrorIsPassedOn() {
    when(leaseClient.getPayments(2, 7)).thenThrow(Status.INTERNAL.asRuntimeException());

    var error = assertThrows(StatusRuntimeException.class, () -> leaseService.getPayments(2, 7));
    assertEquals(Status.Code.INTERNAL, error.getStatus().getCode());
  }
}
