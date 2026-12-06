package dk.via.unihome.applicationtier.lease;

public class PaymentException extends RuntimeException {
    public PaymentException(String message) {
        super(message);
    }
}
