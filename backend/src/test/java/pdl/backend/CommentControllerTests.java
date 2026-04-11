package pdl.backend;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests for the CommentController. We exclude database auto-configuration to prevent connection
 * errors during tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnableAutoConfiguration(
    exclude = {
      DataSourceAutoConfiguration.class,
      DataSourceTransactionManagerAutoConfiguration.class,
      HibernateJpaAutoConfiguration.class
    })
public class CommentControllerTests {

  @Autowired private MockMvc mockMvc;

  // Mocking all dependencies to isolate the controller logic
  @MockitoBean private CommentService commentService;
  @MockitoBean private CommentDao commentDao;
  @MockitoBean private UserDao userDao;
  @MockitoBean private ImageDao imageDao;

  /**
   * Sets up the test environment before each execution. Stubs the ImageDao to simulate that Image
   * #1 exists.
   */
  @BeforeEach
  public void setUp() {
    Image mockImage = new Image(1L, "test.jpg", new byte[0]);
    // Stubbing: Return the mock image whenever the controller asks for ID 1
    Mockito.when(imageDao.retrieve(1L)).thenReturn(Optional.of(mockImage));
  }

  /** Helper to create a session for an authenticated user. */
  private MockHttpSession authenticatedSession(Long userId) {
    MockHttpSession session = new MockHttpSession();
    session.setAttribute(SessionService.AUTHENTICATED_USER_ID, userId);
    return session;
  }

  @Test
  public void addCommentShouldReturnCreated() throws Exception {
    mockMvc
        .perform(
            post("/images/1/comments")
                .session(authenticatedSession(1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\": \"This is a valid test comment\"}"))
        .andExpect(status().isCreated());
  }

  @Test
  public void getCommentsShouldReturnOrderedCommentsWithAuthors() throws Exception {
    Mockito.when(commentDao.findDetailedByImageId(1L))
        .thenReturn(
            List.of(
                new ImageCommentView(
                    2L, 2L, 1L, "bob", "Newest", LocalDateTime.of(2026, 4, 10, 10, 45)),
                new ImageCommentView(
                    1L, 1L, 1L, "alice", "Older", LocalDateTime.of(2026, 4, 9, 9, 15))));

    mockMvc
        .perform(get("/images/1/comments"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].authorName").value("bob"))
        .andExpect(jsonPath("$[0].content").value("Newest"))
        .andExpect(jsonPath("$[1].authorName").value("alice"));
  }

  @Test
  public void getCommentsShouldReturnNotFoundWhenImageDoesNotExist() throws Exception {
    Mockito.when(imageDao.retrieve(999L)).thenReturn(Optional.empty());

    mockMvc.perform(get("/images/999/comments")).andExpect(status().isNotFound());
    Mockito.verify(commentDao, Mockito.never()).findDetailedByImageId(999L);
  }

  @Test
  public void addCommentShouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
    mockMvc
        .perform(
            post("/images/1/comments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\": \"Testing unauthorized access\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  public void addCommentShouldReturnBadRequestWhenContentIsEmpty() throws Exception {
    mockMvc
        .perform(
            post("/images/1/comments")
                .session(authenticatedSession(1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\": \"   \"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void addCommentShouldReturnNotFoundWhenImageDoesNotExist() throws Exception {
    Mockito.when(imageDao.retrieve(404L)).thenReturn(Optional.empty());

    mockMvc
        .perform(
            post("/images/404/comments")
                .session(authenticatedSession(1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\": \"Missing image\"}"))
        .andExpect(status().isNotFound());
  }
}
