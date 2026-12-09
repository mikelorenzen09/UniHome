package dk.via.unihome.applicationtier.notification;

import java.util.List;

public interface NotificationService {
    List<NotificationDto> getNotifications(int tenantId);

    UnreadCountDto getUnreadCount(int tenantId);

    void markAllRead(int tenantId);
}
