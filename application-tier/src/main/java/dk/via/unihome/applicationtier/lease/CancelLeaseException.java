package dk.via.unihome.applicationtier.lease;

public class CancelLeaseException extends RuntimeException {
    public CancelLeaseException(String message) {
        super(message);
    }
}
