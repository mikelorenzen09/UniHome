package dk.via.unihome.applicationtier.listing;

import java.math.BigDecimal;
import java.util.List;

// One apartment type. monthlyTotal = rent + fixed utilities, the amount shown to tenants (FR06 note)
public record UnitDto(int id, String name, int sizeM2, boolean furnished, Integer numberOfRooms,
                      BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal deposit,
                      BigDecimal monthlyTotal, int quantity, List<String> apartmentNumbers,
                      List<RentalPeriodDto> periods) {
}
