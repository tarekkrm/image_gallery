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

  @Value("${images.directory:../images}")
  private String imagesDirPath;

  @Autowired private JdbcTemplate jdbcTemplate;

  @Override
  public Optional<Image> retrieve(final long id) {
    Image m = images.get(id);
    return Optional.ofNullable(m);
  }

  @Override
  public List<Image> retrieveAll() {
    return new ArrayList<Image>(images.values());
  }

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

  @Override
  public long create(final Image img, float[] hist1D, float[] hist2D, float[] hist3D) {
    // 1) INSERT without id (PostgreSQL genrates it automatically)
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
    float[] rgb = hist3D; // 256 dimensions
    float[] hsv = hist2D; // 96 dimensions
    float[] grad = hist1D; // 512 dimensions

    // 2) retrieve the generated id (extract specifically the "id" key)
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

  @Override
  public void update(final Image img, final String[] params) {
    // Not used
  }

  public List<String> getKeywords(final long id) {
    return jdbcTemplate.queryForList(
        "SELECT keyword FROM image_keywords WHERE image_id = ?", String.class, id);
  }

  public void addKeyword(final long id, final String keyword) {
    // Verify that image exists
    Image img = images.get(id);
    if (img == null) {
      throw new RuntimeException("Image introuvable : " + id);
    }

    // Insert into DB (ignore if the keyword already exists)
    jdbcTemplate.update(
        "INSERT INTO image_keywords (image_id, keyword) VALUES (?, ?) ON CONFLICT DO NOTHING",
        id,
        keyword);
  }

  public void deleteKeyword(final long id, final String keyword) {
    // Check that the keyword actually belongs to this image before deleting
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

  @Override
  public void delete(final Image img) {
    this.jdbcTemplate.update("DELETE FROM images WHERE id = ?", img.getId());

    // Use the actual filename
    Path filepath = Paths.get(imagesDirPath).resolve(img.getName());
    try {
      Files.deleteIfExists(filepath);
    } catch (IOException e) {
      throw new RuntimeException("Unable to delete file " + img.getName(), e);
    }
    images.remove(img.getId());
  }

  public List<String> retrieveAllKeywords() {
    return jdbcTemplate.queryForList(
        "SELECT DISTINCT keyword FROM image_keywords",
        String.class); // Use distinct cause some img could have same keyword
  }

  public List<Map<String, Object>> findSimilarImages(
      long targetImageId, String descriptorType, int limit) {
    String columnName =
        switch (descriptorType.toLowerCase()) {
          case "rgb" -> "rgb_hist";
          case "hsv" -> "hsv_hist";
          case "gradient" -> "gradient_hist";
          default -> throw new IllegalArgumentException("Unknown descriptor: " + descriptorType);
        };

    // <-> is the pgvector operator for Euclidean distance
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

  @Override
  public void afterPropertiesSet() throws Exception {

    initializeDatabaseSchema();

    images.clear();
    Path imagesDir = Paths.get(imagesDirPath);

    validateImageDirectory(imagesDir);
    loadImagesIntoMemory(imagesDir);
  }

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

  private void initializeDatabaseSchema() {
    // 1) Create table if absent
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

    // Create keywords table
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS image_keywords ("
            + "image_id bigint REFERENCES images(id), "
            + "keyword varchar(255), "
            + "PRIMARY KEY (image_id, keyword))");

    // Reset sequence
    Integer rowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM images", Integer.class);
    if (rowCount != null && rowCount == 0) {

      jdbcTemplate.execute("ALTER SEQUENCE images_id_seq RESTART WITH 1");
    }
  }

  private void validateImageDirectory(Path imagesDir) {
    // 2) Raise explicit error if folder doesn't exist (need 1)
    if (!Files.exists(imagesDir)) {
      throw new IllegalStateException(
          "The 'images' directory does not exist at: "
              + imagesDir.toAbsolutePath()
              + ". Please create it before starting the server.");
    }
  }

  public boolean existsByName(String name) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM images WHERE name = ?", Integer.class, name);
    return count != null && count > 0;
  }

  private void loadImagesIntoMemory(Path imagesDir) {
    // 4) DB -> memory
    jdbcTemplate.query(
        "SELECT id, name, type FROM images",
        (rs, rowNum) -> {
          Long id = rs.getLong("id");
          String name = rs.getString("name");

          // Use original filename directly to find file on disk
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
          return img; // to review
        });
  }
}
