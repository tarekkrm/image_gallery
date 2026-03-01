package pdl.backend;

import boofcv.struct.image.GrayU8;
import org.springframework.stereotype.Service;

@Service
public class DescriptorService {
    // Normalizes histograms to ensure scale invariance (size-independent).
// Stores relative proportions instead of absolute pixel counts.
    private final int BINS = 256;

    public float[] computeGrayHistogram(GrayU8 image) {
        float[] hist = new float[BINS];
        int totalPixels = image.width * image.height;

        
        for (int y = 0; y < image.height; y++) {
            for (int x = 0; x < image.width; x++) {
                int value = image.get(x, y); 
                hist[value]++; 
            }
        }

        //Normalise hist
        for (int i = 0; i < hist.length; i++) {
            hist[i] /= totalPixels;
        }

        return hist;
    }
}