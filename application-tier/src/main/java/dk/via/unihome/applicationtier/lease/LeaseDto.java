package dk.via.unihome.applicationtier.lease;

// Amounts in DKK. paidNow: deposit + first month, paid when the contract was accepted
public record LeaseDto(int id, int periodId, String apartmentNumber, String startDate, String endDate,
                       double monthlyRent, double fixedUtilities, double monthlyTotal,
                       double deposit, double paidNow, String contractText) {
}