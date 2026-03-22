package pdl.backend;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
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

@Repository
public class ImageDao implements Dao<Image>, InitializingBean {

  private final Map<Long, Image> images = new HashMap<>();

  @Value("${images.directory:images}")
  private String imagesDirPath;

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
                  "INSERT INTO images (name, type,width,height) VALUES (?, ?, ?, ?)",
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

    jdbcTemplate.update(
        "INSERT INTO descriptors (img_id, rgb_hist, hsv_hist, gradient_hist) VALUES (?, ?::vector, ?::vector, ?::vector)",
        id,
        formatVector(rgb),
        formatVector(hsv),
        formatVector(grad));

    img.setId(id);
    images.put(id, img);

    return id;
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
        "SELECT keyword FROM image_keywords WHERE image_id = ?", String.class, id);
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
        "INSERT INTO image_keywords (image_id, keyword) VALUES (?, ?) ON CONFLICT DO NOTHING",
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
            "SELECT COUNT(*) FROM image_keywords WHERE image_id = ? AND keyword = ?",
            Integer.class,
            id,
            keyword);
    if (count == null || count == 0) {
      throw new IllegalArgumentException("Keyword '" + keyword + "' not found for image " + id);
    }
    jdbcTemplate.update(
        "DELETE FROM image_keywords WHERE image_id = ? AND keyword = ?", id, keyword);
  }

  /**
   * Deletes an image from the database, disk storage, and the in-memory cache.
   *
   * @param img image to delete
   */
  @Override
  public void delete(final Image img) {
    this.jdbcTemplate.update("DELETE FROM images WHERE id = ?", img.getId());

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
        "SELECT DISTINCT keyword FROM image_keywords",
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
          default -> throw new IllegalArgumentException("Unknown descriptor: " + descriptorType);
        };

    // The <-> operator is provided by pgvector and computes Euclidean distance.
    String sql =
        String.format(
            """
        SELECT img_id,
               (%s <-> (SELECT %s FROM descriptors WHERE img_id = ?)) AS score
        FROM descriptors
        WHERE img_id != ?
        ORDER BY score ASC
        LIMIT ?
        """,
            columnName, columnName);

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
    StringBuilder sql = new StringBuilder("SELECT DISTINCT i.id FROM images i");
    List<Object> params = new ArrayList<>();

    if (keywords != null && !keywords.isEmpty()) {
      sql.append(" JOIN image_keywords k ON i.id = k.image_id");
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
    // Create the main images table when it does not exist yet.
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS images ("
            + "id BIGSERIAL PRIMARY KEY, "
            + "name VARCHAR(255), "
            + "type VARCHAR(255),"
            + "width INT,"
            + "height INT)");

    jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector;");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS descriptors ("
            + "img_id BIGINT PRIMARY KEY REFERENCES images(id) ON DELETE CASCADE, "
            + "rgb_hist vector(512), "
            + "hsv_hist vector(96), "
            + "gradient_hist vector(256));");

    // Create the table storing keyword associations.
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS image_keywords ("
            + "image_id bigint REFERENCES images(id), "
            + "keyword varchar(255), "
            + "PRIMARY KEY (image_id, keyword))");

    // Reset the sequence when the table is empty to keep ids starting from 1.
    Integer rowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM images", Integer.class);
    if (rowCount != null && rowCount == 0) {
      jdbcTemplate.execute("ALTER SEQUENCE images_id_seq RESTART WITH 1");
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
            "SELECT COUNT(*) FROM images WHERE name = ?", Integer.class, name);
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
        "SELECT id, name, type FROM images",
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
}
