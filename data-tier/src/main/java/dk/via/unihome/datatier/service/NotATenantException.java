package dk.via.unihome.datatier.service;

// Thrown when the account doesn't exist or isn't a tenant (only tenants can save listings)
public class NotATenantException extends RuntimeException {
  public NotATenantException(int accountId) {
    super("Account [%d] is not a tenant".formatted(accountId));
  }
}
