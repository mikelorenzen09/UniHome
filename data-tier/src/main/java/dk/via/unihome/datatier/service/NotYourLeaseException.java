package dk.via.unihome.datatier.service;

public class NotYourLeaseException extends RuntimeException {
  public NotYourLeaseException(int leaseId) {
    super("Lease [" + leaseId + "] belongs to another tenant");
  }
}
