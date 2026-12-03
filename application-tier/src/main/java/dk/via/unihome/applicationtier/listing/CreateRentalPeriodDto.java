package dk.via.unihome.applicationtier.listing;

// id: null when creating; when editing, the existing rental period to change (null = a new one)
public record CreateRentalPeriodDto(String startDate, String endDate, Integer id) {

    public CreateRentalPeriodDto(String startDate, String endDate) {
        this(startDate, endDate, null);
    }
}
