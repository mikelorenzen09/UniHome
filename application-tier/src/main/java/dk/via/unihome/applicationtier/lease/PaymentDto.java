package dk.via.unihome.applicationtier.lease;

import java.math.BigDecimal;

// One month of a lease. status: PAID, OVERDUE, DUE (can be paid now) or NOT_DUE_YET.
// id is 0 and paidAt "" while it is not paid
public record PaymentDto(int id, String periodStart, String periodEnd, String dueDate, BigDecimal rent,
                         BigDecimal utilities, BigDecimal deposit, BigDecimal total, String status,
                         String paidAt) {
}
