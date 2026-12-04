package dk.via.unihome.datatier.service;

public class AlreadyRentedException extends RuntimeException {
  public AlreadyRentedException(String message) {
    super(message);
  }
}
