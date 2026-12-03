package dk.via.unihome.applicationtier.listing;

import java.math.BigDecimal;
import java.util.List;

// One apartment type: "quantity" identical apartments with the numbers in "apartmentNumbers".
// A standalone apartment is one apartment (quantity 1).
// id: null when creating; when editing, the existing apartment type to change (null = a new one).
public record CreateUnitDto(String name, Integer sizeM2, Boolean furnished, Integer numberOfRooms,
                            BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal deposit,
                            Integer quantity, List<String> apartmentNumbers,
                            List<CreateRentalPeriodDto> periods, Integer id) {

    public CreateUnitDto(String name, Integer sizeM2, Boolean furnished, Integer numberOfRooms,
                         BigDecimal monthlyRent, BigDecimal fixedUtilities, BigDecimal deposit,
                         Integer quantity, List<String> apartmentNumbers, List<CreateRentalPeriodDto> periods) {
        this(name, sizeM2, furnished, numberOfRooms, monthlyRent, fixedUtilities, deposit, quantity,
                apartmentNumbers, periods, null);
    }
}
