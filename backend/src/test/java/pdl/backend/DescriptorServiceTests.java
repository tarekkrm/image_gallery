package pdl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import boofcv.alg.misc.ImageMiscOps;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;

public class DescriptorServiceTests {

    private DescriptorService service;
    private static final int BINS = 256; // classic hist 0-255

    @BeforeEach
    public void setUp() {
        service = new DescriptorService();
    }

    @Test
    public void testHistogramBlackImage() {
        // img 10x10
        GrayU8 image = new GrayU8(10, 10); 
        ImageMiscOps.fill(image, 0); //fill img pixel with black 

        float[] hist = service.computeGrayHistogram(image);

        
        assertEquals(BINS, hist.length, "length of hist must are 256");
        assertEquals(1.0f, hist[0], 0.001, "all pixels need to be in first index");
        assertEquals(0.0f, hist[255], 0.001, "last index need to be 0");
    }

    @Test
    public void testHistogramWhiteImage() {
        // img 10x10
        GrayU8 image = new GrayU8(10, 10);
        ImageMiscOps.fill(image, 255); //fill with black

        float[] hist = service.computeGrayHistogram(image);

        
        assertEquals(1.0f, hist[255], 0.001, "all pixels need to be in last index");
        assertEquals(0.0f, hist[0], 0.001, "First index need to be 0");
    }

    @Test
    public void testHistogramNonTrivial() {
        // img 4x4 with 4 pixels at 100 and 4 pixels at 200 
        GrayU8 image = new GrayU8(4, 4);
        ImageMiscOps.fill(image, 0);
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 2; x++) {
                image.set(x, y, 100); 
                image.set(x + 2, y + 2, 200); 
            }
        }

        float[] hist = service.computeGrayHistogram(image);

        // sum should be 1 
        float sum = 0;
        for (float val : hist) sum += val;
        assertEquals(1.0f, sum, 0.001);

        
        assertEquals(0.5f, hist[0], 0.001, "8/16 pixels should be 0");
        assertEquals(0.25f, hist[100], 0.001, "4/16 pixels should be 100");
        assertEquals(0.25f, hist[200], 0.001, "4/16 pixels should be 200");
    }

    @Test
    public void testHSHistogramRedImage() {
        // Img 10x10
        Planar<GrayF32> hsvImage = new Planar<>(GrayF32.class, 10, 10, 3);
    
    // Full red in HSV : H=0.0, S=1.0, V=255
        ImageMiscOps.fill(hsvImage.getBand(0), 0.0f); // Teinte 0
        ImageMiscOps.fill(hsvImage.getBand(1), 1.0f); // Saturation max
        ImageMiscOps.fill(hsvImage.getBand(2), 255.0f);

        float[] hist = service.computeHSVHistogram(hsvImage);

    // if 12 bins H and 8 bins S (Total 96)
    // Red (H=0, S=1) must be in bin H=0 et S=7 (last saturation bin)
    // Index = binH * numBinsS + binS = 0 * 8 + 7 = 7
        assertEquals(1.0f, hist[7], 0.001f, "red must be in saturation bin of first hue");
        assertEquals(0.0f, hist[0], 0.001f, "bin 0 (S=0) must be empty");
}

    @Test
    public void testHSHistogramGrayImage() {
        Planar<GrayF32> hsvImage = new Planar<>(GrayF32.class, 10, 10, 3);
    
        // gray pixel (S=0.0) with middle hue(PI)
        float testHue = (float) Math.PI; 
        ImageMiscOps.fill(hsvImage.getBand(0), testHue); 
        ImageMiscOps.fill(hsvImage.getBand(1), 0.0f);   // full gray
        ImageMiscOps.fill(hsvImage.getBand(2), 128.0f);

        float[] hist = service.computeHSVHistogram(hsvImage);

        int hBins = 12;
        int sBins = 8;
        int expectedBinH = (int) (testHue / (2.0f * (float)Math.PI) * hBins);
        int expectedBinS = 0; // Car S=0.0
        int expectedIndex = expectedBinH * sBins + expectedBinS;

        assertEquals(1.0f, hist[expectedIndex], 0.001f, 
            "gray image must be in bin " + expectedIndex);
    }

    @Test
    public void testRGBHistogramExtremes() {
        // Image 2x1 : dark pixel (0,0,0) and white pixel (255,255,255)
        Planar<GrayU8> rgbImage = new Planar<>(GrayU8.class, 2, 1, 3);
    
        // left pixel black
        for(int b=0; b<3; b++) rgbImage.getBand(b).set(0, 0, 0);
        //right pixel white 
        for(int b=0; b<3; b++) rgbImage.getBand(b).set(1, 0, 255);

        float[] hist = service.computeRGBHistogram(rgbImage);

        // Index black : (0 * 64) + (0 * 8) + 0 = 0
        // Index white: (7 * 64) + (7 * 8) + 7 = 511
    
        assertEquals(0.5f, hist[0], 0.001f, "black must be 50% of image (index 0)");
        assertEquals(0.5f, hist[511], 0.001f, "White must be 50% of image (index 511)");
    }
    @Test
    public void testRGBHistogramPureRed() {
        Planar<GrayU8> rgbImage = new Planar<>(GrayU8.class, 10, 10, 3);
    
        // R=255, G=0, B=0
        ImageMiscOps.fill(rgbImage.getBand(0), 255);
        ImageMiscOps.fill(rgbImage.getBand(1), 0);
        ImageMiscOps.fill(rgbImage.getBand(2), 0);

        float[] hist = service.computeRGBHistogram(rgbImage);

        // Index Red : (7 * 64) + (0 * 8) + 0 = 448
        assertEquals(1.0f, hist[448], 0.001f, "Image must be full red");
    }
}