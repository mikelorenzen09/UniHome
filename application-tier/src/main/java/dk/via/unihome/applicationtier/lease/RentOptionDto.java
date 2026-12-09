package dk.via.unihome.applicationtier.lease;

import java.util.List;
import java.util.Map;

public record RentOptionDto(int unitId, int periodId, List<String> apartmentNumbers,
                            Map<String, String> startDates) {
}