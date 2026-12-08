package dk.via.unihome.applicationtier.listing;

public record CreateRentalPeriodDto(String startDate, String endDate, Integer id) {

    public CreateRentalPeriodDto(String startDate, String endDate) {
        this(startDate, endDate, null);
    }
}
