package pdl.backend;

import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller responsible for managing image comments. All routes are prefixed with /images to
 * follow RESTful sub-resource patterns.
 */
@RestController
@RequestMapping("/images")
public class CommentController {

  @Autowired private CommentService commentService;
  @Autowired private ImageDao imageDao;

  /**
   * Endpoint to store a new comment for a specific image. * @param imageId The unique identifier of
   * the image being commented.
   *
   * @param payload Map containing the "content" of the comment.
   * @param session The current HTTP session used to verify authentication.
   * @return 201 Created on success, 401 if unauthorized, or 400 if validation fails.
   */
  @PostMapping("/{imageId}/comments")
  public ResponseEntity<?> addComment(
      @PathVariable Long imageId, @RequestBody Map<String, String> payload, HttpSession session) {
    if (imageDao.retrieve(imageId).isEmpty()) {
      throw new IllegalArgumentException("Image not found with id: " + imageId);
    }

    // 1. Security check: Retrieve the authenticated user ID from the session.
    // Based on your project structure, the ID is stored as a Long.
    Long currentUserId = (Long) session.getAttribute(SessionService.AUTHENTICATED_USER_ID);

    // If no ID is found in the session, the user is not logged in.
    if (currentUserId == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Authentication required: You must be logged in to post a comment.");
    }

    // 2. Data validation: Extract the "content" field from the JSON request body.
    String content = payload.get("content");
    if (content == null || content.isBlank()) {
      return ResponseEntity.badRequest().body("Validation error: Comment content cannot be empty.");
    }

    try {
      // 3. Business Logic: Save the comment using the service.
      // IDs are passed as Long to ensure consistency with BIGINT database types.
      commentService.saveComment(currentUserId, imageId, content);

      // Return 201 Created status to indicate successful persistence.
      return ResponseEntity.status(HttpStatus.CREATED).build();
    } catch (Exception e) {
      // 4. Error Handling: Catch potential SQL constraints or image existence issues.
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Internal Server Error: Could not store comment. Details: " + e.getMessage());
    }
  }
}
