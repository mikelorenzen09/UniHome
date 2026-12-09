package dk.via.unihome.datatier.model;

import java.time.LocalDate;

public record RentedApartmentRecord(int periodId, String apartmentNumber, String tenantName, LocalDate startDate,
                                    LocalDate endDate) {
}
