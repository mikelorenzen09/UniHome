package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.ChatMessageDto;
import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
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

// HTTP behaviour of the chat API: status codes, JSON and how the caller is identified.
@WebMvcTest(ChatController.class)
@Import({ChatService.class, ChatErrorHandler.class, HeaderCurrentUserProvider.class})
class ChatControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ChatGateway gateway;

  @MockitoBean
  private ChatEventPublisher publisher;

  @Test
  void sendReturns201WithTheStoredMessage() throws Exception {
    when(gateway.sendMessage(7, 12, "Hi"))
        .thenReturn(new ChatMessageDto(42, 7, 12, 5, "Hi", "2026-11-28T10:40:00Z", false));

    mvc.perform(post("/api/chat/conversations/7/messages").header("X-User-Id", 12)
            .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Hi\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(42))
        .andExpect(jsonPath("$.recipientId").value(5));
  }

  @Test
  void notParticipantIs403AndNothingIsPublished() throws Exception {
    when(gateway.sendMessage(anyInt(), anyInt(), anyString()))
        .thenThrow(new ChatException(ChatException.Reason.FORBIDDEN, "Not part of this conversation", null));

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

    verifyNoInteractions(gateway, publisher);
  }

  @Test
  void dataTierDownIs503() throws Exception {
    when(gateway.getUnreadCount(12))
        .thenThrow(new ChatException(ChatException.Reason.UNAVAILABLE, "UNAVAILABLE", null));

    mvc.perform(get("/api/chat/unread-count").header("X-User-Id", 12))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void callerIsTakenFromTheUserHeader() throws Exception {
    when(gateway.getUnreadCount(12)).thenReturn(3);

    mvc.perform(get("/api/chat/unread-count").header("X-User-Id", 12))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.count").value(3));
  }

  @Test
  void missingOrInvalidUserHeaderIs400() throws Exception {
    mvc.perform(get("/api/chat/contacts")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/chat/contacts").header("X-User-Id", "abc")).andExpect(status().isBadRequest());

    verifyNoInteractions(gateway);
  }
}
