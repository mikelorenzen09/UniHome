package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatContactRecord;
import dk.via.unihome.datatier.model.ChatMessageRecord;

import java.util.List;

// What the data tier offers for chat. Used by GrpcChatServer.
// Methods that take a conversation throw ChatException (see ConversationAccess and MessageContentPolicy).
public interface MessageService {

    List<ChatContactRecord> getContacts(int userId);

    int getUnreadCount(int userId);

    /** Returns at most {@code limit} messages older than {@code beforeId} (0 = newest), oldest first. */
    List<ChatMessageRecord> getMessages(int conversationId, int userId, int limit, int beforeId);

    ChatMessageRecord sendMessage(int conversationId, int senderId, String content);

    /** Marks the other participant's messages as read and returns how many changed. */
    int markConversationRead(int conversationId, int userId);
}
