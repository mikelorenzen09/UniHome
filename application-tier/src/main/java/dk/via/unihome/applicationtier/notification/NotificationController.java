package dk.via.unihome.applicationtier.notification;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.client.NotificationClient;
import dk.via.unihome.generated.Notification;
import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// tenant's system notifications
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationClient notifications;

    public NotificationController(NotificationClient notifications) {
        this.notifications = notifications;
    }

    // newest first
    @GetMapping
    public List<NotificationDto> getNotifications(@CurrentUser int tenantId) {
        try {
            return notifications.getNotifications(tenantId).stream().map(NotificationDto::fromProto).toList();
        } catch (StatusRuntimeException e) {
            throw unavailable(e);
        }
    }

    @GetMapping("/unread-count")
    public UnreadCountDto getUnreadCount(@CurrentUser int tenantId) {
        try {
            return new UnreadCountDto(notifications.getUnreadCount(tenantId));
        } catch (StatusRuntimeException e) {
            throw unavailable(e);
        }
    }

    @PutMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(@CurrentUser int tenantId) {
        try {
            notifications.markAllRead(tenantId);
        } catch (StatusRuntimeException e) {
            throw unavailable(e);
        }
    }

    private static ResponseStatusException unavailable(StatusRuntimeException exception) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not reach the notifications.", exception);
    }

    public record UnreadCountDto(int count) {}

    public record NotificationDto(int id, int listingId, String content, String createdAt, boolean read) {
        static NotificationDto fromProto(Notification notification) {
            return new NotificationDto(notification.getId(), notification.getListingId(), notification.getContent(),
                    notification.getCreatedAt(), notification.getRead());
        }
    }
}
