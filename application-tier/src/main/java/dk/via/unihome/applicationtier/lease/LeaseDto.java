package dk.via.unihome.applicationtier.lease;

import java.math.BigDecimal;

public record LeaseDto(int id, int periodId, String apartmentNumber, String startDate, String endDate,
                       BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal deposit,
                       BigDecimal paidNow, String contractText) {
}