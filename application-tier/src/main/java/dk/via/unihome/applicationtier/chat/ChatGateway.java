package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.ChatContactDto;
import dk.via.unihome.applicationtier.chat.ChatDtos.ChatMessageDto;

import java.util.List;

// Where chat data is stored (the data tier). Implementations hide the protocol, e.g. gRPC.
// Every method throws ChatException when the request cannot be completed.
public interface ChatGateway {

  List<ChatContactDto> getContacts(int userId);

  int getUnreadCount(int userId);

  List<ChatMessageDto> getMessages(int conversationId, int userId, int limit, int beforeId);

  ChatMessageDto sendMessage(int conversationId, int senderId, String content);

  void markConversationRead(int conversationId, int userId);
}
