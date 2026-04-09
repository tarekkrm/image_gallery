package pdl.backend;

import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayS16;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;
import org.springframework.stereotype.Service;

/**
 * Computes the visual descriptors used to index images and compare their similarity.
 *
 * <p>The service exposes normalized gradient, HSV, and RGB histograms so higher layers can reuse a
 * single implementation for indexing and search.
 */
@Service
public class DescriptorService {
  private static final int BINS = 256;
  private static final int HOG_WINDOW_WIDTH = 64;
  private static final int HOG_WINDOW_HEIGHT = 128;
  private static final int HOG_CELL_SIZE = 8;
  private static final int HOG_BLOCK_SIZE = 2;
  private static final int HOG_ORIENTATION_BINS = 9;
  private static final double HOG_BIN_WIDTH_DEGREES = 180.0 / HOG_ORIENTATION_BINS;

  public static final int HOG_DESCRIPTOR_LENGTH =
      ((HOG_WINDOW_WIDTH / HOG_CELL_SIZE) - HOG_BLOCK_SIZE + 1)
          * ((HOG_WINDOW_HEIGHT / HOG_CELL_SIZE) - HOG_BLOCK_SIZE + 1)
          * HOG_BLOCK_SIZE
          * HOG_BLOCK_SIZE
          * HOG_ORIENTATION_BINS;

  /**
   * Normalizes a histogram so values represent pixel proportions instead of raw counts.
   *
   * @param hist histogram to normalize
   * @param width image width in pixels
   * @param height image height in pixels
   * @return the normalized histogram
   */
  public float[] normalize(float[] hist, int width, int height) {
    int totalPixels = width * height;

    for (int i = 0; i < hist.length; i++) {
      hist[i] = hist[i] / totalPixels;
    }

    return hist;
  }

  /**
   * Applies a convolution kernel to a grayscale image.
   *
   * @param input source grayscale image
   * @param output destination image receiving the convolution result
   * @param kernel convolution kernel to apply
   */
  public static void convolution(GrayU8 input, GrayS16 output, int[][] kernel) {
    int radius = kernel.length / 2;
    for (int y = radius; y < input.height - radius; y++) {
      for (int x = radius; x < input.width - radius; x++) {
        int sum = 0;
        for (int i = -radius; i <= radius; i++) {
          for (int j = -radius; j <= radius; j++) {
            sum += input.get(x + j, y + i) * kernel[i + radius][j + radius];
          }
        }
        output.set(x, y, (short) sum);
      }
    }
  }

  /**
   * Computes a normalized histogram of gradient orientations using Sobel derivatives.
   *
   * @param image grayscale image used to compute the descriptor
   * @return normalized gradient histogram
   */
  public float[] computeGradientHistogram(GrayU8 image) {
    float[] hist = new float[BINS];
    // Create two matrices to store horizontal and vertical derivatives.
    GrayS16 derivX = new GrayS16(image.width, image.height);
    GrayS16 derivY = new GrayS16(image.width, image.height);
    // Sobel kernels used to estimate image gradients.
    int[][] kernelX = {{-1, 0, 1}, {-2, 0, 2}, {-1, 0, 1}};
    int[][] kernelY = {{-1, -2, -1}, {0, 0, 0}, {1, 2, 1}};

    convolution(image, derivX, kernelX);
    convolution(image, derivY, kernelY);

    for (int y = 0; y < image.height; y++) {
      for (int x = 0; x < image.width; x++) {
        int dx = derivX.get(x, y);
        int dy = derivY.get(x, y);
        // Compute the gradient orientation in the range [-pi, pi].
        double angle = Math.atan2(dy, dx);
        // Convert the angle to a histogram bin index.
        int bin = (int) (((angle + Math.PI) / (2.0 * Math.PI)) * (BINS - 1));
        hist[bin]++;
      }
    }

    return normalize(hist, image.width, image.height);
  }

