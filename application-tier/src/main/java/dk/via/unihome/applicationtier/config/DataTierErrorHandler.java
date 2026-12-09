package dk.via.unihome.applicationtier.config;

import dk.via.unihome.applicationtier.listing.ErrorResponseDto;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Turns gRPC errors that no controller or service handled into an HTTP answer. When the data tier is down
 * or does not answer in time, the client gets 503 instead of 500.
 */
@RestControllerAdvice
public class DataTierErrorHandler {

  private static final Logger LOG = LoggerFactory.getLogger(DataTierErrorHandler.class);

  @ExceptionHandler(StatusRuntimeException.class)
  public ResponseEntity<ErrorResponseDto> dataTierError(StatusRuntimeException e) {
    switch (e.getStatus().getCode()) {
      case UNAVAILABLE, DEADLINE_EXCEEDED -> {
        LOG.warn("Data tier not reachable: {}", e.getStatus().getCode());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(new ErrorResponseDto("The service is not available right now. Try again later.", List.of()));
      }
      default -> {
        LOG.error("Data tier call failed", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponseDto("Something went wrong.", List.of()));
      }
    }
  }
}
