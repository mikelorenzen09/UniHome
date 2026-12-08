package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.NotificationEntity;
import dk.via.unihome.datatier.model.NotificationRecord;
import dk.via.unihome.datatier.repository.NotificationRepository;
import dk.via.unihome.datatier.repository.UnitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final UnitRepository units;

    // newest first
    @Transactional(readOnly = true)
    public List<NotificationRecord> getForTenant(int tenantId) {
        return notifications.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(this::toRecord)
                .toList();
    }

    @Transactional(readOnly = true)
    public int countUnread(int tenantId) {
        return (int) notifications.countByTenantIdAndReadFalse(tenantId);
    }

    // changes several rows, so all of them or none
    @Transactional
    public void markAllRead(int tenantId) {
        var unread = notifications.findByTenantIdAndReadFalse(tenantId);
        unread.forEach(notification -> notification.setRead(true));
        notifications.saveAll(unread);
    }

    // the table only stores the unit, the "View listing" link needs its listing
    private NotificationRecord toRecord(NotificationEntity notification) {
        var listingId = units.findById(notification.getUnitId()).orElseThrow().getListing().getId();
        return new NotificationRecord(notification.getId(), listingId, notification.getContent(),
                notification.getCreatedAt(), notification.isRead());
    }
}
