package pdl.backend;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

  private final UserService userService;

  /**
   * Creates the controller with its service dependency.
   *
   * @param userService service responsible for registration business logic
   */
  public UserController(UserService userService) {
    this.userService = userService;
  }

  /** Registration request payload. Using a record keeps the DTO concise and immutable. */
  public record RegisterRequest(String username, String email, String password) {}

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
}
