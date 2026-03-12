package pdl.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
public class ImageSimilarityTests {

    @Autowired
    private ImageService imageService;

    @Autowired
    private ImageDao imageDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Disable DatabaseService to avoid scanning real images at startup
    @MockitoBean
    private DatabaseService databaseService;


    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        doNothing().when(databaseService).afterPropertiesSet();

        // 1. Aggressive cleanup: truncate ALL tables
        // Since DatabaseService is mocked, no "real" images will be reloaded anyway
        jdbcTemplate.update("DELETE FROM image_keywords");
        jdbcTemplate.update("DELETE FROM descriptors");
        jdbcTemplate.update("DELETE FROM images");

        // 2. Clear the HashMap cache as well
        Map<Long, Image> images = (Map<Long, Image>) ReflectionTestUtils.getField(imageDao, "images");
        if (images != null) {
            images.clear();
        }
    }

    @AfterEach
    @SuppressWarnings("unchecked")
    void tearDown() {
        // Aggressive cleanup: truncate ALL tables
        jdbcTemplate.update("DELETE FROM image_keywords");
        jdbcTemplate.update("DELETE FROM descriptors");
        jdbcTemplate.update("DELETE FROM images");

        // Clear the HashMap cache
        Map<Long, Image> images = (Map<Long, Image>) ReflectionTestUtils.getField(imageDao, "images");
        if (images != null) {
            images.clear();
        }
    }

    // ---------------------------------------------------------------
    // Helper: inserts directly into the database without going through imageDao.create()
    // to avoid nested connection issues in create()
    // ---------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private long createTestImage(String name, float val1, float val2) {
        // 1. Insert into images and retrieve the generated ID
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO images (name, type, width, height) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, name);
            ps.setString(2, "image/jpeg");
            ps.setInt(3, 1);
            ps.setInt(4, 1);
            return ps;
        }, keyHolder);

        long id = ((Number) keyHolder.getKeys().get("id")).longValue();

        // 2. Build the vectors - differentiate across all dimensions
        // to avoid ties in pgvector
        float[] rgbHist  = new float[512];
        rgbHist[0] = val1;
        rgbHist[1] = val2;

        float[] hsvHist  = new float[96];
        hsvHist[0] = val1;
        hsvHist[1] = val2;

        float[] gradHist = new float[256];
        gradHist[0] = val1;
        gradHist[1] = val2;

        // 3. Insert into descriptors
        jdbcTemplate.update(
            "INSERT INTO descriptors (img_id, rgb_hist, hsv_hist, gradient_hist) " +
            "VALUES (?, ?::vector, ?::vector, ?::vector)",
            id,
            formatVector(rgbHist),
            formatVector(hsvHist),
            formatVector(gradHist)
        );

        // 4. Add to the DAO's in-memory HashMap so retrieve() works
        Image img = new Image(id, name, new byte[]{0});
        Map<Long, Image> images = (Map<Long, Image>) ReflectionTestUtils.getField(imageDao, "images");
        images.put(id, img);

        return id;
    }

    private String formatVector(float[] array) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    // ---------------------------------------------------------------
    // Tests
    // ---------------------------------------------------------------

    @Test
    void testHappyPathSimilarityOrder() {
        // Image A: [1.0, 0.0, ...] - reference
        // Image B: [0.9, 0.1, ...] - close to A (Euclidean distance ≈ 0.14)
        // Image C: [0.0, 1.0, ...] - far from A (Euclidean distance ≈ 1.41)
        long idA = createTestImage("ImageA", 1.0f, 0.0f);
        long idB = createTestImage("ImageB", 0.9f, 0.1f);
        long idC = createTestImage("ImageC", 0.0f, 1.0f);

        List<Image> similar = imageService.searchSimilarImages(idA, "rgb", 10);

        assertThat(similar).hasSize(2);
        assertThat(similar.get(0).getId()).isEqualTo(idB); // The closest one first
        assertThat(similar.get(1).getId()).isEqualTo(idC); // The farthest one second
    }

    @Test
    void testSelfExclusion() {
        long idA = createTestImage("ImageA", 1.0f, 0.0f);
        createTestImage("ImageB", 0.5f, 0.5f);

        List<Image> similar = imageService.searchSimilarImages(idA, "rgb", 10);

        // The source image should not appear in the results
        assertThat(similar).extracting(Image::getId).doesNotContain(idA);
    }

    @Test
    void testInvalidIdThrowsException() {
        // ID 999999 does not exist - should throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () ->
            imageService.searchSimilarImages(999999L, "rgb", 10)
        );
    }

    @Test
    void testInvalidDescriptorThrowsException() {
        long id = createTestImage("Test", 0.5f, 0.5f);

        // Unknown descriptor type - should throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () ->
            imageService.searchSimilarImages(id, "invalid_type", 10)
        );
    }

    @Test
    void testEmptyResultsWhenSolo() {
        // Only one image in the database - no other images to return
        long id = createTestImage("Solo", 0.5f, 0.5f);

        List<Image> similar = imageService.searchSimilarImages(id, "rgb", 10);

        assertThat(similar).isEmpty();
    }

    @Test
    void testLimitIsRespected() {
        long idA = createTestImage("ImageA", 1.0f, 0.0f);
        createTestImage("ImageB", 0.9f, 0.05f);
        createTestImage("ImageC", 0.7f, 0.15f);
        createTestImage("ImageD", 0.4f, 0.30f);
        createTestImage("ImageE", 0.1f, 0.60f);

        // Request only 2 results among the 4 other images
        List<Image> similar = imageService.searchSimilarImages(idA, "rgb", 2);

        assertThat(similar).hasSize(2);
    }

    @Test
    void testAllDescriptorTypesWork() {
        long idA = createTestImage("ImageA", 1.0f, 0.0f);
        createTestImage("ImageB", 0.5f, 0.5f);

        // All 3 descriptor types should work without error
        assertThat(imageService.searchSimilarImages(idA, "rgb",      10)).hasSize(1);
        assertThat(imageService.searchSimilarImages(idA, "hsv",      10)).hasSize(1);
        assertThat(imageService.searchSimilarImages(idA, "gradient", 10)).hasSize(1);
    }
}