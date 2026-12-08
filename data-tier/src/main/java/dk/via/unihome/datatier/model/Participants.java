package dk.via.unihome.datatier.model;

public record Participants(int tenantId, int landlordId) {

    public boolean includes(int userId) {
        return userId == tenantId || userId == landlordId;
    }

    public int otherThan(int userId) {
        return userId == tenantId ? landlordId : tenantId;
    }
}
