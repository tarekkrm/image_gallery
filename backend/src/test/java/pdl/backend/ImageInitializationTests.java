package pdl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

/** Integration tests covering image cache initialization from the configured image directory. */
@SpringBootTest
public class ImageInitializationTests {

  @Autowired private ImageDao imageDao;

  // Disable DatabaseService to avoid exhausting the connection pool
  // by processing real images at Spring context startup.
  @MockitoBean private DatabaseService databaseService;

  @Autowired private JdbcTemplate jdbcTemplate;

  @Value("${app.database.schema:public}")
  private String databaseSchema;

  @TempDir Path testImagesDir;

  /**
   * Prepares an isolated temporary images directory and cleans the backing tables.
   *
   * @throws Exception if the mocked startup sequence cannot be prepared
   */
  @BeforeEach
  public void setUp() throws Exception {
    doNothing().when(databaseService).afterPropertiesSet();

    // Cleanup order matters: remove children rows before parent rows.
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("image_keywords"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("descriptors"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("images"));

    ReflectionTestUtils.setField(imageDao, "imagesDirPath", testImagesDir.toString());
  }

  /** Cleans the image-related tables after each test to keep the suite isolated. */
  @AfterEach
  public void tearDown() {
    // Repeat the same cleanup order after each test to keep isolation stable.
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("image_keywords"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("descriptors"));
    jdbcTemplate.update("DELETE FROM " + qualifiedTable("images"));
  }

  // Helpers -----------------------------------------------------------------

  /**
   * Creates a simple colored image file in the temporary images directory.
   *
   * @param filename name of the test image file to create
   * @throws IOException if the file cannot be written
   */
  private void createTestImage(String filename) throws IOException {
    String fmt = filename.toLowerCase().endsWith(".png") ? "png" : "jpeg";
    BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    g.setColor(Color.RED);
    g.fillRect(0, 0, 10, 10);
    g.dispose();
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    ImageIO.write(img, fmt, baos);
    Files.write(testImagesDir.resolve(filename), baos.toByteArray());
  }

  /**
   * Creates a non-image file so unsupported extensions can be tested explicitly.
   *
   * @param filename name of the file to create
   * @param content textual content to write into the file
   * @throws IOException if the file cannot be written
   */
  private void createNonImageFile(String filename, String content) throws IOException {
    Files.write(testImagesDir.resolve(filename), content.getBytes());
  }

  /**
   * Inserts an image record into the database and writes the matching file on disk.
   *
   * @param filename file name to persist in both the database and temporary directory
   * @throws IOException if the image file cannot be created
   */
  private void insertImageInDb(String filename) throws IOException {
    createTestImage(filename);
    jdbcTemplate.update(
        "INSERT INTO "
            + qualifiedTable("images")
            + " (name, type, width, height) VALUES (?, ?, ?, ?)",
        filename,
        "image/jpeg",
        10,
        10);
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
  public void imageInitializationShouldLoadSupportedImageFormats() throws Exception {
    insertImageInDb("1.jpg");
    insertImageInDb("2.png");
    insertImageInDb("3.jpeg");

    imageDao.afterPropertiesSet();

    assertEquals(3, imageDao.retrieveAll().size());
  }

  @Test
  public void imageInitializationShouldIgnoreUnsupportedFiles() throws Exception {
    insertImageInDb("1.jpg");
    insertImageInDb("2.png");
    createNonImageFile("3.txt", "This is a text document");
    createNonImageFile("4.pdf", "This is a PDF");
    createNonImageFile("5.js", "console.log('hello')");

    imageDao.afterPropertiesSet();

    assertEquals(
        2,
        imageDao.retrieveAll().size(),
        "Should load only 2 supported images, ignoring .txt, .pdf, .js files");
  }

  @Test
  public void imageInitializationShouldLoadOnlyDirectoryFiles() throws Exception {
    insertImageInDb("1.jpg");

    Path subdir = testImagesDir.resolve("subdir");
    Files.createDirectory(subdir);
    BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    ImageIO.write(img, "jpeg", baos);
    Files.write(subdir.resolve("2.jpg"), baos.toByteArray());

    imageDao.afterPropertiesSet();

    assertEquals(
        1,
        imageDao.retrieveAll().size(),
        "Should load only 1 image from root directory, ignoring subdirectories");
  }

  @Test
  public void imageInitializationShouldNotDuplicateExistingImages() throws Exception {
    insertImageInDb("1.jpg");

    imageDao.afterPropertiesSet();
    assertEquals(1, imageDao.retrieveAll().size(), "Should load 1 image on first initialization");

    imageDao.afterPropertiesSet();
    assertEquals(
        1, imageDao.retrieveAll().size(), "Should not duplicate images on second initialization");
  }

  @Test
  public void imageInitializationShouldThrowIfImagesDirMissing() {
    ReflectionTestUtils.setField(imageDao, "imagesDirPath", "chemin/totalement/inexistant");

    assertThrows(IllegalStateException.class, () -> imageDao.afterPropertiesSet());
  }
}
