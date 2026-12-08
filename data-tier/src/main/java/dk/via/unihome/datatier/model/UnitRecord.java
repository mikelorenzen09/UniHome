package dk.via.unihome.datatier.model;

import java.util.List;

public record UnitRecord(int id, String name, int sizeM2, boolean furnished, Integer numberOfRooms,
                         long monthlyRentOre, long fixedUtilitiesOre, long depositOre,
                         int quantity, List<String> apartmentNumbers, List<RentalPeriodRecord> periods) {
}
