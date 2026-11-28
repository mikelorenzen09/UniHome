package dk.via.unihome.datatier.model;

import java.time.Instant;

public record ChatMessageRecord(int id, int leaseId, int senderId, int recipientId,
                                String content, Instant sentAt, boolean read) {
}
