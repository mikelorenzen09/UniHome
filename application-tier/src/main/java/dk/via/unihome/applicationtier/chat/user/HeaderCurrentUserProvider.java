package dk.via.unihome.applicationtier.chat.user;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// Reads the user id from the X-User-Id header, which Blazor sets server-side from the login cookie.
// Only acceptable because the application tier listens on 127.0.0.1 (local prototype only).
@Component
public class HeaderCurrentUserProvider implements CurrentUserProvider {
  public static final String HEADER = "X-User-Id";

  @Override
  public int currentUserId(HttpServletRequest request) {
    String value = request.getHeader(HEADER);
    if (value == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, HEADER + " header is required");
    }
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, HEADER + " must be a number");
    }
  }
}
