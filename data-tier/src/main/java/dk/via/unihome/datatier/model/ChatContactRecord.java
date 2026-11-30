package dk.via.unihome.datatier.model;

// One entry in a user's contact list: the other participant of a conversation.
public record ChatContactRecord(int conversationId, int contactId, String firstName, String lastName, String role,
                                String listingTitle, String unitName, int unreadCount,
                                String lastMessage, String lastMessageAt) {
}
