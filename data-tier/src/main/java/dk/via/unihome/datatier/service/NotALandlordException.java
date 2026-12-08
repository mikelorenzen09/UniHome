package dk.via.unihome.datatier.service;

public class NotALandlordException extends RuntimeException {
  public NotALandlordException(int accountId) {
    super("Account [%d] is not a landlord".formatted(accountId));
  }
}
