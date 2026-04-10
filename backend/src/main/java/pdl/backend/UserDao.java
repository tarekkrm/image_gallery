package pdl.backend;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Data-access layer for the {@code users} table.
 *
 * <p>Every method issues a SQL query directly — there is no in-memory cache. The database is always
 * the single source of truth for user data.
 */
@Repository
public class UserDao implements InitializingBean {

  @Autowired private JdbcTemplate jdbcTemplate;

  @Value("${app.database.schema:public}")
  private String databaseSchema;

  /**
   * Maps a {@code users} result-set row to a {@link User} record. Defined once and reused by all
   * read methods to avoid duplication.
   */
  private static final RowMapper<User> USER_ROW_MAPPER =
      (rs, rowNum) ->
          new User(
              rs.getLong("id"),
              rs.getString("username"),
              rs.getString("email"),
              rs.getString("password") // column name in DB is "password"
              );

  // -------------------------------------------------------------------------
  // Schema initialisation
  // -------------------------------------------------------------------------

  /**
   * Creates the {@code users} table when it does not yet exist. Called automatically by Spring once
   * all bean properties are set.
   *
   * <p>The {@code UNIQUE} constraints on {@code username} and {@code email} act as a database-level
   * safety net on top of the application-level check in {@link UserService}.
   */
  @Override
  public void afterPropertiesSet() {
    ensureSchemaExists();
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS "
            + qualifiedTable("users")
            + " ("
            + "id       BIGSERIAL    PRIMARY KEY, "
            + "username VARCHAR(255) NOT NULL UNIQUE, "
            + "email    VARCHAR(255) NOT NULL UNIQUE, "
            + "password VARCHAR(255) NOT NULL"
            + ")");

    // Migrate existing deployments that were created before this column was introduced.
    try {
      jdbcTemplate.execute(
          "ALTER TABLE "
              + qualifiedTable("users")
              + " ADD COLUMN created_at TIMESTAMP DEFAULT NOW()");
    } catch (Exception ignored) {
      // Column already exists — safe to skip.
    }
  }

  // -------------------------------------------------------------------------
  // Write operations
  // -------------------------------------------------------------------------

  /**
   * Inserts a new user row and returns the database-generated id.
   *
   * <p>The {@code password} column receives the BCrypt hash produced by {@link UserService} — the
   * plaintext is never passed here.
   *
   * @param user user to persist; {@code id} is ignored (assigned by the DB)
   * @return generated identifier
   */
  public long create(User user) {
    final String SQL =
        "INSERT INTO " + qualifiedTable("users") + " (username, email, password) VALUES (?, ?, ?)";

    KeyHolder keyHolder = new GeneratedKeyHolder();

    jdbcTemplate.update(
        connection -> {
          PreparedStatement ps = connection.prepareStatement(SQL, Statement.RETURN_GENERATED_KEYS);
          ps.setString(1, user.username());
          ps.setString(2, user.email());
          ps.setString(3, user.passwordHash());
          return ps;
        },
        keyHolder);

    return ((Number) keyHolder.getKeys().get("id")).longValue();
  }

  // -------------------------------------------------------------------------
  // Read operations  (all hit the DB — no cache)
  // -------------------------------------------------------------------------

  /**
   * Fetches a single user row by its primary key.
   *
   * @param id database id to look up
   * @return an {@link Optional} containing the user, or empty when not found
   */
  public Optional<User> findById(long id) {
    final String SQL =
        "SELECT id, username, email, password FROM " + qualifiedTable("users") + " WHERE id = ?";
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(SQL, USER_ROW_MAPPER, id));
    } catch (EmptyResultDataAccessException e) {
      return Optional.empty();
    }
  }

  /**
   * Fetches a single user row by username (case-sensitive).
   *
   * @param username username to look up
   * @return an {@link Optional} containing the user, or empty when not found
   */
  public Optional<User> findByUsername(String username) {
    final String SQL =
        "SELECT id, username, email, password FROM "
            + qualifiedTable("users")
            + " WHERE username = ?";
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(SQL, USER_ROW_MAPPER, username));
    } catch (EmptyResultDataAccessException e) {
      return Optional.empty();
    }
  }

  /**
   * Fetches a single user row by email address (case-sensitive).
   *
   * @param email email to look up
   * @return an {@link Optional} containing the user, or empty when not found
   */
  public Optional<User> findByEmail(String email) {
    final String SQL =
        "SELECT id, username, email, password FROM " + qualifiedTable("users") + " WHERE email = ?";
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(SQL, USER_ROW_MAPPER, email));
    } catch (EmptyResultDataAccessException e) {
      return Optional.empty();
    }
  }

  /**
   * Returns the registration date of the given user formatted as {@code YYYY-MM-DD}.
   *
   * @param userId identifier of the user
   * @return formatted join date, or empty when the user does not exist or has no timestamp
   */
  public Optional<String> getJoinDate(long userId) {
    final String SQL =
        "SELECT TO_CHAR(created_at, 'YYYY-MM-DD') FROM "
            + qualifiedTable("users")
            + " WHERE id = ?";
    try {
      String date = jdbcTemplate.queryForObject(SQL, String.class, userId);
      return Optional.ofNullable(date);
    } catch (EmptyResultDataAccessException e) {
      return Optional.empty();
    }
  }

  /**
   * Returns {@code true} when at least one row already uses the given username <em>or</em> email —
   * used by {@link UserService} to detect conflicts before attempting an INSERT that would violate
   * the UNIQUE constraint.
   *
   * <p>A single query with an {@code OR} is intentional: it catches the case where username and
   * email belong to two different existing accounts.
   *
   * @param username username to check
   * @param email email to check
   * @return {@code true} if either value is already taken
   */
  public boolean existsByUsernameOrEmail(String username, String email) {
    final String SQL =
        "SELECT COUNT(*) FROM " + qualifiedTable("users") + " WHERE username = ? OR email = ?";
    Integer count = jdbcTemplate.queryForObject(SQL, Integer.class, username, email);
    return count != null && count > 0;
  }

  /** Creates the configured schema when tests point to a dedicated PostgreSQL namespace. */
  private void ensureSchemaExists() {
    if (!usesDefaultSchema()) {
      jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS " + databaseSchema);
    }
  }

  /**
   * Returns the fully qualified table name for the configured schema.
   *
   * @param tableName unqualified table name
   * @return schema-qualified table name
   */
  private String qualifiedTable(String tableName) {
    return usesDefaultSchema() ? tableName : databaseSchema + "." + tableName;
  }

  /**
   * Indicates whether the DAO is using the default PostgreSQL {@code public} schema.
   *
   * @return {@code true} when no dedicated schema is configured
   */
  private boolean usesDefaultSchema() {
    return databaseSchema == null
        || databaseSchema.isBlank()
        || databaseSchema.equalsIgnoreCase("public");
  }
}
