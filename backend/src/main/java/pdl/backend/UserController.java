package pdl.backend;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the HTTP endpoints used to register users, manage authenticated sessions, and retrieve
 * the current user's profile dashboard.
 *
 * <p>The controller keeps transport concerns local and delegates validation, persistence, and
 * session state to the dedicated services.
 */
@RestController
public class UserController {

  private final UserService userService;
  private final SessionService sessionService;
  private final UserDao userDao;
  private final ImageDao imageDao;
  private final CommentDao commentDao;

  /**
   * Creates the controller with its service and DAO dependencies.
   *
   * @param userService service responsible for registration business logic
   * @param sessionService service responsible for session lifecycle management
   * @param userDao DAO used to read user data including the join date
   * @param imageDao DAO used to read banana (like) statistics for the profile
   * @param commentDao DAO used to read the user's published comments
   */
  public UserController(
      UserService userService,
      SessionService sessionService,
      UserDao userDao,
      ImageDao imageDao,
      CommentDao commentDao) {
    this.userService = userService;
    this.sessionService = sessionService;
    this.userDao = userDao;
    this.imageDao = imageDao;
    this.commentDao = commentDao;
  }

  /**
   * Registration request payload.
   *
   * @param username desired username
   * @param email user email address
   * @param password plaintext password supplied by the client
   */
  public record RegisterRequest(String username, String email, String password) {}

  /**
   * Login request payload expected from the client.
   *
   * @param username username supplied for authentication
   * @param password plaintext password supplied for authentication
   */
  public record LoginRequest(String username, String password) {}

  /**
   * Sanitized user payload returned to the client for session-aware screens.
   *
   * @param id authenticated user identifier
   * @param username authenticated username
   * @param email authenticated email address
   */
  public record SessionUserResponse(long id, String username, String email) {}

  /**
   * Full profile dashboard payload returned by the {@code GET /profile} endpoint.
   *
   * @param id user identifier
   * @param username display name
   * @param email email address
   * @param joinDate registration date formatted as {@code YYYY-MM-DD}, or {@code null} when unknown
   * @param bananaCount total number of bananas (likes) given by this user
   * @param likedImageIds identifiers of all images liked by this user, most recent first
   * @param comments all comments published by this user, most recent first
   */
  public record ProfileResponse(
      long id,
      String username,
      String email,
      String joinDate,
      int bananaCount,
      List<Long> likedImageIds,
      List<Comment> comments) {}

  /**
   * Registers a new user account.
   *
   * <p>Expected status codes:
   *
   * <ul>
   *   <li>201 Created — account successfully created
   *   <li>400 Bad Request — missing or malformed fields
   *   <li>409 Conflict — username or email already taken
   * </ul>
   *
   * @param request JSON body containing username, email, and password
   * @return HTTP response with the appropriate status
   */
  @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> register(@RequestBody RegisterRequest request) {

    // Guard against a missing or entirely empty body.
    if (request == null) {
      return ResponseEntity.badRequest().body("Request body is required.");
    }

    try {
      userService.register(request.username(), request.email(), request.password());

      // 201 Created — no body needed, the frontend redirects to /login.
      return ResponseEntity.status(HttpStatus.CREATED).build();

    } catch (IllegalArgumentException e) {
      // Covers missing fields and bad email format → 400 Bad Request.
      return ResponseEntity.badRequest().body(e.getMessage());

    } catch (UserService.ConflictException e) {
      // Username or email already registered → 409 Conflict.
      return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }
  }

  /**
   * Authenticates a user and starts a new HTTP session.
   *
   * @param request JSON body containing username and password
   * @param httpRequest current servlet request, used to create the session
   * @return 200 with the authenticated user or 401 when credentials are invalid
   */
  @PostMapping(
      value = "/login",
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> login(
      @RequestBody(required = false) LoginRequest request, HttpServletRequest httpRequest) {
    if (request == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Incorrect username or password.");
    }

    User user = userService.authenticate(request.username(), request.password()).orElse(null);

    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Incorrect username or password.");
    }

    sessionService.login(httpRequest, user);
    return ResponseEntity.ok(toSessionUser(user));
  }

  /**
   * Invalidates the current session when the user signs out.
   *
   * @param request current servlet request
   * @return 200 whether or not a session was present
   */
  @PostMapping("/logout")
  public ResponseEntity<?> logout(HttpServletRequest request) {
    sessionService.logout(request);
    return ResponseEntity.ok().build();
  }

  /**
   * Returns the authenticated user associated with the current session.
   *
   * @param request current servlet request
   * @return 200 with the active user or 401 when no session is active
   */
  @GetMapping(value = "/session", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> getCurrentSessionUser(HttpServletRequest request) {
    return sessionService
        .getAuthenticatedUser(request)
        .map(user -> ResponseEntity.ok(toSessionUser(user)))
        .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
  }

  /**
   * Returns the profile dashboard of the currently authenticated user.
   *
   * <p>The dashboard aggregates username, email, join date, total bananas given, liked image ids,
   * and the list of comments published by the user.
   *
   * <p>Expected status codes:
   *
   * <ul>
   *   <li>200 OK — profile payload returned
   *   <li>401 Unauthorized — no active session
   * </ul>
   *
   * @param request current servlet request used to resolve the authenticated user
   * @return HTTP response containing the profile payload or 401 when not authenticated
   */
  @GetMapping(value = "/profile", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> getProfile(HttpServletRequest request) {
    // Deny access when no session is active.
    return sessionService
        .getAuthenticatedUser(request)
        .map(
            user -> {
              String joinDate = userDao.getJoinDate(user.id()).orElse(null);
              int bananaCount = imageDao.getLikeCountByUser(user.id());
              List<Long> likedImageIds = imageDao.getLikedImageIdsByUser(user.id());
              List<Comment> comments = commentDao.findByUserId(user.id());

              ProfileResponse profile =
                  new ProfileResponse(
                      user.id(),
                      user.username(),
                      user.email(),
                      joinDate,
                      bananaCount,
                      likedImageIds,
                      comments);

              return ResponseEntity.ok(profile);
            })
        .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
  }

  /**
   * Converts the persisted user model into the safe payload exposed by session endpoints.
   *
   * @param user authenticated user to serialize
   * @return sanitized response without password-related fields
   */
  private SessionUserResponse toSessionUser(User user) {
    return new SessionUserResponse(user.id(), user.username(), user.email());
  }
}
