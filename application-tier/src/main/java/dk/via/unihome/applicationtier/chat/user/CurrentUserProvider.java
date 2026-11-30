package dk.via.unihome.applicationtier.chat.user;

import jakarta.servlet.http.HttpServletRequest;

// Works out who is making a request. Swap the implementation (e.g. to a token) without touching controllers.
public interface CurrentUserProvider {

  /**
   * @throws org.springframework.web.server.ResponseStatusException if the user cannot be identified
   */
  int currentUserId(HttpServletRequest request);
}
