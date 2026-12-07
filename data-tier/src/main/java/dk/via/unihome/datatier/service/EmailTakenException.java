package dk.via.unihome.datatier.service;

public class EmailTakenException extends RuntimeException {
  public EmailTakenException(String email) {
    super("Email [%s] is already registered".formatted(email));
  }
}