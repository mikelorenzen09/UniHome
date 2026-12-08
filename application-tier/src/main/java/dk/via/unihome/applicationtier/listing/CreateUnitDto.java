package dk.via.unihome.applicationtier.listing;

import java.math.BigDecimal;
import java.util.List;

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
