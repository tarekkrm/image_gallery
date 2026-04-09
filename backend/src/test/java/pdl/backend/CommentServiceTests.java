package pdl.backend;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class CommentServiceTests {

  @Mock private CommentDao commentDao;

  @InjectMocks private CommentService commentService;

  @Test
  public void saveCommentShouldCallDaoWhenValid() {
    Long userId = 1L;
    Long imageId = 1L;
    String content = "Valid comment";

    commentService.saveComment(userId, imageId, content);

    verify(commentDao).save(userId, imageId, content);
  }
}
