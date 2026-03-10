package pdl.backend;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

@RestController
public class ImageController {

  @Autowired
  private ObjectMapper mapper;

  private final ImageDao imageDao;

  private final ImageService imageService;

  public ImageController(ImageDao imageDao , ImageService imageService) {
    this.imageDao = imageDao;
    this.imageService = imageService;
  }

  @RequestMapping(value = "/images/{id}", method = RequestMethod.GET, produces = MediaType.IMAGE_JPEG_VALUE)
  public ResponseEntity<?> getImage(@PathVariable long id) {
    return imageDao.retrieve(id)
            .map(img -> ResponseEntity.ok(img.getData()))
            .orElse(ResponseEntity.notFound().build());
  }

  @RequestMapping(value = "/images/{id}", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteImage(@PathVariable long id) {
    Optional<Image> img = imageDao.retrieve(id);
    if (img.isEmpty()){
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }
    else {
      imageDao.delete(img.get());
      return ResponseEntity.noContent().build();
    }
  }

  @RequestMapping(value = "/images", method = RequestMethod.POST)
  public ResponseEntity<?> addImage(@RequestParam MultipartFile file,
                                    RedirectAttributes redirectAttributes) throws IOException {
    if (file.isEmpty() ){
      
      return ResponseEntity.badRequest().body("Empty file");
    }
    // TODO -> gérer le cas PNG et vérifier le contenu avant déférancement
    
    if (MediaType.IMAGE_JPEG_VALUE.equals(file.getContentType())){

      try {
      imageService.createAndIndex(file.getOriginalFilename(),file.getBytes());
      return ResponseEntity.status(HttpStatus.CREATED).build();

      } catch(Exception e ){
        
        return ResponseEntity.badRequest().build();
      }

    }
    else{
      return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
    }


  }

  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
  public ResponseEntity<?> addKeyword(@PathVariable long id,
                                        @RequestParam String tag) {
      if (imageDao.retrieve(id).isEmpty()) {
          return new ResponseEntity<>(HttpStatus.NOT_FOUND);
      }
      // Reject blank or whitespace-only tags
      if (tag == null || tag.trim().isEmpty()) {
          return ResponseEntity.badRequest().body("Keyword cannot be empty");
      }
      try {
          imageDao.addKeyword(id, tag.trim());
          return ResponseEntity.noContent().build();
      } catch (Exception e) {
          return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
      }
  }
<<<<<<< HEAD
  
=======

  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteKeyword(@PathVariable long id,
                                        @RequestParam String tag) {
      if (imageDao.retrieve(id).isEmpty()) {
          return new ResponseEntity<>(HttpStatus.NOT_FOUND);
      }
      // Reject blank or whitespace-only tags
      if (tag == null || tag.trim().isEmpty()) {
          return ResponseEntity.badRequest().body("Keyword cannot be empty");
      }
      try {
          imageDao.deleteKeyword(id, tag.trim());
          return ResponseEntity.noContent().build(); // 204 as per Besoin 13
      } catch (IllegalArgumentException e) {
          // Keyword does not exist on this image
          return ResponseEntity.badRequest().body(e.getMessage());
      }
  }
>>>>>>> 28e43a4 (add DELETE keyword endpoint)
  @RequestMapping(value = "/images/{id}/metadata", method = RequestMethod.GET)
  public ResponseEntity<?>getMetadata(@PathVariable long id){
    Image img = imageDao.retrieve(id)
    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Img not found"));
     
    return ResponseEntity.ok(imageService.getImageMetadata(img));
  }

  @RequestMapping(value = "/keywords", method = RequestMethod.GET)
  public ResponseEntity<?>getKeywords(){
    List<String> keywords = imageDao.retrieveAllKeywords();
    return ResponseEntity.ok(keywords);
  
  }
  
@RequestMapping(value = "/images/search", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
@ResponseBody
public ResponseEntity<?> searchImages(
    @RequestParam(required = false) String name,
    @RequestParam(required = false) String format,
    @RequestParam(required = false) Integer width,
    @RequestParam(required = false) Integer height,
    @RequestParam(required = false) List<String> keywords) {

    List<Long> results = imageDao.search(name, format, width, height, keywords);
    
    if (results.isEmpty()) {
        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    ArrayNode nodes = mapper.createArrayNode();
    results.forEach(nodes::add);
    return ResponseEntity.ok(nodes);
}

  @RequestMapping(value = "/images", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ArrayNode getImageList() {
    List<Image> Liste_img = imageDao.retrieveAll();
    ArrayNode nodes = mapper.createArrayNode();// le tableau contenant les metadonnées des photos en json
    Liste_img.forEach(img ->{
      ObjectNode element = mapper.createObjectNode();
      element.put("id",img.getId());
      element.put("name",img.getName());

      ArrayNode keywords = mapper.createArrayNode();
      img.getKeywords().forEach(keywords::add);
      element.set("keywords", keywords);
      nodes.add(element);
    });
    return nodes;
  }


  @RequestMapping(value = "/images/{id}/similar", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ResponseEntity<?> getSimilarImages(@PathVariable long id,
                                            @RequestParam(name = "descriptor") String descriptor,
                                            @RequestParam(name = "limit", defaultValue = "10") int limit) {
    try {
      // Fetch similar images from the service
      List<Image> similarImages = imageService.searchSimilarImages(id, descriptor, limit);

      // Convert the list of Image objects into a JSON array
      ArrayNode nodes = mapper.createArrayNode();
      similarImages.forEach(img -> {
        ObjectNode element = mapper.createObjectNode();
        element.put("id", img.getId());
        element.put("name", img.getName());

        ArrayNode keywords = mapper.createArrayNode();
        img.getKeywords().forEach(keywords::add);
        element.set("keywords", keywords);
        
        nodes.add(element);
      });

      return ResponseEntity.ok(nodes);

    } catch (IllegalArgumentException e) {
      // Handle cases where ID doesn't exist or descriptor type is invalid
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

}
