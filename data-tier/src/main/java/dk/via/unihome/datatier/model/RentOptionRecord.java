package dk.via.unihome.datatier.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record RentOptionRecord(int unitId, int periodId, List<String> apartmentNumbers,
                               Map<String, LocalDate> startDates) {
}
