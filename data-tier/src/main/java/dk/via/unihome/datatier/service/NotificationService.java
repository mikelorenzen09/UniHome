package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.NotificationEntity;
import dk.via.unihome.datatier.model.NotificationRecord;
import dk.via.unihome.datatier.model.SavedListingEntity;
import dk.via.unihome.datatier.repository.NotificationRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import dk.via.unihome.datatier.repository.UnitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Notifications for tenants, for example when a saved listing can be rented again. */
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final UnitRepository units;
    private final SavedListingRepository savedListings;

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

    @Transactional
    public void markAllRead(int tenantId) {
        var unread = notifications.findByTenantIdAndReadFalse(tenantId);
        unread.forEach(notification -> notification.setRead(true));
        notifications.saveAll(unread);
    }

    /**
     * Creates a notification for every tenant who saved the listing.
     *
     * @return the ids of the tenants that were notified
     */
    @Transactional
    public List<Integer> notifySavers(ListingEntity listing) {
        var savers = savedListings.findByListingIdAndUnitIdIsNull(listing.getId());
        if (savers.isEmpty()) return List.of();

        var unitId = listing.getUnits().stream()
                .filter(unit -> "PUBLISHED".equals(unit.getStatus()))
                .findFirst()
                .orElseThrow()
                .getId();

        var now = Instant.now();
        var content = "Your saved apartment in " + listing.getTitle() + " is available to rent again.";

        for (var saver : savers) {
            notifications.save(new NotificationEntity(saver.getTenantId(), unitId, content, now));
        }
        return savers.stream().map(SavedListingEntity::getTenantId).toList();
    }

    private NotificationRecord toRecord(NotificationEntity notification) {
        var listingId = units.findById(notification.getUnitId()).orElseThrow().getListing().getId();
        return new NotificationRecord(notification.getId(), listingId, notification.getContent(),
                notification.getCreatedAt(), notification.isRead());
    }
}
