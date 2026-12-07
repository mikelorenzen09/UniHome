package dk.via.unihome.applicationtier.lease;

// Amounts in DKK
public record LeaseCancellationDto(int leaseId, boolean beforeStart, String endDate,
                                   double deposit, double unpaid, double refund) {
}
