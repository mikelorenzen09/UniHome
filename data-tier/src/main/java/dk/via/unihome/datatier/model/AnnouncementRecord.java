package dk.via.unihome.datatier.model;

import java.time.Instant;

public record AnnouncementRecord(int id, int listingId, String title, String message,
                                 Instant createdAt, String buildingTitle) {}
