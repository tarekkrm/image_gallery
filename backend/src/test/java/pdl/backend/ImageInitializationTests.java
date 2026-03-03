package pdl.backend;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest
public class ImageInitializationTests {

  @MockitoSpyBean
  private ImageDao imageDao;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @TempDir
  Path testImagesDir;
  

  @BeforeEach
  public void setUp() throws IOException {
    // 1. Nettoyage BDD
    jdbcTemplate.execute("DELETE FROM images");

    // 2. IMPORTANT : Injecter le chemin du dossier temporaire dans le DAO
    // On suppose que ton ImageDao a un champ ou une config pour le dossier
    org.springframework.test.util.ReflectionTestUtils.setField(
        imageDao, "imagesDirPath", testImagesDir.toString());
  }
	
  @Test
  public void imageInitializationShouldLoadSupportedImageFormats() throws Exception {
    createTestImage("1.jpg", new byte[]{ (byte) 0xFF, (byte) 0xD8 });
    createTestImage("2.png", new byte[]{ (byte) 0x89, 0x50 });
    createTestImage("3.jpeg", new byte[]{ (byte) 0xFF, (byte) 0xD8 });

    imageDao.afterPropertiesSet();

    // Maintenant tu auras bien 3, car le dossier est dédié à ce test
    assertEquals(3, imageDao.retrieveAll().size());
  }

  @Test
  public void imageInitializationShouldIgnoreUnsupportedFiles() throws Exception {
    createTestImage("1.jpg", new byte[]{ (byte) 0xFF, (byte) 0xD8 });
    createTestImage("2.png", new byte[]{ (byte) 0x89, 0x50 });

    // Non-image files — should be ignored
    createTestImage("3.txt", "This is a text document".getBytes());
    createTestImage("4.pdf", "This is a PDF".getBytes());
    createTestImage("5.js",  "console.log('hello')".getBytes());

    imageDao.afterPropertiesSet();

    assertEquals(2, imageDao.retrieveAll().size(),
        "Should load only 2 supported images, ignoring .txt, .pdf, .js files");
  }

  @Test
  public void imageInitializationShouldLoadOnlyDirectoryFiles() throws Exception {
    createTestImage("1.jpg", new byte[]{ (byte) 0xFF, (byte) 0xD8 });

    // Subdirectory images should be ignored
    Path subdir = testImagesDir.resolve("subdir");
    Files.createDirectory(subdir);
    Files.write(subdir.resolve("2.jpg"), new byte[]{ (byte) 0xFF, (byte) 0xD8 });

    imageDao.afterPropertiesSet();

    assertEquals(1, imageDao.retrieveAll().size(),
        "Should load only 1 image from root directory, ignoring subdirectories");
  }

  @Test
  public void imageInitializationShouldNotDuplicateExistingImages() throws Exception {
    createTestImage("1.jpg", new byte[]{ (byte) 0xFF, (byte) 0xD8 });

    imageDao.afterPropertiesSet();
    assertEquals(1, imageDao.retrieveAll().size(),
        "Should load 1 image on first initialization");

    // Second call must not duplicate
    imageDao.afterPropertiesSet();
    assertEquals(1, imageDao.retrieveAll().size(),
        "Should not duplicate images on second initialization");
  }

  @Test
  public void imageInitializationShouldThrowIfImagesDirMissing() {
    // On pointe vers un dossier qui n'existe vraiment pas
    org.springframework.test.util.ReflectionTestUtils.setField(
        imageDao, "imagesDirPath", "chemin/totalement/inexistant");

    assertThrows(IllegalStateException.class, () -> imageDao.afterPropertiesSet());
  }

  private void createTestImage(String filename, byte[] content) throws IOException {
    Files.write(testImagesDir.resolve(filename), content);
  }
}