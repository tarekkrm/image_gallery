package pdl.backend;

/**
 * Immutable projection of a row in the {@code users} table.
 *
 * <p>This class only carries what the database returns — it never holds state that is not already
 * persisted. All reads and writes go through {@link UserDao}.
 *
 * <p>The {@code passwordHash} field stores the BCrypt-hashed value; the plaintext password is never
 * kept in memory beyond the registration request.
 */
public record User(long id, String username, String email, String passwordHash) {

  /**
   * Convenience constructor used before the database has assigned an id (i.e. during INSERT, before
   * the generated key is known).
   */
  public User(String username, String email, String passwordHash) {
    this(0L, username, email, passwordHash);
  }
}
