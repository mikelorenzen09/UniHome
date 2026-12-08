package dk.via.unihome.applicationtier.chat.user;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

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
