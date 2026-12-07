package dk.via.unihome.datatier.model;

// An apartment that is rented in this rental period, and the name of its tenant
public record RentedApartmentRecord(int periodId, String apartmentNumber, String tenantName) {
}
