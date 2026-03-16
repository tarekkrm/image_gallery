package pdl.backend;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

@Service
@DependsOn("imageDao")
public class DatabaseService implements InitializingBean {

  @Autowired private ImageDao imageDao;

  @Autowired private ImageService imageService;

  @Value("${images.directory:images}")
  private String imagesDirPath;

  @Override
  public void afterPropertiesSet() throws Exception {
    Path imagesDir = Paths.get(imagesDirPath);
    syncDiskImagesToDatabase(imagesDir);
  }

  private void syncDiskImagesToDatabase(Path imagesDir) {
    try (var stream = Files.list(imagesDir)) {
      stream
          .filter(Files::isRegularFile)
          .filter(p -> !p.getFileName().toString().startsWith("."))
          .filter(p -> isSupportedImage(p.getFileName().toString()))
          .forEach(
              p -> {
                String filename = p.getFileName().toString();

                // Skip if already in DB
                if (imageDao.existsByName(filename)) return;

                try {
                  byte[] data = Files.readAllBytes(p);
                  BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(data));
                  if (buffered == null) return;
                  imageService.createAndIndex(filename, data);

                } catch (IOException e) {
                  System.err.println("Error with image " + filename + ": " + e.getMessage());
                }
              });
    } catch (IOException e) {
      throw new RuntimeException("Error scanning images directory", e);
    }
  }

  private boolean isSupportedImage(String filename) {
    String lower = filename.toLowerCase();
    return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png");
  }
}
