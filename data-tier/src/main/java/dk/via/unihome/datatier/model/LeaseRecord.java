package dk.via.unihome.datatier.model;

import java.time.LocalDate;

public record LeaseRecord(int id, int periodId, int tenantId, String apartmentNumber, LocalDate startDate,
                          LocalDate endDate, long monthlyRentOre, long fixedUtilitiesOre, long depositOre,
                          String contractText, int listingId, String listingTitle, String address, String unitName,
                          LocalDate originalEndDate, LocalDate cancelledOn) {
}
