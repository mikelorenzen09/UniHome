package dk.via.unihome.datatier.model;

// The two people who can take part in a conversation.
public record Participants(int tenantId, int landlordId) {

    public boolean includes(int userId) {
        return userId == tenantId || userId == landlordId;
    }

    public int otherThan(int userId) {
        return userId == tenantId ? landlordId : tenantId;
    }
}
