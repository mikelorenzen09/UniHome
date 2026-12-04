package dk.via.unihome.applicationtier.lease;

import java.util.List;

public record RentOptionDto(int unitId, int periodId, List<String> apartmentNumbers) {
}