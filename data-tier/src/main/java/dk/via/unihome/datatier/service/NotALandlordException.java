package dk.via.unihome.datatier.service;

// Thrown when the account doesn't exist or isn't a landlord (FR06 ALT*2)
public class NotALandlordException extends RuntimeException {
  public NotALandlordException(int accountId) {
    super("Account [%d] is not a landlord".formatted(accountId));
  }
}
