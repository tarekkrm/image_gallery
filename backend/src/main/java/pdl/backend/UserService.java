package pdl.backend;

import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Encapsulates the business rules for user registration and authentication.
 *
 * <p>The service validates inputs, hashes passwords, and coordinates DAO access without exposing
 * persistence details to the controller layer.
 */
@Service
public class UserService {

  private final UserDao userDao;

  // BCrypt is the standard choice: it is slow by design and embeds the salt.
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  private static final Pattern PASSWORD_AUTOMATON =
      Pattern.compile(
          "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!]).{12,}$"); // is static cause jvm do

  // not have to make
  // automaton each register

  /**
   * Creates the service with its DAO dependency.
   *
   * @param userDao DAO used to persist user accounts
   */
  public UserService(UserDao userDao) {
    this.userDao = userDao;
  }

  /**
   * Registers a new user account after validating inputs and checking for conflicts.
   *
   * <p>Validation order:
   *
   * <ol>
   *   <li>Fields must not be null or blank → 400 Bad Request
   *   <li>Email must follow a basic format → 400 Bad Request
   *   <li>Username or email already taken → 409 Conflict
   * </ol>
   *
   * @param username desired username
   * @param email user's email address
   * @param password plaintext password (will be hashed before storage)
   * @throws IllegalArgumentException if any field is missing or malformed (→ 400)
   * @throws ConflictException if the username or email is already registered (→ 409)
   */
  public void register(String username, String email, String password) {

    // --- 400: validate that no required field is missing or blank ---
    if (username == null
        || username.isBlank()
        || email == null
        || email.isBlank()
        || password == null
        || password.isBlank()) {
      throw new IllegalArgumentException("All fields (username, email, password) are required.");
    }

    // --- 400: basic email format check ---
    if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
      throw new IllegalArgumentException("Invalid email address format.");
    }

    // --- 400: Check password regex
    if (!PASSWORD_AUTOMATON.matcher(password).matches()) {
      throw new IllegalArgumentException(
          "Password is too weak. It must be at least 12 characters long and include uppercase, numbers, and special characters.");
    }

    // --- 409: reject duplicate username or email before attempting an INSERT ---
    if (userDao.existsByUsernameOrEmail(username, email)) {
      throw new ConflictException(
          "An account already exists with username '" + username + "' or email '" + email + "'.");
    }

    // Hash the password — the raw value is never stored.
    String hashed = passwordEncoder.encode(password);

    userDao.create(new User(username, email, hashed));
  }

  /**
   * Authenticates a user with a username and plaintext password.
   *
   * @param username username supplied by the client
   * @param password plaintext password supplied by the client
   * @return the authenticated user when the credentials are valid
   */
  public Optional<User> authenticate(String username, String password) {
    if (username == null || username.isBlank() || password == null || password.isBlank()) {
      return Optional.empty();
    }

    return userDao
        .findByUsername(username)
        .filter(user -> passwordEncoder.matches(password, user.passwordHash()));
  }

  /**
   * Sentinel exception used to signal a 409 Conflict to the controller layer. Kept as a static
   * inner class so no extra file is needed.
   */
  public static class ConflictException extends RuntimeException {
    /**
     * Creates a conflict exception with the message returned to the controller layer.
     *
     * @param message human-readable explanation of the conflict
     */
    public ConflictException(String message) {
      super(message);
    }
  }
}
