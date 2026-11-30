package dk.via.unihome.datatier.model;

import java.time.LocalDate;

public record RentalPeriodRecord(int id, LocalDate startDate, LocalDate endDate) {
}
