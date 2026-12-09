package dk.via.unihome.applicationtier.notification;

public record NotificationDto(int id, int listingId, String content, String createdAt, boolean read) {
}
