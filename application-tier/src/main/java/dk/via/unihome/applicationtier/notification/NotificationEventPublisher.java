package dk.via.unihome.applicationtier.notification;

import java.util.List;

public interface NotificationEventPublisher {

    record NotificationsCreatedEvent(int listingId, List<Integer> tenantIds) {}
    void notificationsCreated(NotificationsCreatedEvent event);
}
