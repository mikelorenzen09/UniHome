package dk.via.unihome.datatier.service;

public class LeaseNotFoundException extends RuntimeException {
  public LeaseNotFoundException(int leaseId) {
    super("Lease with id [%d] not found".formatted(leaseId));
  }
}
