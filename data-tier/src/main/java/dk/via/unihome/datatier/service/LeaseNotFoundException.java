package dk.via.unihome.datatier.service;

// The lease doesn't exist or belongs to another tenant
public class LeaseNotFoundException extends RuntimeException {
  public LeaseNotFoundException(int leaseId) {
    super("Lease with id [%d] not found".formatted(leaseId));
  }
}
