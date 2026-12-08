package dk.via.unihome.applicationtier.announcement;

public record AnnouncementDto(int id, int listingId, String title, String message, String createdAt,
                              String buildingTitle) {
}
