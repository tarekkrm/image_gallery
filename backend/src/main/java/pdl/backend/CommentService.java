package pdl.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Service handling business logic for comments. */
@Service
public class CommentService {

  @Autowired private CommentDao commentDao;

  /**
   * Validates and persists a new comment. * @param userId Author's ID
   *
   * @param imageId Target image ID
   * @param content Comment text
   */
  public void saveComment(Long userId, Long imageId, String content) {
    // Business logic: check length or filter prohibited words
    if (content.length() > 500) {
      throw new IllegalArgumentException("Comment is too long (maximum 500 characters).");
    }

    // Delegate persistence to the DAO
    commentDao.save(userId, imageId, content);
  }
}
