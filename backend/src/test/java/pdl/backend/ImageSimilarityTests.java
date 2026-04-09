package pdl.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

/** Integration tests covering image similarity search behavior across descriptor types. */
@SpringBootTest
@Transactional
public class ImageSimilarityTests {

  @Autowired private ImageService imageService;

  @Autowired private ImageDao imageDao;

  @Autowired private JdbcTemplate jdbcTemplate;

  @Value("${app.database.schema:public}")
  private String databaseSchema;

  // Disable DatabaseService to avoid scanning real images at startup.
  @MockitoBean private DatabaseService databaseService;

  /**
   * Clears the database tables and DAO cache before each similarity scenario.
   *
   * @throws Exception if the mocked startup sequence cannot be prepared
   */
  @BeforeEach
  @SuppressWarnings("unchecked")
  void setUp() throws Exception {
    doNothing().when(databaseService).afterPropertiesSet();

    // Reset every table in the dedicated PostgreSQL test schema.
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("image_keywords"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("descriptors"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("images"));

    // Clear the DAO cache as well so retrieve() matches the database state.
    Map<Long, Image> images = (Map<Long, Image>) ReflectionTestUtils.getField(imageDao, "images");
    if (images != null) {
      images.clear();
    }
  }

  /** Clears the database tables and DAO cache after each similarity scenario. */
  @AfterEach
  @SuppressWarnings("unchecked")
  void tearDown() {
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("image_keywords"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("descriptors"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("images"));

    Map<Long, Image> images = (Map<Long, Image>) ReflectionTestUtils.getField(imageDao, "images");
    if (images != null) {
      images.clear();
    }
  }

  // Helpers -----------------------------------------------------------------

  /**
   * Inserts a deterministic test image with descriptors through the DAO so the similarity query
   * exercises the real PostgreSQL pgvector path.
   *
   * @param name logical name assigned to the inserted image
   * @param val1 first descriptor seed value
   * @param val2 second descriptor seed value
   * @return identifier assigned to the inserted image
   */
  private long createTestImage(String name, float val1, float val2) {
    // Build descriptors with slight variation to avoid ties in pgvector distances.
    float[] rgbHist = new float[512];
    rgbHist[0] = val1;
    rgbHist[1] = val2;

    float[] hsvHist = new float[96];
    hsvHist[0] = val1;
    hsvHist[1] = val2;

    float[] gradHist = new float[256];
    gradHist[0] = val1;
    gradHist[1] = val2;

    float[] hogHist = new float[DescriptorService.HOG_DESCRIPTOR_LENGTH];
    hogHist[0] = val1;
    hogHist[1] = val2;

    Image img = new Image(name, new byte[] {0}, 1, 1, "image/jpeg");
    long id = imageDao.create(img, gradHist, hsvHist, rgbHist);
    imageDao.storeHogDescriptor(id, hogHist);
    return id;
  }

  /**
   * Returns the schema-qualified table name used by PostgreSQL integration tests.
   *
   * @param tableName unqualified table name
   * @return schema-qualified table name
   */
  private String qualifiedTable(String tableName) {
    return databaseSchema == null
            || databaseSchema.isBlank()
            || databaseSchema.equalsIgnoreCase("public")
        ? tableName
        : databaseSchema + "." + tableName;
  }

  // Tests -------------------------------------------------------------------

  @Test
  void testHappyPathSimilarityOrder() {
    long idA = createTestImage("ImageA", 1.0f, 0.0f);
    long idB = createTestImage("ImageB", 0.9f, 0.1f);
    long idC = createTestImage("ImageC", 0.0f, 1.0f);

    List<Map<String, Object>> similar = imageService.searchSimilarImages(idA, "rgb", 10);

    assertThat(similar).hasSize(2);
    assertThat(similar.get(0).get("id")).isEqualTo(idB); // Closest match first.
    assertThat(similar.get(1).get("id")).isEqualTo(idC); // Farthest match second.
    assertThat(similar.get(0)).containsKey("score");
  }

  @Test
  void testSelfExclusion() {
    long idA = createTestImage("ImageA", 1.0f, 0.0f);
    createTestImage("ImageB", 0.5f, 0.5f);

    List<Map<String, Object>> similar = imageService.searchSimilarImages(idA, "rgb", 10);

    // The source image must never appear in its own result list.
    assertThat(similar).extracting(map -> map.get("id")).doesNotContain(idA);
  }

  @Test
  void testInvalidIdThrowsException() {
    assertThrows(
        IllegalArgumentException.class, () -> imageService.searchSimilarImages(999999L, "rgb", 10));
  }

  @Test
  void testInvalidDescriptorThrowsException() {
    long id = createTestImage("Test", 0.5f, 0.5f);

    assertThrows(
        IllegalArgumentException.class,
        () -> imageService.searchSimilarImages(id, "invalid_type", 10));
  }

  @Test
  void testEmptyResultsWhenSolo() {
    long id = createTestImage("Solo", 0.5f, 0.5f);

    List<Map<String, Object>> similar = imageService.searchSimilarImages(id, "rgb", 10);

    assertThat(similar).isEmpty();
  }

  @Test
  void testLimitIsRespected() {
    long idA = createTestImage("ImageA", 1.0f, 0.0f);
    createTestImage("ImageB", 0.9f, 0.05f);
    createTestImage("ImageC", 0.7f, 0.15f);
    createTestImage("ImageD", 0.4f, 0.30f);
    createTestImage("ImageE", 0.1f, 0.60f);

    List<Map<String, Object>> similar = imageService.searchSimilarImages(idA, "rgb", 2);

    assertThat(similar).hasSize(2);
  }

  @Test
  void testAllDescriptorTypesWork() {
    long idA = createTestImage("ImageA", 1.0f, 0.0f);
    createTestImage("ImageB", 0.5f, 0.5f);

    assertThat(imageService.searchSimilarImages(idA, "rgb", 10)).hasSize(1);
    assertThat(imageService.searchSimilarImages(idA, "hsv", 10)).hasSize(1);
    assertThat(imageService.searchSimilarImages(idA, "gradient", 10)).hasSize(1);
    assertThat(imageService.searchSimilarImages(idA, "hog", 10)).hasSize(1);
  }

  @Test
  void testHogSimilarityOrder() {
    long idA = createTestImage("ImageA", 1.0f, 0.0f);
    long idB = createTestImage("ImageB", 0.9f, 0.1f);
    long idC = createTestImage("ImageC", 0.0f, 1.0f);

    List<Map<String, Object>> similar = imageService.searchSimilarImages(idA, "hog", 10);

    assertThat(similar).hasSize(2);
    assertThat(similar.get(0).get("id")).isEqualTo(idB);
    assertThat(similar.get(1).get("id")).isEqualTo(idC);
  }
}
