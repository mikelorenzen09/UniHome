package dk.via.unihome.applicationtier.lease;

import java.math.BigDecimal;

// paidNow: deposit + first month, paid when the contract was accepted
public record LeaseDto(int id, int periodId, String apartmentNumber, String startDate, String endDate,
                       BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal monthlyTotal,
                       BigDecimal deposit, BigDecimal paidNow, String contractText) {
}