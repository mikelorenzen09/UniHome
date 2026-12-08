package dk.via.unihome.applicationtier.chat;

public class ChatException extends RuntimeException {
  public enum Reason { NOT_FOUND, FORBIDDEN, INVALID, UNAVAILABLE, TIMEOUT, FAILED }

  private final Reason reason;

  public ChatException(Reason reason, String message, Throwable cause) {
    super(message, cause);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
