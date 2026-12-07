package dk.via.unihome.applicationtier.notification;

import java.util.List;

// tells the presentation tier that notifications were stored, so open chat widgets show them at once.
public interface NotificationEventPublisher {

    // published after the notifications are stored; read by the presentation tier.
    record NotificationsCreatedEvent(int listingId, List<Integer> tenantIds) {}
    void notificationsCreated(NotificationsCreatedEvent event);
}
