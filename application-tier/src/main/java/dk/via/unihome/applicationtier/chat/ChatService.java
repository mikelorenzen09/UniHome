package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.*;
import dk.via.unihome.applicationtier.client.ChatClient;
import dk.via.unihome.generated.ChatContact;
import dk.via.unihome.generated.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {
  private final ChatClient chatClient;
  private final ChatEventPublisher publisher;

  public List<ChatContactDto> getContacts(int userId) {
    return chatClient.getContacts(userId).stream().map(ChatService::toDto).toList();
  }

  public UnreadCountDto getUnreadCount(int userId) {
    return new UnreadCountDto(chatClient.getUnreadCount(userId));
  }

  public List<ChatMessageDto> getMessages(int leaseId, int userId, int limit, int beforeId) {
    return chatClient.getMessages(leaseId, userId, limit, beforeId).stream().map(ChatService::toDto).toList();
  }

  public ChatMessageDto send(int leaseId, int userId, String content) {
    // Store through the data tier first; if that fails, nothing is published.
    ChatMessage saved = chatClient.sendMessage(leaseId, userId, content);
    // Only after the database commit, tell the subscribers.
    publisher.publish(new MessageSentEvent(saved.getId(), saved.getLeaseId(), saved.getSenderId(),
        saved.getRecipientId(), saved.getContent(), saved.getSentAt()));
    return toDto(saved);
  }

  public void markRead(int leaseId, int userId) {
    chatClient.markConversationRead(leaseId, userId);
  }

  private static ChatContactDto toDto(ChatContact c) {
    return new ChatContactDto(c.getLeaseId(), c.getContactId(), c.getFirstName(), c.getLastName(), c.getRole(),
        c.getListingTitle(), c.getUnitName(), c.getUnreadCount(),
        emptyToNull(c.getLastMessage()), emptyToNull(c.getLastMessageAt()));
  }

  private static ChatMessageDto toDto(ChatMessage m) {
    return new ChatMessageDto(m.getId(), m.getLeaseId(), m.getSenderId(), m.getRecipientId(),
        m.getContent(), m.getSentAt(), m.getRead());
  }

  private static String emptyToNull(String value) {
    return value.isEmpty() ? null : value;
  }
}
