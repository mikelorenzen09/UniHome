package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatContactRecord;
import dk.via.unihome.datatier.model.ChatMessageRecord;
import dk.via.unihome.datatier.model.MessageEntity;
import dk.via.unihome.datatier.model.Participants;
import dk.via.unihome.datatier.repository.ConversationRepository;
import dk.via.unihome.datatier.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Coordinates the chat use cases; the rules live in ConversationAccess and MessageContentPolicy.
@Service
public class MessageServiceImpl implements MessageService {
    private static final int DEFAULT_PAGE = 50;
    private static final int MAX_PAGE = 100;

    private final MessageRepository messages;
    private final ConversationRepository conversations;
    private final ConversationAccess access;
    private final MessageContentPolicy contentPolicy;

    public MessageServiceImpl(MessageRepository messages, ConversationRepository conversations,
                              ConversationAccess access, MessageContentPolicy contentPolicy) {
        this.messages = messages;
        this.conversations = conversations;
        this.access = access;
        this.contentPolicy = contentPolicy;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatContactRecord> getContacts(int userId) {
        return conversations.findContacts(userId).stream()
                .map(c -> new ChatContactRecord(c.getLeaseId(), c.getContactId(), c.getFirstName(), c.getLastName(),
                        c.getRole(), c.getListingTitle(), c.getUnitName(), c.getUnreadCount(),
                        c.getLastMessage(), c.getLastMessageAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public int getUnreadCount(int userId) {
        return messages.countUnread(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageRecord> getMessages(int conversationId, int userId, int limit, int beforeId) {
        Participants participants = access.requireParticipant(conversationId, userId);
        int size = limit <= 0 ? DEFAULT_PAGE : Math.min(limit, MAX_PAGE);
        List<MessageEntity> page = new ArrayList<>(messages.findPage(conversationId, Math.max(beforeId, 0), size));
        Collections.reverse(page); // oldest first for display
        return page.stream().map(m -> toRecord(m, participants)).toList();
    }

    @Override
    @Transactional
    public ChatMessageRecord sendMessage(int conversationId, int senderId, String content) {
        Participants participants = access.requireParticipant(conversationId, senderId);
        MessageEntity message = new MessageEntity();
        message.setLeaseId(conversationId);
        message.setSenderId(senderId);
        message.setContent(contentPolicy.normalise(content));
        message.setSentAt(OffsetDateTime.now(ZoneOffset.UTC));
        message.setRead(false);
        return toRecord(messages.saveAndFlush(message), participants);
    }

    @Override
    @Transactional
    public int markConversationRead(int conversationId, int userId) {
        access.requireParticipant(conversationId, userId);
        return messages.markRead(conversationId, userId);
    }

    private static ChatMessageRecord toRecord(MessageEntity m, Participants participants) {
        return new ChatMessageRecord(m.getId(), m.getLeaseId(), m.getSenderId(), participants.otherThan(m.getSenderId()),
                m.getContent(), m.getSentAt().toInstant(), m.isRead());
    }
}
