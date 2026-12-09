package dk.via.unihome.applicationtier.notification;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.NotificationClient;
import dk.via.unihome.generated.Notification;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import({NotificationServiceImpl.class, HeaderCurrentUserProvider.class})
class NotificationControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private NotificationClient notificationClient;

  @Test
  void tenantSeesTheirNotifications() throws Exception {
    when(notificationClient.getNotifications(2)).thenReturn(List.of(Notification.newBuilder()
        .setId(4).setListingId(1).setContent("Free again").setCreatedAt("2026-12-08T10:00:00Z").build()));

    mvc.perform(get("/api/notifications").header("X-User-Id", 2))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(4))
        .andExpect(jsonPath("$[0].listingId").value(1))
        .andExpect(jsonPath("$[0].content").value("Free again"))
        .andExpect(jsonPath("$[0].createdAt").value("2026-12-08T10:00:00Z"))
        .andExpect(jsonPath("$[0].read").value(false));
  }

  @Test
  void unreadCount() throws Exception {
    when(notificationClient.getUnreadCount(2)).thenReturn(3);

    mvc.perform(get("/api/notifications/unread-count").header("X-User-Id", 2))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.count").value(3));
  }

  @Test
  void markAllRead() throws Exception {
    mvc.perform(put("/api/notifications/read").header("X-User-Id", 2))
        .andExpect(status().isNoContent());

    verify(notificationClient).markAllRead(2);
  }

  @Test
  void dataTierDownGives503() throws Exception {
    when(notificationClient.getUnreadCount(2)).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    mvc.perform(get("/api/notifications/unread-count").header("X-User-Id", 2))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void requestWithoutUserIsRejected() throws Exception {
    mvc.perform(get("/api/notifications"))
        .andExpect(status().isBadRequest());
  }
}
