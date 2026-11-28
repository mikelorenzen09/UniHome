package dk.via.unihome.applicationtier.chat;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Translates chat failures to HTTP statuses for the chat API only,
// so the existing listing and auth endpoints keep their current behaviour.
@RestControllerAdvice(assignableTypes = ChatController.class)
public class ChatErrorHandler {

  @ExceptionHandler(ChatException.class)
  public ResponseEntity<Map<String, String>> chatError(ChatException e) {
    HttpStatus status = switch (e.reason()) {
      case NOT_FOUND -> HttpStatus.NOT_FOUND;
      case FORBIDDEN -> HttpStatus.FORBIDDEN;
      case INVALID -> HttpStatus.BAD_REQUEST;
      case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
      case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
      case FAILED -> HttpStatus.INTERNAL_SERVER_ERROR;
    };
    return ResponseEntity.status(status).body(Map.of("error", e.getMessage()));
  }
}
