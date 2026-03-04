package pdl.backend;

import org.springframework.stereotype.Service;

import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayS16;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;


@Service
public class DescriptorService {
    // Normalizes histograms to ensure scale invariance (size-independent).
    // Stores relative proportions instead of absolute pixel counts.
    private static final int BINS = 256;

    public float[] normalize(float[] hist, int width, int height) {
        int totalPixels = width * height;

        for (int i = 0; i < hist.length; i++) {
        
            hist[i] = hist[i] / totalPixels;
    }

        return hist;
    }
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

    public float[] computeGradientHistogram(GrayU8 image) {
        float[] hist = new float[BINS];
        //create 2 matrices to stock derivation 
        GrayS16 derivX = new GrayS16(image.width, image.height);
        GrayS16 derivY = new GrayS16(image.width, image.height);
        //create 2 kernel to compute sobel gradient
        int[][] kernelX = {{-1, 0, 1}, {-2, 0, 2}, {-1, 0, 1}};
        int[][] kernelY = {{-1, -2, -1}, {0, 0, 0}, {1, 2, 1}};

        convolution(image, derivX, kernelX);
        convolution(image, derivY, kernelY);
        
        for (int y = 0; y < image.height; y++) {
            for (int x = 0; x < image.width; x++) {
                int dx = derivX.get(x, y);
                int dy = derivY.get(x, y);
                //compute orientation [-Pi , Pi]
                double angle = Math.atan2(dy, dx);
                //convert angle to an index 
                int bin = (int) (((angle + Math.PI) / (2.0 * Math.PI)) * (BINS - 1));
                hist[bin]++; 
            }
        }

        

        return normalize(hist,image.width,image.height);
    }


    public float[] computeHSVHistogram(Planar<GrayF32> hsvImage ){
        int hBins = 12;
        int sBins = 8;
        float[] hist = new float[hBins * sBins];//We use a 1D array to create easily a vector

        GrayF32 bandH = hsvImage.getBand(0); // [0, 2PI]
        GrayF32 bandS = hsvImage.getBand(1); // [0, 1]

        for (int y = 0; y < hsvImage.height; y++) {
            for (int x = 0; x < hsvImage.width; x++) {
                float h = bandH.get(x, y);
                float s = bandS.get(x, y);

            
                int binH = (int) (h / (2.0f * (float)Math.PI) * hBins);//compute h index 
                int binS = (int) (s * sBins);//compute s index

            // case of cast out of range 
                if (binH >= hBins) binH = hBins - 1;
                if (binS >= sBins) binS = sBins - 1;

                hist[binH * sBins + binS]++;
        }
    }
   
        return normalize(hist, hsvImage.width , hsvImage.height);
}
        
    public float[] computeRGBHistogram(Planar<GrayU8> rgbImage){
        int bins = 8;
        int divisor = 256 / bins;//regroup similar value of rgb  
        // We use a small number of bins (8x8x8) to prevent memory overflow 
        // and ensure the descriptor is compact and robust to slight color variations.
        float[] hist = new float[bins * bins * bins];
        //get 3 differents band which represant red green and blue
        GrayU8 bandR = rgbImage.getBand(0); 
        GrayU8 bandG = rgbImage.getBand(1); 
        GrayU8 bandB = rgbImage.getBand(2);
        for (int y = 0; y < rgbImage.height; y++) {
            for (int x = 0; x < rgbImage.width; x++) {
                //get value of rgb for 1 pixel
                // Mapping pixel intensities (0-255) to bin indices (0-7)
                int binR = bandR.get(x,y) / divisor ;
                int binG = bandG.get(x,y) / divisor ;
                int binB = bandB.get(x,y) / divisor ;
               
                // Flattening 3D coordinates (R, G, B) into a 1D vector index
                int index = (binR *bins * bins) + (binG * bins) +binB;

                hist[index] ++;


            }
        }

        return normalize(hist, rgbImage.width , rgbImage.height);

    }
}