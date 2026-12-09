package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.NotificationEntity;
import dk.via.unihome.datatier.model.NotificationRecord;
import dk.via.unihome.datatier.model.UnitEntity;
import dk.via.unihome.datatier.repository.NotificationRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import dk.via.unihome.datatier.repository.UnitRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final UnitRepository units = mock(UnitRepository.class);
    private final NotificationService service = new NotificationService(notifications, units,
            mock(SavedListingRepository.class));

    @Test
    void notificationPointsAtTheListingOfItsUnit() {
        var listing = new ListingEntity();
        listing.setId(1);
        var unit = new UnitEntity();
        unit.setId(10);
        unit.setListing(listing);
        when(units.findById(10)).thenReturn(Optional.of(unit));
        var notification = new NotificationEntity(2, 10, "Free again", Instant.EPOCH);
        notification.setId(4);
        notification.setCreatedAt(Instant.EPOCH);
        when(notifications.findByTenantIdOrderByCreatedAtDesc(2)).thenReturn(List.of(notification));

        assertEquals(List.of(new NotificationRecord(4, 1, "Free again", Instant.EPOCH, false)),
                service.getForTenant(2));
    }

    @Test
    void markAllReadMarksEveryUnreadNotification() {
        var first = new NotificationEntity(2, 10, "a", Instant.EPOCH);
        var second = new NotificationEntity(2, 11, "b", Instant.EPOCH);
        var unread = List.of(first, second);
        when(notifications.findByTenantIdAndReadFalse(2)).thenReturn(unread);

        service.markAllRead(2);

        assertTrue(first.isRead() && second.isRead());
        verify(notifications).saveAll(unread);
    }
}
