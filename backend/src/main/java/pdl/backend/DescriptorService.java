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
