package pdl.backend;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Data Access Object for comments. Handles SQL operations while respecting the application's
 * database schema configuration.
 */
@Repository
public class CommentDao {

  @Autowired private JdbcTemplate jdbcTemplate;

  /**
   * * Retrieves the schema name from application.properties. Defaults to 'public' if not specified.
   */
  @Value("${app.database.schema:public}")
  private String databaseSchema;

  /**
   * Persists a new comment into the database. Uses qualifiedTable to ensure the record is inserted
   * into the correct schema.
   *
   * @param userId The ID of the author (from the users table)
   * @param imageId The ID of the target image (from the images table)
   * @param content The text content of the comment
   */
  public void save(Long userId, Long imageId, String content) {
    // We use the qualifiedTable helper to prefix the table name (e.g., "pdl.comments")
    final String sql =
        "INSERT INTO "
            + qualifiedTable("comments")
            + " (user_id, image_id, content) VALUES (?, ?, ?)";

    jdbcTemplate.update(sql, userId, imageId, content);
  }

  /**
   * Retrieves all comments associated with a specific image. Results are ordered by creation date
   * (newest first).
   *
   * @param imageId The ID of the image to fetch comments for
   * @return A list of Comment objects
   */
  public List<Comment> findByImageId(Long imageId) {
    final String sql =
        "SELECT * FROM "
            + qualifiedTable("comments")
            + " WHERE image_id = ? ORDER BY created_at DESC";

    return jdbcTemplate.query(
        sql,
        (rs, rowNum) ->
            new Comment(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getLong("image_id"),
                rs.getString("content"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        imageId);
  }

  /**
   * Retrieves all comments published by a specific user. Results are ordered by creation date
   * (newest first).
   *
   * @param userId The ID of the author whose comments are requested
   * @return A list of Comment objects authored by this user
   */
  public List<Comment> findByUserId(Long userId) {
    final String sql =
        "SELECT * FROM "
            + qualifiedTable("comments")
            + " WHERE user_id = ? ORDER BY created_at DESC";

    return jdbcTemplate.query(
        sql,
        (rs, rowNum) ->
            new Comment(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getLong("image_id"),
                rs.getString("content"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        userId);
  }

  // --- Helper Methods for Schema Management ---
  // These must match the logic used in ImageDao.java to ensure cross-table consistency.

  /**
   * Prepends the schema name to the table name if a custom schema is in use.
   *
   * @param tableName The raw name of the table
   * @return The qualified name (e.g., "myschema.tablename")
   */
  private String qualifiedTable(String tableName) {
    return usesDefaultSchema() ? tableName : databaseSchema + "." + tableName;
  }

  /** Checks if the application is using the default PostgreSQL 'public' schema. */
  private boolean usesDefaultSchema() {
    return databaseSchema == null
        || databaseSchema.isBlank()
        || databaseSchema.equalsIgnoreCase("public");
  }
}
