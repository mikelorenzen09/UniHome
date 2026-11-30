package dk.via.unihome.datatier.model;

import java.util.List;

// One apartment type: "quantity" identical apartments with the numbers in "apartmentNumbers".
// Amounts are in øre (1 DKK = 100 øre).
public record UnitRecord(int id, String name, int sizeM2, boolean furnished, Integer numberOfRooms,
                         long monthlyRentOre, long fixedUtilitiesOre, long depositOre,
                         int quantity, List<String> apartmentNumbers, List<RentalPeriodRecord> periods) {
}
