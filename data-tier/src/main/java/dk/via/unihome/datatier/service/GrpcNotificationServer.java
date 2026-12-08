package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.NotificationRecord;
import dk.via.unihome.generated.GetNotificationsRequest;
import dk.via.unihome.generated.GetNotificationsResponse;
import dk.via.unihome.generated.MarkNotificationsReadResponse;
import dk.via.unihome.generated.Notification;
import dk.via.unihome.generated.NotificationServiceGrpc;
import dk.via.unihome.generated.UnreadNotificationCount;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
@RequiredArgsConstructor
public class GrpcNotificationServer extends NotificationServiceGrpc.NotificationServiceImplBase {
    private static final Logger LOG = LoggerFactory.getLogger(GrpcNotificationServer.class);

    private final NotificationService notifications;

    @Override
    public void getNotifications(GetNotificationsRequest request,
                                 StreamObserver<GetNotificationsResponse> observer) {
        observer.onNext(NotificationMapper.toResponse(notifications.getForTenant(request.getTenantId())));
        observer.onCompleted();
    }

    @Override
    public void getUnreadNotificationCount(GetNotificationsRequest request,
                                           StreamObserver<UnreadNotificationCount> observer) {
        var count = notifications.countUnread(request.getTenantId());
        observer.onNext(UnreadNotificationCount.newBuilder().setCount(count).build());
        observer.onCompleted();
    }

    @Override
    public void markNotificationsRead(GetNotificationsRequest request,
                                      StreamObserver<MarkNotificationsReadResponse> observer) {
        notifications.markAllRead(request.getTenantId());
        observer.onNext(MarkNotificationsReadResponse.getDefaultInstance());
        LOG.info("Notifications of tenant [{}] marked as read", request.getTenantId());
        observer.onCompleted();
    }

    private static class NotificationMapper {
        static GetNotificationsResponse toResponse(List<NotificationRecord> notifications) {
            return GetNotificationsResponse.newBuilder()
                    .addAllNotifications(notifications.stream().map(NotificationMapper::toProto).toList())
                    .build();
        }

        static Notification toProto(NotificationRecord notification) {
            return Notification.newBuilder()
                    .setId(notification.id())
                    .setListingId(notification.listingId())
                    .setContent(notification.content())
                    .setCreatedAt(notification.createdAt().toString())
                    .setRead(notification.read())
                    .build();
        }
    }
}
