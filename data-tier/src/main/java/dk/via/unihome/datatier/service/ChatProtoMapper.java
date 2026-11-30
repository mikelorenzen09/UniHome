package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatContactRecord;
import dk.via.unihome.datatier.model.ChatMessageRecord;
import dk.via.unihome.generated.ChatContact;
import dk.via.unihome.generated.ChatMessage;

// Converts chat records to the generated protobuf messages.
final class ChatProtoMapper {
    private ChatProtoMapper() {
    }

    static ChatMessage toProto(ChatMessageRecord m) {
        return ChatMessage.newBuilder()
                .setId(m.id()).setLeaseId(m.leaseId()).setSenderId(m.senderId())
                .setRecipientId(m.recipientId()).setContent(m.content())
                .setSentAt(m.sentAt().toString()).setRead(m.read())
                .build();
    }

    static ChatContact toProto(ChatContactRecord c) {
        return ChatContact.newBuilder()
                .setLeaseId(c.conversationId()).setContactId(c.contactId())
                .setFirstName(c.firstName()).setLastName(c.lastName()).setRole(c.role())
                .setListingTitle(c.listingTitle()).setUnitName(c.unitName())
                .setUnreadCount(c.unreadCount())
                .setLastMessage(nullToEmpty(c.lastMessage()))
                .setLastMessageAt(nullToEmpty(c.lastMessageAt()))
                .build();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
