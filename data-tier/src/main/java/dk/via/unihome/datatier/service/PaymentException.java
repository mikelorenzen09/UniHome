package dk.via.unihome.datatier.service;

public class PaymentException extends RuntimeException {
  public PaymentException(String message) {
    super(message);
  }
}
