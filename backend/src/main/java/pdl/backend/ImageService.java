package pdl.backend;

import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;

/**
 * Coordinates image decoding, descriptor extraction, persistence, and metadata projection.
 *
 * <p>This service holds the application-level logic around images while delegating storage and
 * descriptor computation to dedicated collaborators.
 */
@Service
public class ImageService {

  private final ImageDao imageDao;

  private final DescriptorService descriptorService;

  @Value("${images.directory:images}")
  private String imagesDirPath;

  /**
   * Creates the service with its persistence and descriptor dependencies.
   *
   * @param imageDao DAO used to persist images and metadata
   * @param descriptorService service used to compute image descriptors
   */
  public ImageService(ImageDao imageDao, DescriptorService descriptorService) {
    this.imageDao = imageDao;
    this.descriptorService = descriptorService;
  }

  /**
   * Decodes image bytes, computes descriptors, persists the image, and saves it on disk.
   *
   * @param name original file name of the uploaded image
   * @param data binary content of the uploaded image
   */
  public void createAndIndex(String name, byte[] data) {
    // Convert uploaded bytes into BoofCV-compatible image representations.
    try {
      BufferedImage buffered =
          ImageIO.read(new ByteArrayInputStream(data)); // BoofCV helpers do not take raw bytes.
      if (buffered == null) {
        throw new IOException("corrupt file");
      }
      int width = buffered.getWidth();
      int height = buffered.getHeight();

      String type =
          MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM).toString();
      GrayU8 gray = new GrayU8(width, height); // Grayscale matrix used for gradient descriptors.
      ConvertBufferedImage.convertFrom(buffered, gray, true);

      Planar<GrayU8> planarRgb = new Planar<>(GrayU8.class, width, height, 3);
      ConvertBufferedImage.convertFrom(buffered, planarRgb, true);

      Planar<GrayF32> planarHsv = new Planar<>(GrayF32.class, width, height, 3);
      ConvertBufferedImage.convertFrom(buffered, planarHsv, true);

      // Compute the descriptors before persisting the image.
      float[] hist1D = descriptorService.computeGradientHistogram(gray);
      float[] hist2D = descriptorService.computeHSVHistogram(planarHsv);
      float[] hist3D = descriptorService.computeRGBHistogram(planarRgb);
      float[] hogDesc = descriptorService.computeSpatialHistogram(gray);

      // Create the image object and let the database assign its identifier.
      Image img = new Image(name, data, width, height, type);

      long id = imageDao.create(img, hist1D, hist2D, hist3D);
      img.setId(id);
      // Store the spatial HOG descriptor separately so the Dao interface stays unchanged.
      imageDao.storeHogDescriptor(id, hogDesc);

      // Store the uploaded file on disk using its original file name.
      String outPath = imagesDirPath + "/" + img.getName();

      try (FileOutputStream fos = new FileOutputStream(outPath)) {
        fos.write(img.getData());
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /** Recomputes missing HOG descriptors for images that were indexed before the HOG migration. */
  public void refreshMissingHogDescriptors() {
    for (Image image : imageDao.retrieveAll()) {
      if (imageDao.hasHogDescriptor(image.getId())) {
        continue;
      }

      try {
        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(image.getData()));
        if (buffered == null) {
          continue;
        }

        GrayU8 gray = new GrayU8(buffered.getWidth(), buffered.getHeight());
        ConvertBufferedImage.convertFrom(buffered, gray, true);
        imageDao.storeHogDescriptor(image.getId(), descriptorService.computeSpatialHistogram(gray));
      } catch (IOException e) {
        throw new RuntimeException("Unable to recompute HOG for image " + image.getId(), e);
      }
    }
  }

  /**
   * Builds the metadata payload exposed by the API for a stored image.
   *
   * @param img image whose metadata must be exposed
   * @return map that will be serialized as JSON by Spring/Jackson
   */
  public Map<String, Object> getImageMetadata(Image img) {
    Map<String, Object> response = new HashMap<>();
    response.put("name", img.getName());
    response.put("type", img.getType());
    response.put("keywords", imageDao.getKeywords(img.getId()));
    response.put("size", img.getWidth() + "x" + img.getHeight());
    return response; // Returned as JSON through Jackson.
  }

  /**
   * Searches for images similar to a source image using the selected descriptor type.
   *
   * @param imageId identifier of the source image
   * @param descriptorType descriptor family to compare
   * @param limit maximum number of similar images to return
   * @return list of similar image identifiers and scores
   * @throws IllegalArgumentException if the source image does not exist
   */
  public List<Map<String, Object>> searchSimilarImages(
      long imageId, String descriptorType, int limit) {
    if (imageDao.retrieve(imageId).isEmpty()) {
      throw new IllegalArgumentException("Source image not found: " + imageId);
    }
    return imageDao.findSimilarImages(imageId, descriptorType, limit);
  }
}
