package dk.via.unihome.datatier.model;

import java.time.Instant;

public record NotificationRecord(int id, int listingId, String content, Instant createdAt, boolean read) {}