  /**
   * Computes a normalized histogram over hue and saturation values.
   *
   * @param hsvImage HSV image used to compute the descriptor
   * @return normalized HSV histogram
   */
  public float[] computeHSVHistogram(Planar<GrayF32> hsvImage) {
    int hBins = 12;
    int sBins = 8;
    float[] hist = new float[hBins * sBins]; // Stored in 1D form to keep a vector descriptor.

    GrayF32 bandH = hsvImage.getBand(0); // Hue in [0, 2pi].
    GrayF32 bandS = hsvImage.getBand(1); // Saturation in [0, 1].

    for (int y = 0; y < hsvImage.height; y++) {
      for (int x = 0; x < hsvImage.width; x++) {
        float h = bandH.get(x, y);
        float s = bandS.get(x, y);

        int binH = (int) (h / (2.0f * (float) Math.PI) * hBins); // Hue bin index.
        int binS = (int) (s * sBins); // Saturation bin index.

        // Clamp the cast result to remain inside the histogram bounds.
        if (binH >= hBins) binH = hBins - 1;
        if (binS >= sBins) binS = sBins - 1;

        hist[binH * sBins + binS]++;
      }
    }

    return normalize(hist, hsvImage.width, hsvImage.height);
  }

  /**
   * Resizes the grayscale image to the canonical 64×128 HOG window using bilinear interpolation.
   */
  private GrayU8 resizeForHog(GrayU8 image) {
    GrayU8 resized = new GrayU8(HOG_WINDOW_WIDTH, HOG_WINDOW_HEIGHT);

    if (image.width == 0 || image.height == 0) {
      return resized;
    }

    for (int y = 0; y < HOG_WINDOW_HEIGHT; y++) {
      double sourceY =
          HOG_WINDOW_HEIGHT == 1 ? 0.0 : y * (image.height - 1.0) / (HOG_WINDOW_HEIGHT - 1.0);
      int y0 = (int) Math.floor(sourceY);
      int y1 = Math.min(y0 + 1, image.height - 1);
      double wy = sourceY - y0;

      for (int x = 0; x < HOG_WINDOW_WIDTH; x++) {
        double sourceX =
            HOG_WINDOW_WIDTH == 1 ? 0.0 : x * (image.width - 1.0) / (HOG_WINDOW_WIDTH - 1.0);
        int x0 = (int) Math.floor(sourceX);
        int x1 = Math.min(x0 + 1, image.width - 1);
        double wx = sourceX - x0;

        double top = image.get(x0, y0) * (1.0 - wx) + image.get(x1, y0) * wx;
        double bottom = image.get(x0, y1) * (1.0 - wx) + image.get(x1, y1) * wx;
        int interpolated = (int) Math.round(top * (1.0 - wy) + bottom * wy);
        resized.set(x, y, interpolated);
      }
    }

    return resized;
  }

  /** Returns a grayscale value while replicating the closest border pixel outside the image. */
  private int getClamped(GrayU8 image, int x, int y) {
    int clampedX = Math.max(0, Math.min(x, image.width - 1));
    int clampedY = Math.max(0, Math.min(y, image.height - 1));
    return image.get(clampedX, clampedY);
  }

