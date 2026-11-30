package dk.via.unihome.applicationtier.listing;

import java.math.BigDecimal;
import java.util.List;

// One apartment type: "quantity" identical apartments with the numbers in "apartmentNumbers".
// A standalone apartment is one apartment (quantity 1).
public record CreateUnitDto(String name, Integer sizeM2, Boolean furnished, Integer numberOfRooms,
                            BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal deposit,
                            Integer quantity, List<String> apartmentNumbers,
                            List<CreateRentalPeriodDto> periods) {
}
