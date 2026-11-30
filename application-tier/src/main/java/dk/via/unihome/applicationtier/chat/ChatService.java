package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.*;
import org.springframework.stereotype.Service;

import java.util.List;

// Chat use cases. Depends only on abstractions: where data is stored and how events are published.
@Service
public class ChatService {
  private final ChatGateway gateway;
  private final ChatEventPublisher events;

  public ChatService(ChatGateway gateway, ChatEventPublisher events) {
    this.gateway = gateway;
    this.events = events;
  }

  public List<ChatContactDto> getContacts(int userId) {
    return gateway.getContacts(userId);
  }

  public UnreadCountDto getUnreadCount(int userId) {
    return new UnreadCountDto(gateway.getUnreadCount(userId));
  }

  public List<ChatMessageDto> getMessages(int conversationId, int userId, int limit, int beforeId) {
    return gateway.getMessages(conversationId, userId, limit, beforeId);
  }

  public ChatMessageDto send(int conversationId, int userId, String content) {
    // Store first; if that fails, nothing is published.
    ChatMessageDto saved = gateway.sendMessage(conversationId, userId, content);
    events.messageSent(MessageSentEvent.from(saved));
    return saved;
  }

  public void markRead(int conversationId, int userId) {
    gateway.markConversationRead(conversationId, userId);
  }
}
