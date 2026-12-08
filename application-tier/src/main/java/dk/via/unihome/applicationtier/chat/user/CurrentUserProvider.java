package dk.via.unihome.applicationtier.chat.user;

import jakarta.servlet.http.HttpServletRequest;

public interface CurrentUserProvider {

  /**
   * @throws org.springframework.web.server.ResponseStatusException if the user cannot be identified
   */
  int currentUserId(HttpServletRequest request);
}
