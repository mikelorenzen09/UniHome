package dk.via.unihome.applicationtier.lease;

public class RentException extends RuntimeException {
    public RentException(String message) {
        super(message);
    }
}