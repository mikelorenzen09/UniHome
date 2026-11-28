package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.client.ChatClient;
import dk.via.unihome.generated.ChatMessage;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@Import({ChatService.class, ChatErrorHandler.class})
class ChatControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ChatClient client;

  @MockitoBean
  private ChatEventPublisher publisher;

  @Test
  void sendStoresThenPublishesTheEvent() throws Exception {
    when(client.sendMessage(7, 12, "Hi")).thenReturn(ChatMessage.newBuilder()
        .setId(42).setLeaseId(7).setSenderId(12).setRecipientId(5).setContent("Hi")
        .setSentAt("2026-11-28T10:40:00Z").build());

    mvc.perform(post("/api/chat/conversations/7/messages").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Hi\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(42))
        .andExpect(jsonPath("$.recipientId").value(5));

    verify(publisher).publish(new ChatDtos.MessageSentEvent(42, 7, 12, 5, "Hi", "2026-11-28T10:40:00Z"));
  }

  @Test
  void notParticipantIs403AndNothingIsPublished() throws Exception {
    when(client.sendMessage(anyInt(), anyInt(), anyString()))
        .thenThrow(Status.PERMISSION_DENIED.withDescription("Not part of this conversation").asRuntimeException());

    mvc.perform(post("/api/chat/conversations/7/messages").header("X-User-Id", 99)
            .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Hi\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.error").value("Not part of this conversation"));

    verifyNoInteractions(publisher);
  }

  @Test
  void blankContentIs400AndNeverReachesTheDataTier() throws Exception {
    mvc.perform(post("/api/chat/conversations/7/messages").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"  \"}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(client, publisher);
  }

  @Test
  void dataTierDownIs503() throws Exception {
    when(client.getUnreadCount(12)).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    mvc.perform(get("/api/chat/unread-count").header("X-User-Id", 12))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void missingUserHeaderIs400() throws Exception {
    mvc.perform(get("/api/chat/contacts")).andExpect(status().isBadRequest());
  }
}
