package dk.via.unihome.applicationtier.notification;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * A tenant's notifications, the unread count and marking them read. The user comes from the
 * X-User-Id header. Errors: 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationDto> getNotifications(@CurrentUser int tenantId) {
        try {
            return notificationService.getNotifications(tenantId);
        } catch (NotificationsUnavailableException e) {
            throw unavailable(e);
        }
    }

    @GetMapping("/unread-count")
    public UnreadCountDto getUnreadCount(@CurrentUser int tenantId) {
        try {
            return notificationService.getUnreadCount(tenantId);
        } catch (NotificationsUnavailableException e) {
            throw unavailable(e);
        }
    }

    @PutMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(@CurrentUser int tenantId) {
        try {
            notificationService.markAllRead(tenantId);
        } catch (NotificationsUnavailableException e) {
            throw unavailable(e);
        }
    }

    private static ResponseStatusException unavailable(NotificationsUnavailableException e) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not reach the notifications.", e);
    }
}
