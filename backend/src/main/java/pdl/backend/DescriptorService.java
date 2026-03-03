package pdl.backend;

import org.springframework.stereotype.Service;

import boofcv.struct.image.GrayF32;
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

    public float[] computeGrayHistogram(GrayU8 image) {
        float[] hist = new float[BINS];
        

        
        for (int y = 0; y < image.height; y++) {
            for (int x = 0; x < image.width; x++) {
                int value = image.get(x, y); 
                hist[value]++; 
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