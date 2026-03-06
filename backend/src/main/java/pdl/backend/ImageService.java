package pdl.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.io.ByteArrayInputStream; 
import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.Planar;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import java.util.Map;
import java.util.HashMap;


@Service
public class ImageService{
    
    private final ImageDao imageDao;
    
    private final DescriptorService descriptorService;
    
    @Value("${images.directory:../images}")
    private String imagesDirPath;

    public ImageService (ImageDao imageDao, DescriptorService descriptorService){
        this.imageDao = imageDao;
        this.descriptorService = descriptorService;
    }

    public void createAndIndex(String name, byte[] data ){
        //Convert data to GrayU8 and Planar
        try{
        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(data)); //BoofCV method do not take a byte array
        if (buffered == null) {
            throw new IOException("corrupt file");
        } 
        int width = buffered.getWidth();
        int height = buffered.getHeight();

        String type = MediaTypeFactory.getMediaType(name)
                 .orElse(MediaType.APPLICATION_OCTET_STREAM)
                 .toString();
        GrayU8 gray = new GrayU8(width ,height);//gray matrice
        ConvertBufferedImage.convertFrom(buffered, gray, true);//convert data to gray matrice
        
        Planar<GrayU8> planarRgb = new Planar<>(GrayU8.class, width ,height, 3);
        ConvertBufferedImage.convertFrom(buffered, planarRgb, true);
        
        Planar<GrayF32> planarHsv = new Planar<>(GrayF32.class, width ,height, 3);
        ConvertBufferedImage.convertFrom(buffered, planarHsv, true);
        

        //Compute hist 

        float[] hist1D = descriptorService.computeGradientHistogram(gray);
        float[] hist2D = descriptorService.computeHSVHistogram(planarHsv);
        float[] hist3D = descriptorService.computeRGBHistogram(planarRgb);

        //create img and set the same id than DB
        Image img = new Image(name,data,hist1D,hist2D,hist3D,width,height,type);
        
        long id = imageDao.create(img);
        img.setId(id);

        //Create serial path base to id and store img on this file
        String filename = id + ".jpg";
        String outPath = imagesDirPath + "/" + filename;
        
        try (FileOutputStream fos = new FileOutputStream(outPath)) {
            fos.write(img.getData());
        } catch (IOException e) {
            throw new RuntimeException(e);
      //TODO specify exception
    }
    } catch(IOException e){
            throw new RuntimeException(e);
        }

        

   

    }
    public Map<String, Object> getImageMetadata(Image img){
        Map<String, Object> response = new HashMap<>();
        response.put("name", img.getName());
        response.put("type",img.getType());
        response.put("keywords" , img.getKeywords());
        response.put("size", img.getWidth() + "x" + img.getHeight());
        return response;
    }

    public List<Image> searchSimilarImages(long imageId, String descriptorType, int limit) {
        // Verify that the source image exists
        if (imageDao.retrieve(imageId).isEmpty()) {
            throw new IllegalArgumentException("L'image source avec l'ID " + imageId + " est introuvable.");
        }
        
        return imageDao.findSimilarImages(imageId, descriptorType, limit);
    }

}