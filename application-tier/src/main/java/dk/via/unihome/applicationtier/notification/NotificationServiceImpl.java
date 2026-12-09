package dk.via.unihome.applicationtier.notification;

import dk.via.unihome.applicationtier.client.NotificationClient;
import dk.via.unihome.generated.Notification;
import io.grpc.StatusRuntimeException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationClient notificationClient;

    public NotificationServiceImpl(NotificationClient notificationClient) {
        this.notificationClient = notificationClient;
    }

    @Override
    public List<NotificationDto> getNotifications(int tenantId) {
        try {
            return notificationClient.getNotifications(tenantId).stream()
                    .map(NotificationServiceImpl::toDto)
                    .toList();
        } catch (StatusRuntimeException e) {
            throw new NotificationsUnavailableException(e);
        }
    }

    @Override
    public UnreadCountDto getUnreadCount(int tenantId) {
        try {
            return new UnreadCountDto(notificationClient.getUnreadCount(tenantId));
        } catch (StatusRuntimeException e) {
            throw new NotificationsUnavailableException(e);
        }
    }

    @Override
    public void markAllRead(int tenantId) {
        try {
            notificationClient.markAllRead(tenantId);
        } catch (StatusRuntimeException e) {
            throw new NotificationsUnavailableException(e);
        }
    }

    private static NotificationDto toDto(Notification notification) {
        return new NotificationDto(notification.getId(), notification.getListingId(), notification.getContent(),
                notification.getCreatedAt(), notification.getRead());
    }
}
