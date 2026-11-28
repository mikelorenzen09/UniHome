package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatMessageRecord;
import dk.via.unihome.datatier.model.MessageEntity;
import dk.via.unihome.datatier.repository.MessageRepository;
import dk.via.unihome.datatier.repository.MessageRepository.ContactView;
import dk.via.unihome.datatier.repository.MessageRepository.LeaseParticipants;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static dk.via.unihome.datatier.service.ChatException.Reason.*;

@Service
public class ChatService {
    public static final int MAX_LENGTH = 2000;
    private static final int DEFAULT_PAGE = 50;
    private static final int MAX_PAGE = 100;

    private final MessageRepository messages;

    public ChatService(MessageRepository messages) {
        this.messages = messages;
    }

    @Transactional(readOnly = true)
    public List<ContactView> getContacts(int userId) {
        return messages.findContacts(userId);
    }

    @Transactional(readOnly = true)
    public int getUnreadCount(int userId) {
        return messages.countUnread(userId);
    }

    @Transactional(readOnly = true)
    public List<ChatMessageRecord> getMessages(int leaseId, int userId, int limit, int beforeId) {
        LeaseParticipants lease = requireParticipant(leaseId, userId);
        int size = limit <= 0 ? DEFAULT_PAGE : Math.min(limit, MAX_PAGE);
        List<MessageEntity> page = new ArrayList<>(messages.findPage(leaseId, Math.max(beforeId, 0), size));
        Collections.reverse(page); // oldest first for display
        return page.stream().map(m -> toRecord(m, lease)).toList();
    }

    @Transactional
    public ChatMessageRecord sendMessage(int leaseId, int senderId, String content) {
        LeaseParticipants lease = requireParticipant(leaseId, senderId);
        String text = content == null ? "" : content.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new ChatException(INVALID_CONTENT, "Message must be 1-" + MAX_LENGTH + " characters");
        }
        MessageEntity message = new MessageEntity();
        message.setLeaseId(leaseId);
        message.setSenderId(senderId);
        message.setContent(text);
        message.setSentAt(OffsetDateTime.now(ZoneOffset.UTC));
        message.setRead(false);
        return toRecord(messages.saveAndFlush(message), lease);
    }

    @Transactional
    public int markConversationRead(int leaseId, int userId) {
        requireParticipant(leaseId, userId);
        return messages.markRead(leaseId, userId);
    }

    private LeaseParticipants requireParticipant(int leaseId, int userId) {
        LeaseParticipants lease = messages.findParticipants(leaseId)
                .orElseThrow(() -> new ChatException(LEASE_NOT_FOUND, "Lease " + leaseId + " not found"));
        if (userId != lease.getTenantId() && userId != lease.getLandlordId()) {
            throw new ChatException(NOT_PARTICIPANT, "Not part of this conversation");
        }
        return lease;
    }

    private static ChatMessageRecord toRecord(MessageEntity m, LeaseParticipants lease) {
        int recipient = m.getSenderId().equals(lease.getTenantId()) ? lease.getLandlordId() : lease.getTenantId();
        return new ChatMessageRecord(m.getId(), m.getLeaseId(), m.getSenderId(), recipient,
                m.getContent(), m.getSentAt().toInstant(), m.isRead());
    }
}
