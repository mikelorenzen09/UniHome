package dk.via.unihome.datatier.service;

public class NotATenantException extends RuntimeException {
  public NotATenantException(int accountId) {
    super("Account [%d] is not a tenant".formatted(accountId));
  }
}
