package dk.via.unihome.applicationtier.chat;

// A chat request that could not be completed. Thrown by ChatGateway implementations, mapped to HTTP by ChatErrorHandler.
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
