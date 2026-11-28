package dk.via.unihome.applicationtier.chat;

import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Translates data tier gRPC statuses to HTTP statuses for the chat API only,
// so the existing listing and auth endpoints keep their current behaviour.
@RestControllerAdvice(assignableTypes = ChatController.class)
public class ChatErrorHandler {

  @ExceptionHandler(StatusRuntimeException.class)
  public ResponseEntity<Map<String, String>> grpcError(StatusRuntimeException e) {
    HttpStatus status = switch (e.getStatus().getCode()) {
      case NOT_FOUND -> HttpStatus.NOT_FOUND;
      case PERMISSION_DENIED -> HttpStatus.FORBIDDEN;
      case INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST;
      case DEADLINE_EXCEEDED -> HttpStatus.GATEWAY_TIMEOUT;
      case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
      default -> HttpStatus.INTERNAL_SERVER_ERROR;
    };
    String description = e.getStatus().getDescription();
    return ResponseEntity.status(status)
        .body(Map.of("error", description == null ? status.getReasonPhrase() : description));
  }
}
