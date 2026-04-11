package pdl.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Exposes the REST endpoints used to read, upload, search, and manage stored images.
 *
 * <p>The controller focuses on HTTP concerns and delegates storage, descriptors, and session
 * validation to the dedicated backend services.
 */
@RestController
public class ImageController {

  @Autowired private ObjectMapper mapper;

  private final ImageDao imageDao;

  private final ImageService imageService;
  private final SessionService sessionService;

  /**
   * Creates the controller with its DAO and service dependencies.
   *
   * @param imageDao DAO used to retrieve and mutate stored images
   * @param imageService service responsible for image-related business logic
   * @param sessionService service responsible for resolving the authenticated user
   */
  public ImageController(
      ImageDao imageDao, ImageService imageService, SessionService sessionService) {
    this.imageDao = imageDao;
    this.imageService = imageService;
    this.sessionService = sessionService;
  }

  /**
   * Returns the binary content of an image when the identifier exists.
   *
   * @param id identifier of the requested image
   * @return HTTP response containing the image bytes or a 404 status
   */
  @RequestMapping(
      value = "/images/{id}",
      method = RequestMethod.GET,
      produces = MediaType.IMAGE_JPEG_VALUE)
  public ResponseEntity<?> getImage(@PathVariable long id) {
    return imageDao
        .retrieve(id)
        .map(img -> ResponseEntity.ok(img.getData()))
        .orElse(ResponseEntity.notFound().build()); // If absent, return HTTP 404.
  }

