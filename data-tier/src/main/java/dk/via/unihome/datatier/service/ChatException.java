package dk.via.unihome.datatier.service;

public class ChatException extends RuntimeException {
    public enum Reason { LEASE_NOT_FOUND, NOT_PARTICIPANT, INVALID_CONTENT }

    private final Reason reason;

    public ChatException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
