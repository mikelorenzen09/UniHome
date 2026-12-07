package dk.via.unihome.applicationtier.client;

import dk.via.unihome.generated.GetNotificationsRequest;
import dk.via.unihome.generated.Notification;
import dk.via.unihome.generated.NotificationServiceGrpc;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class NotificationClient
{
  private static final long TIMEOUT_SECONDS = 5;

  private final NotificationServiceGrpc.NotificationServiceBlockingStub stub;

  public NotificationClient(NotificationServiceGrpc.NotificationServiceBlockingStub stub)
  {
    this.stub = stub;
  }

  private NotificationServiceGrpc.NotificationServiceBlockingStub withTimeout()
  {
    return stub.withDeadlineAfter(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  public List<Notification> getNotifications(int tenantId)
  {
    return withTimeout().getNotifications(request(tenantId)).getNotificationsList();
  }

  public int getUnreadCount(int tenantId)
  {
    return withTimeout().getUnreadNotificationCount(request(tenantId)).getCount();
  }

  public void markAllRead(int tenantId)
  {
    withTimeout().markNotificationsRead(request(tenantId));
  }

  private static GetNotificationsRequest request(int tenantId)
  {
    return GetNotificationsRequest.newBuilder().setTenantId(tenantId).build();
  }
}
