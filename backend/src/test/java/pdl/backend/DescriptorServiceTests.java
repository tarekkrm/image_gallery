package pdl.backend;

import boofcv.struct.image.GrayU8;
import boofcv.alg.misc.ImageMiscOps;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DescriptorServiceTests {

    private DescriptorService service;
    private final int BINS = 256; // classic hist 0-255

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
}