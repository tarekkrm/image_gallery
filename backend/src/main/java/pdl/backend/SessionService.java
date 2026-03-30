package pdl.backend;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Manages authenticated HTTP sessions for the current application.
 *
 * <p>The service stores only the user identifier in the session and resolves the full user on
 * demand through {@link UserDao}.
 */
@Service
public class SessionService {

  static final String AUTHENTICATED_USER_ID = "authenticatedUserId";

  private final UserDao userDao;

  /**
   * Creates the session service with the DAO used to resolve authenticated users.
   *
   * @param userDao DAO used to load the user referenced by the session
   */
  public SessionService(UserDao userDao) {
    this.userDao = userDao;
  }

  /**
   * Starts a fresh authenticated session for the given user.
   *
   * @param request current servlet request used to access the HTTP session
   * @param user authenticated user to persist in the session
   */
  public void login(HttpServletRequest request, User user) {
    HttpSession existingSession = request.getSession(false);
    if (existingSession != null) {
      existingSession.invalidate();
    }

    HttpSession session = request.getSession(true);
    session.setAttribute(AUTHENTICATED_USER_ID, user.id());
  }

  /**
   * Invalidates the current session when one exists.
   *
   * @param request current servlet request used to access the HTTP session
   */
  public void logout(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session != null) {
      try {
        session.invalidate();
      } catch (IllegalStateException ignored) {
        // The session has already been invalidated; nothing else is required.
      }
    }
  }

  /**
   * Resolves the authenticated user associated with the current HTTP session.
   *
   * @param request current servlet request used to access the HTTP session
   * @return the authenticated user when a valid session exists
   */
  public Optional<User> getAuthenticatedUser(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session == null) {
      return Optional.empty();
    }

    try {
      Object rawUserId = session.getAttribute(AUTHENTICATED_USER_ID);
      if (!(rawUserId instanceof Number userId)) {
        return Optional.empty();
      }

      Optional<User> user = userDao.findById(userId.longValue());
      if (user.isEmpty()) {
        session.invalidate();
      }
      return user;
    } catch (IllegalStateException ignored) {
      return Optional.empty();
    }
  }
}
