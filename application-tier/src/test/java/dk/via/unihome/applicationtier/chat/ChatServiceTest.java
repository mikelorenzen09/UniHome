package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Plain unit test: ChatService only depends on interfaces, so simple fakes are enough (no Spring, gRPC or RabbitMQ).
class ChatServiceTest {

  private final FakeGateway gateway = new FakeGateway();
  private final List<MessageSentEvent> published = new ArrayList<>();
  private final ChatService service = new ChatService(gateway, published::add);

  @Test
  void sendStoresThenPublishesTheStoredMessage() {
    ChatMessageDto saved = service.send(7, 12, "Hi");

    assertEquals(42, saved.id());
    assertEquals(List.of(new MessageSentEvent(42, 7, 12, 5, "Hi", "2026-11-28T10:40:00Z")), published);
  }

  @Test
  void nothingIsPublishedWhenStoringFails() {
    gateway.failWith = new ChatException(ChatException.Reason.FORBIDDEN, "Not part of this conversation", null);

    var e = assertThrows(ChatException.class, () -> service.send(7, 99, "Hi"));

    assertEquals(ChatException.Reason.FORBIDDEN, e.reason());
    assertTrue(published.isEmpty());
  }

  private static final class FakeGateway implements ChatGateway {
    ChatException failWith;

    @Override
    public ChatMessageDto sendMessage(int conversationId, int senderId, String content) {
      if (failWith != null) throw failWith;
      return new ChatMessageDto(42, conversationId, senderId, 5, content, "2026-11-28T10:40:00Z", false);
    }

    @Override public List<ChatContactDto> getContacts(int userId) { return List.of(); }
    @Override public int getUnreadCount(int userId) { return 0; }
    @Override public List<ChatMessageDto> getMessages(int conversationId, int userId, int limit, int beforeId) { return List.of(); }
    @Override public void markConversationRead(int conversationId, int userId) { }
  }
}
