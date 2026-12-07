package dk.via.unihome.applicationtier.lease;

// An apartment that is rented in this rental period. apartmentNumber is "" when it has no number
public record RentedApartmentDto(int periodId, String apartmentNumber, String tenantName) {
}
