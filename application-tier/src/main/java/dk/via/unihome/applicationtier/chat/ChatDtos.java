package dk.via.unihome.applicationtier.chat;

public final class ChatDtos {
  private ChatDtos() {
  }

  public record ChatContactDto(int leaseId, int contactId, String firstName, String lastName, String role,
                               String listingTitle, String unitName, int unreadCount,
                               String lastMessage, String lastMessageAt) {
  }

  public record ChatMessageDto(int id, int leaseId, int senderId, int recipientId,
                               String content, String sentAt, boolean read) {
  }

  public record SendMessageDto(String content) {
  }

  public record UnreadCountDto(int count) {
  }

  // Published after a message is stored; read by the presentation tier.
  public record MessageSentEvent(int messageId, int leaseId, int senderId, int recipientId,
                                 String content, String sentAt) {

    public static MessageSentEvent from(ChatMessageDto message) {
      return new MessageSentEvent(message.id(), message.leaseId(), message.senderId(), message.recipientId(),
          message.content(), message.sentAt());
    }
  }
}
