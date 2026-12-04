package dk.via.unihome.datatier.model;

import java.util.List;

public record RentOptionRecord(int unitId, int periodId, List<String> apartmentNumbers) {
}
