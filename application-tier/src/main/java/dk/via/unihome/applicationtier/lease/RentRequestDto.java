package dk.via.unihome.applicationtier.lease;

public record RentRequestDto(int periodId, String apartmentNumber, boolean contractAccepted) {
}