  /**
   * Computes a Dalal-Triggs-style HOG descriptor on the whole image.
   *
   * <p>The image is first resized to 64×128, then divided into 8×8 cells. Each pixel votes with its
   * gradient magnitude into two consecutive unsigned-orientation bins over [0°, 180°). The final
   * descriptor concatenates all 2×2-cell blocks with a one-cell stride, yielding 3780 values.
   *
   * @param image grayscale image used to compute the descriptor
   * @return block-normalized HOG descriptor vector of size 3780
   */
  public float[] computeSpatialHistogram(GrayU8 image) {
    GrayU8 resized = resizeForHog(image);
    int cellsX = HOG_WINDOW_WIDTH / HOG_CELL_SIZE;
    int cellsY = HOG_WINDOW_HEIGHT / HOG_CELL_SIZE;
    float[][][] cellHistograms = new float[cellsY][cellsX][HOG_ORIENTATION_BINS];

    for (int y = 0; y < HOG_WINDOW_HEIGHT; y++) {
      for (int x = 0; x < HOG_WINDOW_WIDTH; x++) {
        double dx = getClamped(resized, x + 1, y) - getClamped(resized, x - 1, y);
        double dy = getClamped(resized, x, y + 1) - getClamped(resized, x, y - 1);
        double magnitude = Math.sqrt(dx * dx + dy * dy);

        double angleDegrees = Math.toDegrees(Math.atan2(dy, dx));
        if (angleDegrees < 0.0) {
          angleDegrees += 180.0;
        }
        if (angleDegrees >= 180.0) {
          angleDegrees -= 180.0;
        }

        int primaryBin = (int) (angleDegrees / HOG_BIN_WIDTH_DEGREES);
        if (primaryBin >= HOG_ORIENTATION_BINS) {
          primaryBin = HOG_ORIENTATION_BINS - 1;
        }
        int secondaryBin = (primaryBin + 1) % HOG_ORIENTATION_BINS;
        double binStart = primaryBin * HOG_BIN_WIDTH_DEGREES;
        double secondaryWeight = (angleDegrees - binStart) / HOG_BIN_WIDTH_DEGREES;
        double primaryWeight = 1.0 - secondaryWeight;

        int cellX = x / HOG_CELL_SIZE;
        int cellY = y / HOG_CELL_SIZE;
        cellHistograms[cellY][cellX][primaryBin] += (float) (magnitude * primaryWeight);
        cellHistograms[cellY][cellX][secondaryBin] += (float) (magnitude * secondaryWeight);
      }
    }

    float[] descriptor = new float[HOG_DESCRIPTOR_LENGTH];
    int blockIndex = 0;
    for (int blockY = 0; blockY <= cellsY - HOG_BLOCK_SIZE; blockY++) {
      for (int blockX = 0; blockX <= cellsX - HOG_BLOCK_SIZE; blockX++) {
        double squaredNorm = 0.0;
        for (int localY = 0; localY < HOG_BLOCK_SIZE; localY++) {
          for (int localX = 0; localX < HOG_BLOCK_SIZE; localX++) {
            for (int bin = 0; bin < HOG_ORIENTATION_BINS; bin++) {
              double value = cellHistograms[blockY + localY][blockX + localX][bin];
              squaredNorm += value * value;
            }
          }
        }

        double norm = Math.sqrt(squaredNorm);
        for (int localY = 0; localY < HOG_BLOCK_SIZE; localY++) {
          for (int localX = 0; localX < HOG_BLOCK_SIZE; localX++) {
            for (int bin = 0; bin < HOG_ORIENTATION_BINS; bin++) {
              double value = cellHistograms[blockY + localY][blockX + localX][bin];
              descriptor[blockIndex++] = norm == 0.0 ? 0.0f : (float) (value / norm);
            }
          }
        }
      }
    }

    return descriptor;
  }

  /**
   * Computes a compact normalized RGB histogram by grouping color intensities into bins.
   *
   * @param rgbImage RGB image used to compute the descriptor
   * @return normalized RGB histogram
   */
  public float[] computeRGBHistogram(Planar<GrayU8> rgbImage) {
    int bins = 8;
    int divisor = 256 / bins; // Regroups similar RGB values into the same bucket.
    // A small number of bins keeps the descriptor compact and robust to small color variations.
    float[] hist = new float[bins * bins * bins];
    // Retrieve the three bands corresponding to red, green and blue.
    GrayU8 bandR = rgbImage.getBand(0);
    GrayU8 bandG = rgbImage.getBand(1);
    GrayU8 bandB = rgbImage.getBand(2);
    for (int y = 0; y < rgbImage.height; y++) {
      for (int x = 0; x < rgbImage.width; x++) {
        // Map pixel intensities from [0,255] to bin indices.
        int binR = bandR.get(x, y) / divisor;
        int binG = bandG.get(x, y) / divisor;
        int binB = bandB.get(x, y) / divisor;

        // Flatten the 3D coordinates (R, G, B) into one vector index.
        int index = (binR * bins * bins) + (binG * bins) + binB;

        hist[index]++;
      }
    }

    return normalize(hist, rgbImage.width, rgbImage.height);
  }
}
