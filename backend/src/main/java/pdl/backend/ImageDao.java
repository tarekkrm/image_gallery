package pdl.backend;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Data-access layer responsible for persisting images, descriptors, and keywords.
 *
 * <p>The DAO keeps an in-memory cache for image payloads while delegating metadata and descriptor
 * storage to the relational database.
 */
@Repository
public class ImageDao implements Dao<Image>, InitializingBean {

  private final Map<Long, Image> images = new HashMap<>();

  @Value("${images.directory:images}")
  private String imagesDirPath;

  @Value("${app.database.schema:public}")
  private String databaseSchema;

  @Autowired private JdbcTemplate jdbcTemplate;

  /**
   * Returns the cached image associated with the given identifier when present.
   *
   * @param id identifier of the requested image
   * @return an {@link Optional} containing the image when it is cached
   */
  @Override
  public Optional<Image> retrieve(final long id) {
    Image m = images.get(id);
    return Optional.ofNullable(m);
  }

  /**
   * Returns all images currently loaded in the in-memory cache.
   *
   * @return list of cached images
   */
  @Override
  public List<Image> retrieveAll() {
    return new ArrayList<Image>(images.values());
  }

  /**
   * Converts a float descriptor array to PostgreSQL pgvector text format.
   *
   * @param array descriptor array to format
   * @return pgvector-compatible string representation
   */
  private String formatVector(float[] array) {
    if (array == null || array.length == 0) return "[]";

    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < array.length; i++) {
      sb.append(array[i]);
      if (i < array.length - 1) {
        sb.append(",");
      }
    }
    sb.append("]");
    return sb.toString();
  }

  /** Parses the textual descriptor representation used in portable test databases. */
  private float[] parseVector(String raw) {
    if (raw == null || raw.isBlank() || raw.equals("[]")) {
      return new float[0];
    }

    String normalized = raw.trim();
    if (normalized.startsWith("[")) {
      normalized = normalized.substring(1);
    }
    if (normalized.endsWith("]")) {
      normalized = normalized.substring(0, normalized.length() - 1);
    }
    if (normalized.isBlank()) {
      return new float[0];
    }

    String[] parts = normalized.split(",");
    float[] values = new float[parts.length];
    for (int i = 0; i < parts.length; i++) {
      values[i] = Float.parseFloat(parts[i].trim());
    }
    return values;
  }

  /** Computes the Euclidean distance used by pgvector's {@code <->} operator. */
  private double euclideanDistance(float[] left, float[] right) {
    if (left.length != right.length) {
      throw new IllegalArgumentException("Descriptor vectors must have the same size.");
    }

    double sum = 0.0;
    for (int i = 0; i < left.length; i++) {
      double delta = left[i] - right[i];
      sum += delta * delta;
    }
    return Math.sqrt(sum);
  }

  /** Returns true when the current JDBC connection targets PostgreSQL. */
  private boolean usesPostgreSql() {
    Boolean postgres =
        jdbcTemplate.execute(
            (Connection connection) ->
                connection
                    .getMetaData()
                    .getDatabaseProductName()
                    .toLowerCase()
                    .contains("postgresql"));
    return Boolean.TRUE.equals(postgres);
  }

  /** Migrates the stored HOG column to the descriptor size expected by the current code. */
  private void ensurePostgreSqlHogColumnDimension() {
    String currentType =
        jdbcTemplate.query(
            """
            SELECT format_type(a.atttypid, a.atttypmod)
            FROM pg_attribute a
            JOIN pg_class c ON a.attrelid = c.oid
            JOIN pg_namespace n ON c.relnamespace = n.oid
            WHERE n.nspname = ?
              AND c.relname = ?
              AND a.attname = ?
              AND a.attnum > 0
              AND NOT a.attisdropped
            """,
            rs -> rs.next() ? rs.getString(1) : null,
            schemaName(),
            "descriptors",
            "hog_hist");

    String expectedType = "vector(" + DescriptorService.HOG_DESCRIPTOR_LENGTH + ")";
    if (currentType == null || expectedType.equalsIgnoreCase(currentType)) {
      return;
    }

    jdbcTemplate.update("UPDATE " + qualifiedTable("descriptors") + " SET hog_hist = NULL");
    jdbcTemplate.execute(
        "ALTER TABLE "
            + qualifiedTable("descriptors")
            + " ALTER COLUMN hog_hist TYPE "
            + expectedType
            + " USING NULL::"
            + expectedType);
  }

  /**
   * Inserts an image and its descriptors into the database, then caches it in memory.
   *
   * @param img image to persist
   * @param hist1D gradient descriptor
   * @param hist2D HSV descriptor
   * @param hist3D RGB descriptor
   * @return generated identifier assigned by the database
   */
  @Override
  public long create(final Image img, float[] hist1D, float[] hist2D, float[] hist3D) {
    // Insert the image first without an id: PostgreSQL generates it automatically.
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
        connection -> {
          PreparedStatement ps =
              connection.prepareStatement(
                  "INSERT INTO "
                      + qualifiedTable("images")
                      + " (name, type,width,height) VALUES (?, ?, ?, ?)",
                  Statement.RETURN_GENERATED_KEYS);
          ps.setString(1, img.getName());
          ps.setString(2, img.getType());
          ps.setInt(3, img.getWidth());
          ps.setInt(4, img.getHeight());
          return ps;
        },
        keyHolder);
    float[] rgb = hist3D;
    float[] hsv = hist2D;
    float[] grad = hist1D;

    // Retrieve the generated id from the database response.
    Long id = ((Number) keyHolder.getKeys().get("id")).longValue();

    if (usesPostgreSql()) {
      jdbcTemplate.update(
          "INSERT INTO "
              + qualifiedTable("descriptors")
              + " (img_id, rgb_hist, hsv_hist, gradient_hist) VALUES (?, ?::vector, ?::vector, ?::vector)",
          id,
          formatVector(rgb),
          formatVector(hsv),
          formatVector(grad));
    } else {
      jdbcTemplate.update(
          "INSERT INTO "
              + qualifiedTable("descriptors")
              + " (img_id, rgb_hist, hsv_hist, gradient_hist) VALUES (?, ?, ?, ?)",
          id,
          formatVector(rgb),
          formatVector(hsv),
          formatVector(grad));
    }

    img.setId(id);
    images.put(id, img);

    return id;
  }

  /**
   * Stores the spatial HOG descriptor for an image that was already inserted via {@link #create}.
   * This keeps the HOG column update separate so the generic DAO interface does not need to change.
   *
   * @param id identifier of the target image row
   * @param hog 3780-dimensional spatial HOG descriptor
   */
  public void storeHogDescriptor(long id, float[] hog) {
    if (usesPostgreSql()) {
      jdbcTemplate.update(
          "UPDATE " + qualifiedTable("descriptors") + " SET hog_hist = ?::vector WHERE img_id = ?",
          formatVector(hog),
          id);
    } else {
      jdbcTemplate.update(
          "UPDATE " + qualifiedTable("descriptors") + " SET hog_hist = ? WHERE img_id = ?",
          formatVector(hog),
          id);
    }
  }

  /** Returns whether the image already has a stored HOG descriptor. */
  public boolean hasHogDescriptor(long id) {
    Boolean hasDescriptor =
        jdbcTemplate.queryForObject(
            "SELECT hog_hist IS NOT NULL FROM "
                + qualifiedTable("descriptors")
                + " WHERE img_id = ?",
            Boolean.class,
            id);
    return Boolean.TRUE.equals(hasDescriptor);
  }

  /**
   * Placeholder update method kept to satisfy the generic DAO contract.
   *
   * @param img image to update
   * @param params update parameters
   */
  @Override
  public void update(final Image img, final String[] params) {
    // Not used.
  }

  /**
   * Returns all keywords attached to the given image.
   *
   * @param id identifier of the image
   * @return list of keywords associated with the image
   */
  public List<String> getKeywords(final long id) {
    return jdbcTemplate.queryForList(
        "SELECT keyword FROM " + qualifiedTable("image_keywords") + " WHERE image_id = ?",
        String.class,
        id);
  }

  /**
   * Adds a keyword to an image if the image exists and the pair is not already stored.
   *
   * @param id identifier of the target image
   * @param keyword keyword to add
   */
  public void addKeyword(final long id, final String keyword) {
    // Verify that the image exists in the in-memory cache.
    Image img = images.get(id);
    if (img == null) {
      throw new RuntimeException("Image introuvable : " + id);
    }

    // Insert into the database and ignore duplicates.
    jdbcTemplate.update(
        "INSERT INTO "
            + qualifiedTable("image_keywords")
            + " (image_id, keyword) VALUES (?, ?) ON CONFLICT DO NOTHING",
        id,
        keyword);
  }

  /**
   * Deletes a keyword from an image after verifying that the association exists.
   *
   * @param id identifier of the target image
   * @param keyword keyword to delete
   * @throws IllegalArgumentException if the keyword is not associated with the image
   */
  public void deleteKeyword(final long id, final String keyword) {
    // Check that the keyword actually belongs to this image before deleting it.
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM "
                + qualifiedTable("image_keywords")
                + " WHERE image_id = ? AND keyword = ?",
            Integer.class,
            id,
            keyword);
    if (count == null || count == 0) {
      throw new IllegalArgumentException("Keyword '" + keyword + "' not found for image " + id);
    }
    jdbcTemplate.update(
        "DELETE FROM " + qualifiedTable("image_keywords") + " WHERE image_id = ? AND keyword = ?",
        id,
        keyword);
  }

  /**
   * Deletes an image from the database, disk storage, and the in-memory cache.
   *
   * @param img image to delete
   */
  @Override
  public void delete(final Image img) {
    this.jdbcTemplate.update(
        "DELETE FROM " + qualifiedTable("images") + " WHERE id = ?", img.getId());

    // Use the actual stored file name when removing the image from disk.
    Path filepath = Paths.get(imagesDirPath).resolve(img.getName());
    try {
      Files.deleteIfExists(filepath);
    } catch (IOException e) {
      throw new RuntimeException("Unable to delete file " + img.getName(), e);
    }
    images.remove(img.getId());
  }

  /**
   * Returns the distinct list of keywords stored across all images.
   *
   * @return list of unique keywords
   */
  public List<String> retrieveAllKeywords() {
    return jdbcTemplate.queryForList(
        "SELECT DISTINCT keyword FROM " + qualifiedTable("image_keywords"),
        String.class); // DISTINCT avoids duplicates shared by multiple images.
  }

  /**
   * Finds the closest images to a target image using the requested descriptor vector.
   *
   * @param targetImageId identifier of the reference image
   * @param descriptorType descriptor family used for comparison
   * @param limit maximum number of similar images to return
   * @return list of image identifiers and similarity scores
   */
  public List<Map<String, Object>> findSimilarImages(
      long targetImageId, String descriptorType, int limit) {
    String columnName =
        switch (descriptorType.toLowerCase()) {
          case "rgb" -> "rgb_hist";
          case "hsv" -> "hsv_hist";
          case "gradient" -> "gradient_hist";
          case "hog" -> "hog_hist";
          default -> throw new IllegalArgumentException("Unknown descriptor: " + descriptorType);
        };

    if (!usesPostgreSql()) {
      String targetDescriptor =
          jdbcTemplate.queryForObject(
              "SELECT "
                  + columnName
                  + " FROM "
                  + qualifiedTable("descriptors")
                  + " WHERE img_id = ?",
              String.class,
              targetImageId);

      if (targetDescriptor == null) {
        return List.of();
      }

      float[] targetVector = parseVector(targetDescriptor);

      return jdbcTemplate
          .query(
              "SELECT img_id, "
                  + columnName
                  + " FROM "
                  + qualifiedTable("descriptors")
                  + " WHERE img_id != ?",
              (rs, rowNum) -> {
                Map<String, Object> result = new HashMap<>();
                result.put("id", rs.getLong("img_id"));
                result.put(
                    "score",
                    euclideanDistance(targetVector, parseVector(rs.getString(columnName))));
                return result;
              },
              targetImageId)
          .stream()
          .sorted(
              Comparator.comparingDouble(result -> ((Number) result.get("score")).doubleValue()))
          .limit(limit)
          .toList();
    }

    // The <-> operator is provided by pgvector and computes Euclidean distance.
    String sql =
        String.format(
            """
        SELECT img_id,
               (%s <-> (SELECT %s FROM %s WHERE img_id = ?)) AS score
        FROM %s
        WHERE img_id != ?
        ORDER BY score ASC
        LIMIT ?
        """,
            columnName, columnName, qualifiedTable("descriptors"), qualifiedTable("descriptors"));

    return jdbcTemplate.query(
        sql,
        (rs, rowNum) -> {
          Map<String, Object> result = new java.util.HashMap<>();
          result.put("id", rs.getLong("img_id"));
          result.put("score", rs.getDouble("score"));
          return result;
        },
        targetImageId,
        targetImageId,
        limit);
  }

  /**
   * Returns whether the given user has already liked the given image.
   *
   * @param userId identifier of the user
   * @param imageId identifier of the image
   * @return {@code true} when a like row exists for this (user, image) pair
   */
  public boolean hasLiked(long userId, long imageId) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM "
                + qualifiedTable("image_likes")
                + " WHERE user_id = ? AND image_id = ?",
            Integer.class,
            userId,
            imageId);
    return count != null && count > 0;
  }

  /**
   * Records a like from a user for the given image.
   *
   * <p>Throws {@link IllegalStateException} when the user has already liked the image so the caller
   * can map it to a 409 Conflict response.
   *
   * @param userId identifier of the user liking the image
   * @param imageId identifier of the image being liked
   * @throws IllegalStateException if the like already exists
   */
  public void addLike(long userId, long imageId) {
    if (hasLiked(userId, imageId)) {
      throw new IllegalStateException("User " + userId + " already liked image " + imageId);
    }
    jdbcTemplate.update(
        "INSERT INTO " + qualifiedTable("image_likes") + " (user_id, image_id) VALUES (?, ?)",
        userId,
        imageId);
  }

  /**
   * Removes the like placed by the given user on the given image.
   *
   * <p>Throws {@link IllegalStateException} when no matching like row exists so the caller can map
   * it to a 404 Not Found response.
   *
   * @param userId identifier of the user removing the like
   * @param imageId identifier of the image being unliked
   * @throws IllegalStateException if no like exists for this (user, image) pair
   */
  public void removeLike(long userId, long imageId) {
    if (!hasLiked(userId, imageId)) {
      throw new IllegalStateException("User " + userId + " has not liked image " + imageId);
    }
    jdbcTemplate.update(
        "DELETE FROM " + qualifiedTable("image_likes") + " WHERE user_id = ? AND image_id = ?",
        userId,
        imageId);
  }

  /**
   * Returns the total number of likes recorded for the given image.
   *
   * @param imageId identifier of the image
   * @return total like count
   */
  public int getLikeCount(long imageId) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM " + qualifiedTable("image_likes") + " WHERE image_id = ?",
            Integer.class,
            imageId);
    return count != null ? count : 0;
  }

  /**
   * Returns the users who liked a given image.
   *
   * @param imageId identifier of the image
   * @return user projections containing ids and usernames
   */
  public List<ImageLikeUserView> getLikeUsers(long imageId) {
    return jdbcTemplate.query(
        "SELECT l.user_id, u.username FROM "
            + qualifiedTable("image_likes")
            + " l JOIN "
            + qualifiedTable("users")
            + " u ON u.id = l.user_id "
            + "WHERE l.image_id = ? ORDER BY u.username ASC",
        (rs, rowNum) -> new ImageLikeUserView(rs.getLong("user_id"), rs.getString("username")),
        imageId);
  }

  /**
   * Returns the total number of likes the given user has given across all images.
   *
   * @param userId identifier of the user
   * @return total likes given by this user
   */
  public int getLikeCountByUser(long userId) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM " + qualifiedTable("image_likes") + " WHERE user_id = ?",
            Integer.class,
            userId);
    return count != null ? count : 0;
  }

  /**
   * Returns the identifiers of all images liked by the given user, most recent first.
   *
   * @param userId identifier of the user
   * @return list of liked image identifiers
   */
  public List<Long> getLikedImageIdsByUser(long userId) {
    return jdbcTemplate.queryForList(
        "SELECT image_id FROM "
            + qualifiedTable("image_likes")
            + " WHERE user_id = ? ORDER BY image_id DESC",
        Long.class,
        userId);
  }

  /**
   * Initializes database tables and refreshes the in-memory cache at startup.
   *
   * @throws Exception if initialization fails
   */
  @Override
  public void afterPropertiesSet() throws Exception {

    initializeDatabaseSchema();

    images.clear();
    Path imagesDir = Paths.get(imagesDirPath);

    validateImageDirectory(imagesDir);
    loadImagesIntoMemory(imagesDir);
  }

  /**
   * Builds and executes a search query from the optional metadata and keyword filters.
   *
   * @param name optional image name fragment
   * @param format optional MIME type filter
   * @param width optional exact width filter
   * @param height optional exact height filter
   * @param keywords optional list of required keywords
   * @return list of matching image identifiers
   */
  public List<Long> search(
      String name, String format, Integer width, Integer height, List<String> keywords) {
    StringBuilder sql =
        new StringBuilder("SELECT DISTINCT i.id FROM " + qualifiedTable("images") + " i");
    List<Object> params = new ArrayList<>();

    if (keywords != null && !keywords.isEmpty()) {
      sql.append(" JOIN ")
          .append(qualifiedTable("image_keywords"))
          .append(" k ON i.id = k.image_id");
    }

    sql.append(" WHERE 1=1");

    if (name != null) {
      sql.append(" AND i.name ILIKE ?");
      params.add("%" + name + "%");
    }
    if (format != null) {
      sql.append(" AND i.type = ?");
      params.add(format);
    }
    if (width != null) {
      sql.append(" AND i.width = ?");
      params.add(width);
    }
    if (height != null) {
      sql.append(" AND i.height = ?");
      params.add(height);
    }
    if (keywords != null && !keywords.isEmpty()) {
      sql.append(" AND k.keyword IN (");
      for (int i = 0; i < keywords.size(); i++) {
        sql.append(i == 0 ? "?" : ",?");
        params.add(keywords.get(i));
      }
      sql.append(") GROUP BY i.id HAVING COUNT(DISTINCT k.keyword) = ?");
      params.add(keywords.size());
    }

    return jdbcTemplate.queryForList(sql.toString(), Long.class, params.toArray());
  }

  /** Creates the database schema required for image storage and descriptors. */
  private void initializeDatabaseSchema() {
    ensureSchemaExists();

    // Create the main images table when it does not exist yet.
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS "
            + qualifiedTable("images")
            + " ("
            + "id BIGSERIAL PRIMARY KEY, "
            + "name VARCHAR(255), "
            + "type VARCHAR(255),"
            + "width INT,"
            + "height INT)");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS "
            + qualifiedTable("users")
            + " ("
            + "id       BIGSERIAL    PRIMARY KEY, "
            + "username VARCHAR(255) NOT NULL UNIQUE, "
            + "email    VARCHAR(255) NOT NULL UNIQUE, "
            + "password VARCHAR(255) NOT NULL" // C'est ici que UserDao stockera le hash
            + ")");

    if (usesPostgreSql()) {
      jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector;");
      jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS "
              + qualifiedTable("descriptors")
              + " ("
              + "img_id BIGINT PRIMARY KEY REFERENCES "
              + qualifiedTable("images")
              + "(id) ON DELETE CASCADE, "
              + "rgb_hist vector(512), "
              + "hsv_hist vector(96), "
              + "gradient_hist vector(256), "
              + "hog_hist vector("
              + DescriptorService.HOG_DESCRIPTOR_LENGTH
              + "));");
      // Migration: add the column when upgrading an existing database.
      jdbcTemplate.execute(
          "ALTER TABLE "
              + qualifiedTable("descriptors")
              + " ADD COLUMN IF NOT EXISTS hog_hist vector("
              + DescriptorService.HOG_DESCRIPTOR_LENGTH
              + ")");
      ensurePostgreSqlHogColumnDimension();
    } else {
      jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS "
              + qualifiedTable("descriptors")
              + " ("
              + "img_id BIGINT PRIMARY KEY REFERENCES "
              + qualifiedTable("images")
              + "(id) ON DELETE CASCADE, "
              + "rgb_hist CLOB, "
              + "hsv_hist CLOB, "
              + "gradient_hist CLOB, "
              + "hog_hist CLOB);");
      // Migration: add the column when upgrading an existing database.
      try {
        jdbcTemplate.execute(
            "ALTER TABLE "
                + qualifiedTable("descriptors")
                + " ADD COLUMN IF NOT EXISTS hog_hist CLOB");
      } catch (Exception ignored) {
        // Column already present — nothing to do.
      }
    }

    // Create the table storing keyword associations.
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS "
            + qualifiedTable("image_keywords")
            + " ("
            + "image_id bigint REFERENCES "
            + qualifiedTable("images")
            + "(id), "
            + "keyword varchar(255), "
            + "PRIMARY KEY (image_id, keyword))");

    // Create the table storing user-to-image like associations.
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS "
            + qualifiedTable("image_likes")
            + " ("
            + "user_id  BIGINT REFERENCES "
            + qualifiedTable("users")
            + "(id) ON DELETE CASCADE, "
            + "image_id BIGINT REFERENCES "
            + qualifiedTable("images")
            + "(id) ON DELETE CASCADE, "
            + "PRIMARY KEY (user_id, image_id))");

    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS "
            + qualifiedTable("comments")
            + " ("
            + "id BIGSERIAL PRIMARY KEY, "
            + "user_id BIGINT NOT NULL, "
            + "image_id BIGINT NOT NULL, "
            + "content TEXT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
            + "FOREIGN KEY (user_id) REFERENCES "
            + qualifiedTable("users")
            + "(id) ON DELETE CASCADE, "
            + "FOREIGN KEY (image_id) REFERENCES "
            + qualifiedTable("images")
            + "(id) ON DELETE CASCADE"
            + ")");

    // Reset the sequence when the table is empty to keep ids starting from 1.
    Integer rowCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM " + qualifiedTable("images"), Integer.class);
    if (rowCount != null && rowCount == 0) {
      if (usesPostgreSql()) {
        jdbcTemplate.execute(
            "ALTER SEQUENCE " + qualifiedSequence("images_id_seq") + " RESTART WITH 1");
      } else {
        jdbcTemplate.execute(
            "ALTER TABLE " + qualifiedTable("images") + " ALTER COLUMN id RESTART WITH 1");
      }
    }
  }

  /**
   * Ensures the configured image directory exists before loading files from it.
   *
   * @param imagesDir directory expected to contain image files
   */
  private void validateImageDirectory(Path imagesDir) {
    // Raise an explicit startup error when the image directory is missing.
    if (!Files.exists(imagesDir)) {
      throw new IllegalStateException(
          "The 'images' directory does not exist at: "
              + imagesDir.toAbsolutePath()
              + ". Please create it before starting the server.");
    }
  }

  /**
   * Returns whether an image with the given file name already exists in the database.
   *
   * @param name image file name to look up
   * @return {@code true} when an image with that name already exists
   */
  public boolean existsByName(String name) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM " + qualifiedTable("images") + " WHERE name = ?",
            Integer.class,
            name);
    return count != null && count > 0;
  }

  /**
   * Loads images already stored in the database back into the in-memory cache.
   *
   * @param imagesDir directory containing the image files stored on disk
   */
  private void loadImagesIntoMemory(Path imagesDir) {
    // Rebuild the in-memory cache from the database and disk at startup.
    jdbcTemplate.query(
        "SELECT id, name, type FROM " + qualifiedTable("images"),
        (rs, rowNum) -> {
          Long id = rs.getLong("id");
          String name = rs.getString("name");

          // Use the original file name directly to find the file on disk.
          Path filePath = imagesDir.resolve(name);

          if (!Files.exists(filePath)) {
            return null;
          }

          byte[] data;
          try {
            data = Files.readAllBytes(filePath);
          } catch (IOException e) {
            return null;
          }

          Image img = new Image(id, name, data);
          images.put(id, img);
          return img;
        });
  }

  /** Creates the configured schema when tests point to a dedicated PostgreSQL namespace. */
  private void ensureSchemaExists() {
    if (usesPostgreSql() && databaseSchema != null && !databaseSchema.isBlank()) {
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

  /** Returns the effective schema name used by PostgreSQL metadata queries. */
  private String schemaName() {
    return usesDefaultSchema() ? "public" : databaseSchema;
  }

  /**
   * Returns the fully qualified sequence name for the configured schema.
   *
   * @param sequenceName unqualified sequence name
   * @return schema-qualified sequence name
   */
  private String qualifiedSequence(String sequenceName) {
    return usesDefaultSchema() ? sequenceName : databaseSchema + "." + sequenceName;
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
