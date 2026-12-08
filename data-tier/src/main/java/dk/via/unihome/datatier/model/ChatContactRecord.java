package dk.via.unihome.datatier.model;

public record ChatContactRecord(int conversationId, int contactId, String firstName, String lastName, String role,
                                String listingTitle, String unitName, int unreadCount,
                                String lastMessage, String lastMessageAt) {
}