  /**
   * Deletes an image resource and its stored file.
   *
   * @param id identifier of the image to delete
   * @param request current servlet request used to validate the session
   * @return HTTP response indicating whether the deletion succeeded
   */
  @RequestMapping(value = "/images/{id}", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteImage(@PathVariable long id, HttpServletRequest request) {
    ResponseEntity<?> unauthorizedResponse = requireAuthenticatedUser(request);
    if (unauthorizedResponse != null) {
      return unauthorizedResponse;
    }

    Optional<Image> img = imageDao.retrieve(id);
    if (img.isEmpty()) {
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    } else {
      imageDao.delete(img.get());
      return ResponseEntity.noContent().build();
    }
  }

  /**
   * Uploads a JPEG image, computes its descriptors, and stores it.
   *
   * @param file uploaded multipart file
   * @param redirectAttributes unused redirect attributes provided by Spring MVC
   * @param request current servlet request used to validate the session
   * @return HTTP response describing the upload result
   * @throws IOException if Spring cannot read the uploaded file content
   */
  @RequestMapping(value = "/images", method = RequestMethod.POST)
  public ResponseEntity<?> addImage(
      @RequestParam MultipartFile file,
      RedirectAttributes redirectAttributes,
      HttpServletRequest request)
      throws IOException {
    ResponseEntity<?> unauthorizedResponse = requireAuthenticatedUser(request);
    if (unauthorizedResponse != null) {
      return unauthorizedResponse;
    }

    if (file.isEmpty()) {
      return ResponseEntity.badRequest().body("Empty file");
    }
    String contentType = file.getContentType();
    if (MediaType.IMAGE_JPEG_VALUE.equals(contentType)
        || MediaType.IMAGE_PNG_VALUE.equals(contentType)) {
      try {
        imageService.createAndIndex(file.getOriginalFilename(), file.getBytes());
        return ResponseEntity.status(HttpStatus.CREATED).build();

      } catch (Exception e) {
        return ResponseEntity.badRequest().build();
      }

    } else {
      return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
    }
  }

  /**
   * Adds a keyword to an existing image after validating the input tag.
   *
   * @param id identifier of the target image
   * @param tag keyword to add
   * @param request current servlet request used to validate the session
   * @return HTTP response indicating the outcome of the update
   */
  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
  public ResponseEntity<?> addKeyword(
      @PathVariable long id, @RequestParam String tag, HttpServletRequest request) {
    ResponseEntity<?> unauthorizedResponse = requireAuthenticatedUser(request);
    if (unauthorizedResponse != null) {
      return unauthorizedResponse;
    }

    if (imageDao.retrieve(id).isEmpty()) {
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }
    // Reject blank or whitespace-only tags.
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

  /**
   * Removes a keyword from an image if both the image and keyword exist.
   *
   * @param id identifier of the target image
   * @param tag keyword to delete
   * @param request current servlet request used to validate the session
   * @return HTTP response indicating the outcome of the deletion
   */
  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteKeyword(
      @PathVariable long id, @RequestParam String tag, HttpServletRequest request) {
    ResponseEntity<?> unauthorizedResponse = requireAuthenticatedUser(request);
    if (unauthorizedResponse != null) {
      return unauthorizedResponse;
    }

    if (imageDao.retrieve(id).isEmpty()) {
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }
    // Reject blank or whitespace-only tags.
    if (tag == null || tag.trim().isEmpty()) {
      return ResponseEntity.badRequest().body("Keyword cannot be empty");
    }
    try {
      imageDao.deleteKeyword(id, tag.trim());
      return ResponseEntity.noContent().build(); // 204 as required by the needs specification.
    } catch (IllegalArgumentException e) {
      // The keyword is not associated with this image.
      return ResponseEntity.badRequest().body(e.getMessage());
    }
  }

  /**
   * Returns the metadata exposed for a stored image.
   *
   * @param id identifier of the requested image
   * @return HTTP response containing the metadata payload
   */
  @RequestMapping(value = "/images/{id}/metadata", method = RequestMethod.GET)
  public ResponseEntity<?> getMetadata(@PathVariable long id) {
    Image img =
        imageDao
            .retrieve(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Img not found"));

    return ResponseEntity.ok(imageService.getImageMetadata(img));
  }

  /**
   * Lists every distinct keyword currently associated with images.
   *
   * @return HTTP response containing all stored keywords
   */
  @RequestMapping(value = "/images/keywords", method = RequestMethod.GET)
  public ResponseEntity<?> getKeywords() {
    List<String> keywords = imageDao.retrieveAllKeywords();
    return ResponseEntity.ok(keywords);
  }

  /**
   * Searches image identifiers using optional query-string filters.
   *
   * @param name optional image name fragment
   * @param format optional MIME type filter
   * @param width optional exact width filter
   * @param height optional exact height filter
   * @param keywords optional list of required keywords
   * @return HTTP response containing matching image identifiers
   */
  @RequestMapping(
      value = "/images/search",
      method = RequestMethod.GET,
      produces = "application/json; charset=UTF-8")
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

  /**
   * Returns the list of stored images with their identifiers, names, and keywords.
   *
   * @return JSON array describing all images currently known by the backend
   */
  @RequestMapping(
      value = "/images",
      method = RequestMethod.GET,
      produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ArrayNode getImageList() {
    List<Image> listeImg = imageDao.retrieveAll();
    ArrayNode nodes = mapper.createArrayNode(); // JSON array containing image metadata.
    listeImg.forEach(
        img -> {
          ObjectNode element = mapper.createObjectNode();
          element.put("id", img.getId());
          element.put("name", img.getName());

          ArrayNode keywords = mapper.createArrayNode();
          imageDao.getKeywords(img.getId()).forEach(keywords::add);
          element.set("keywords", keywords);
          nodes.add(element);
        });
    return nodes;
  }

  /**
   * Returns the nearest images to a given source image for the selected descriptor.
   *
   * @param id identifier of the reference image
   * @param number maximum number of similar images to return
   * @param descriptor descriptor family to use for comparison
   * @return HTTP response containing the similarity search result
   */
  @GetMapping(value = "/images/{id}/similar", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> getSimilarImages(
      @PathVariable("id") long id,
      @RequestParam(value = "number", defaultValue = "10") int number,
      @RequestParam("descriptor") String descriptor) {

    // 1. Check that the source image exists.
    if (imageDao.retrieve(id).isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    // 2. Check that the descriptor type is supported.
    List<String> validDescriptors = List.of("rgb", "hsv", "gradient", "hog");
    if (!validDescriptors.contains(descriptor.toLowerCase())) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(Map.of("error", "Invalid descriptor. Accepted values: rgb, hsv, gradient, hog."));
    }

    // 3. Retrieve and return the list of similar images.
    List<Map<String, Object>> similar = imageService.searchSimilarImages(id, descriptor, number);
    return ResponseEntity.ok(similar);
  }

  /**
   * JSON payload used by the body-based image search endpoint.
   *
   * @param name optional image name fragment
   * @param format optional MIME type filter
   * @param width optional exact width filter
   * @param height optional exact height filter
   * @param keywords optional list of required keywords
   */
  public record ImageSearchRequest(
      String name, String format, Integer width, Integer height, List<String> keywords) {}

  /**
   * Searches image identifiers using a JSON request body instead of query parameters.
   *
   * @param request request payload containing the search criteria
   * @return HTTP response containing matching image identifiers
   */
  @GetMapping(
      value = "/images/search",
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<?> searchImagesByBody(@RequestBody ImageSearchRequest request) {
    // Record fields are accessed with request.name(), request.format(), and so on.
    List<Long> results =
        imageDao.search(
            request.name(),
            request.format(),
            request.width(),
            request.height(),
            request.keywords());

    if (results.isEmpty()) {
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    ArrayNode nodes = mapper.createArrayNode();
    results.forEach(nodes::add);
    return ResponseEntity.ok(nodes);
  }

  /**
   * Records a like from the authenticated user on the given image.
   *
   * <p>Expected status codes:
   *
   * <ul>
   *   <li>204 No Content — like successfully recorded
   *   <li>401 Unauthorized — user not authenticated
   *   <li>404 Not Found — image does not exist
   *   <li>409 Conflict — the user has already liked this image
   * </ul>
   *
   * @param id identifier of the image to like
   * @param request current servlet request used to resolve the authenticated user
   * @return HTTP response with the appropriate status
   */
  @RequestMapping(value = "/images/{id}/like", method = RequestMethod.POST)
  public ResponseEntity<?> likeImage(@PathVariable long id, HttpServletRequest request) {
    Optional<User> userOpt = sessionService.getAuthenticatedUser(request);
    if (userOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required.");
    }

    if (imageDao.retrieve(id).isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    try {
      imageDao.addLike(userOpt.get().id(), id);
      return ResponseEntity.noContent().build();
    } catch (IllegalStateException e) {
      // The user already liked this image — return 409 Conflict as specified.
      return ResponseEntity.status(HttpStatus.CONFLICT).body("Image already liked.");
    }
  }

  /**
   * Removes the like placed by the authenticated user on the given image.
   *
   * <p>Expected status codes:
   *
   * <ul>
   *   <li>204 No Content — like successfully removed
   *   <li>401 Unauthorized — user not authenticated
   *   <li>404 Not Found — image does not exist or was not liked by this user
   * </ul>
   *
   * @param id identifier of the image to unlike
   * @param request current servlet request used to resolve the authenticated user
   * @return HTTP response with the appropriate status
   */
  @RequestMapping(value = "/images/{id}/like", method = RequestMethod.DELETE)
  public ResponseEntity<?> unlikeImage(@PathVariable long id, HttpServletRequest request) {
    Optional<User> userOpt = sessionService.getAuthenticatedUser(request);
    if (userOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required.");
    }

    if (imageDao.retrieve(id).isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    try {
      imageDao.removeLike(userOpt.get().id(), id);
      return ResponseEntity.noContent().build();
    } catch (IllegalStateException e) {
      // No existing like for this (user, image) pair — return 404 Not Found.
      return ResponseEntity.notFound().build();
    }
  }

  /**
   * Returns the like count for an image and whether the current session user has liked it.
   *
   * <p>The {@code liked} field is always {@code false} for unauthenticated visitors.
   *
   * @param id identifier of the image
   * @param request current servlet request used to resolve the optional authenticated user
   * @return JSON object with {@code count} and {@code liked} fields, or 404 when image is missing
   */
  @GetMapping(value = "/images/{id}/likes", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<?> getLikeStatus(@PathVariable long id, HttpServletRequest request) {
    if (imageDao.retrieve(id).isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    int count = imageDao.getLikeCount(id);
    Optional<User> userOpt = sessionService.getAuthenticatedUser(request);
    boolean liked = userOpt.isPresent() && imageDao.hasLiked(userOpt.get().id(), id);

    ObjectNode node = mapper.createObjectNode();
    node.put("count", count);
    node.put("liked", liked);
    return ResponseEntity.ok(node);
  }

  /**
   * Returns the users who liked an image.
   *
   * @param id identifier of the image
   * @return list of users who liked the image, or 404 when the image is missing
   */
  @GetMapping(value = "/images/{id}/likes/users", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<?> getLikeUsers(@PathVariable long id) {
    if (imageDao.retrieve(id).isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok(imageDao.getLikeUsers(id));
  }

  /**
   * Ensures the current request is associated with an authenticated session.
   *
   * @param request current servlet request used to resolve the authenticated user
   * @return {@code null} when authentication is valid, otherwise the HTTP 401 response to return
   */
  private ResponseEntity<?> requireAuthenticatedUser(HttpServletRequest request) {
    if (sessionService.getAuthenticatedUser(request).isEmpty()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required.");
    }
    return null;
  }
}
