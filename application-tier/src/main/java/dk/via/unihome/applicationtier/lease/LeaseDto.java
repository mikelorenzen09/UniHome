package dk.via.unihome.applicationtier.lease;

import java.math.BigDecimal;

public record LeaseDto(int id, int periodId, String apartmentNumber, String startDate, String endDate,
                       BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal monthlyTotal,
                       BigDecimal deposit, BigDecimal paidNow, String contractText,
                       int listingId, String listingTitle, String address, String unitName,
                       String originalEndDate, String cancelledOn) {
}
