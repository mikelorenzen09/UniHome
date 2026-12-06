package dk.via.unihome.applicationtier.lease;

// One month of a lease, amounts in DKK. status: PAID, OVERDUE, DUE (can be paid now) or NOT_DUE_YET.
// id is 0 and paidAt "" while it is not paid
public record PaymentDto(int id, String periodStart, String periodEnd, String dueDate, double rent,
                         double utilities, double deposit, double total, String status,
                         String paidAt) {
}
