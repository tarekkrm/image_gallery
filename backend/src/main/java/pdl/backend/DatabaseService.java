package pdl.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.imageio.ImageIO;

import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.Planar;
import org.springframework.http.MediaType;

@Service
public class DatabaseService implements InitializingBean {

    @Autowired
    private ImageDao imageDao;

    @Autowired
    private DescriptorService descriptorService;

    @Value("${images.directory:../images}")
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
                .filter(p -> isSupportedImage(p.getFileName().toString()))
                .forEach(p -> {
                    String filename = p.getFileName().toString();

                    // Skip if already in DB
                    if (imageDao.existsByName(filename)) return;

                    try {
                        byte[] data = Files.readAllBytes(p);
                        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(data));
                        if (buffered == null) return;

                        int width = buffered.getWidth();
                        int height = buffered.getHeight();
                        String type = getMimeType(filename);

                        // Compute descriptors
                        GrayU8 gray = new GrayU8(width, height);
                        ConvertBufferedImage.convertFrom(buffered, gray, true);

                        Planar<GrayU8> planarRgb = new Planar<>(GrayU8.class, width, height, 3);
                        ConvertBufferedImage.convertFrom(buffered, planarRgb, true);

                        Planar<GrayF32> planarHsv = new Planar<>(GrayF32.class, width, height, 3);
                        ConvertBufferedImage.convertFrom(buffered, planarHsv, true);

                        float[] hist1D = descriptorService.computeGradientHistogram(gray);
                        float[] hist2D = descriptorService.computeHSVHistogram(planarHsv);
                        float[] hist3D = descriptorService.computeRGBHistogram(planarRgb);

                        Image img = new Image(filename, data, hist1D, hist2D, hist3D, width, height, type);
                        imageDao.create(img);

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

    private String getMimeType(String filename) {
        if (filename.toLowerCase().endsWith(".png")) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        return MediaType.IMAGE_JPEG_VALUE;
    }
}