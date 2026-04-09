package pdl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boofcv.alg.misc.ImageMiscOps;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests covering the histogram descriptors computed by {@link DescriptorService}. */
public class DescriptorServiceTests {

  private DescriptorService service;
  private static final int BINS = 256; // Classic histogram range for 8-bit values.

  /** Recreates the descriptor service before each unit test. */
  @BeforeEach
  public void setUp() {
    service = new DescriptorService();
  }

  @Test
  public void testHistogramBlackImage() {
    // Uniform black image: every gradient orientation should collapse into the same bin.
    GrayU8 image = new GrayU8(10, 10);
    ImageMiscOps.fill(image, 0); // Fill all pixels with black.

    float[] hist = service.computeGradientHistogram(image);

    assertEquals(BINS, hist.length, "length of hist must are 256");
    assertEquals(1.0f, hist[127], 0.001, "all pixels need to be in index of 0 angle");
  }

  @Test
  public void testHistogramNonTrivial() {
    // Create a small image with multiple intensity zones to avoid a trivial histogram.
    GrayU8 image = new GrayU8(4, 4);
    ImageMiscOps.fill(image, 0);
    for (int y = 0; y < 2; y++) {
      for (int x = 0; x < 2; x++) {
        image.set(x, y, 100);
        image.set(x + 2, y + 2, 200);
      }
    }

    float[] hist = service.computeGradientHistogram(image);

    // The histogram is normalized, so its total mass should stay equal to 1.
    float sum = 0;
    for (float val : hist) sum += val;
    assertEquals(1.0f, sum, 0.001);

    assertTrue(hist[127] < 1.0f, "Some pixels need to be out of angle 0");
  }

  @Test
  public void testHSHistogramRedImage() {
    Planar<GrayF32> hsvImage = new Planar<>(GrayF32.class, 10, 10, 3);

    // Full red in HSV: H=0.0, S=1.0, V=255.
    ImageMiscOps.fill(hsvImage.getBand(0), 0.0f);
    ImageMiscOps.fill(hsvImage.getBand(1), 1.0f);
    ImageMiscOps.fill(hsvImage.getBand(2), 255.0f);

    float[] hist = service.computeHSVHistogram(hsvImage);

    // With 12 hue bins and 8 saturation bins, pure red lands in index 7.
    assertEquals(1.0f, hist[7], 0.001f, "red must be in saturation bin of first hue");
    assertEquals(0.0f, hist[0], 0.001f, "bin 0 (S=0) must be empty");
  }

  @Test
  public void testHSHistogramGrayImage() {
    Planar<GrayF32> hsvImage = new Planar<>(GrayF32.class, 10, 10, 3);

    // Gray pixel (S=0.0) with a middle hue value around PI.
    float testHue = (float) Math.PI;
    ImageMiscOps.fill(hsvImage.getBand(0), testHue);
    ImageMiscOps.fill(hsvImage.getBand(1), 0.0f); // Full gray.
    ImageMiscOps.fill(hsvImage.getBand(2), 128.0f);

    float[] hist = service.computeHSVHistogram(hsvImage);

    int hBins = 12;
    int sBins = 8;
    int expectedBinH = (int) (testHue / (2.0f * (float) Math.PI) * hBins);
    int expectedBinS = 0; // Because S=0.0.
    int expectedIndex = expectedBinH * sBins + expectedBinS;

    assertEquals(1.0f, hist[expectedIndex], 0.001f, "gray image must be in bin " + expectedIndex);
  }

  @Test
  public void testRGBHistogramExtremes() {
    // Image 2x1: one black pixel and one white pixel.
    Planar<GrayU8> rgbImage = new Planar<>(GrayU8.class, 2, 1, 3);

    for (int b = 0; b < 3; b++) rgbImage.getBand(b).set(0, 0, 0);
    for (int b = 0; b < 3; b++) rgbImage.getBand(b).set(1, 0, 255);

    float[] hist = service.computeRGBHistogram(rgbImage);

    // Black maps to index 0, white maps to index 511.
    assertEquals(0.5f, hist[0], 0.001f, "black must be 50% of image (index 0)");
    assertEquals(0.5f, hist[511], 0.001f, "White must be 50% of image (index 511)");
  }

  @Test
  public void testRGBHistogramPureRed() {
    Planar<GrayU8> rgbImage = new Planar<>(GrayU8.class, 10, 10, 3);

    // Pure red means max red and zero on the other two channels.
    ImageMiscOps.fill(rgbImage.getBand(0), 255);
    ImageMiscOps.fill(rgbImage.getBand(1), 0);
    ImageMiscOps.fill(rgbImage.getBand(2), 0);

    float[] hist = service.computeRGBHistogram(rgbImage);

    // Pure red maps to the highest red bucket with empty green and blue buckets.
    assertEquals(1.0f, hist[448], 0.001f, "Image must be full red");
  }

  @Test
  public void testHogDescriptorLengthAndUniformImage() {
    GrayU8 image = new GrayU8(32, 32);
    ImageMiscOps.fill(image, 42);

    float[] descriptor = service.computeSpatialHistogram(image);

    assertEquals(DescriptorService.HOG_DESCRIPTOR_LENGTH, descriptor.length);
    for (float value : descriptor) {
      assertEquals(0.0f, value, 0.0001f, "uniform images should have no gradient energy");
    }
  }

  @Test
  public void testHogBlocksAreL2Normalized() {
    GrayU8 image = new GrayU8(64, 128);
    for (int y = 0; y < image.height; y++) {
      for (int x = 0; x < image.width; x++) {
        image.set(x, y, Math.min(255, x * 4));
      }
    }

    float[] descriptor = service.computeSpatialHistogram(image);

    assertEquals(DescriptorService.HOG_DESCRIPTOR_LENGTH, descriptor.length);
    double squaredNorm = 0.0;
    for (int i = 0; i < 36; i++) {
      squaredNorm += descriptor[i] * descriptor[i];
    }
    assertEquals(
        1.0, Math.sqrt(squaredNorm), 0.0001, "each non-empty HOG block must be L2-normalized");
  }
}
