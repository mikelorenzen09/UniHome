package dk.via.unihome.applicationtier.lease;

public record RentedApartmentDto(int periodId, String apartmentNumber, String tenantName, String startDate,
                                 String endDate) {
}
