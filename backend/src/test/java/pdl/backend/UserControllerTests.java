package pdl.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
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
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Controller-level tests covering registration, login, and logout session behavior. */
@SpringBootTest(webEnvironment = WebEnvironment.MOCK)
@AutoConfigureMockMvc
@EnableAutoConfiguration(
    exclude = {
      DataSourceAutoConfiguration.class,
      DataSourceTransactionManagerAutoConfiguration.class,
      HibernateJpaAutoConfiguration.class
    })
public class UserControllerTests {

  private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

  @Autowired private MockMvc mockMvc;

  // Mock UserDao so no real DB is needed during tests — same pattern as ImageDao in
  // ImageControllerTests.
  @MockitoBean private ImageDao imageDao;
  @MockitoBean private ImageService imageService;
  @MockitoBean private UserDao userDao;
  @MockitoBean private CommentService commentService;
  @MockitoBean private CommentDao commentDao;

  /** Resets the default mocked DAO behavior before each controller scenario. */
  @BeforeEach
  public void setUp() {
    // Default: no conflict — username and email are both available.
    Mockito.when(userDao.existsByUsernameOrEmail(Mockito.anyString(), Mockito.anyString()))
        .thenReturn(false);

    // Simulate the DB assigning id=1 on every INSERT.
    Mockito.when(userDao.create(Mockito.any(User.class))).thenReturn(1L);
  }

  /**
   * Creates a stored user object whose password matches the supplied raw password.
   *
   * @param rawPassword plaintext password to hash for the test user
   * @return user instance mirroring a persisted database row
   */
  private User storedUser(String rawPassword) {
    return new User(1L, "alice", "alice@example.com", PASSWORD_ENCODER.encode(rawPassword));
  }

  /**
   * Builds a valid JPEG multipart payload accepted by the upload endpoint.
   *
   * @return multipart file representing a tiny JPEG image
   * @throws Exception if the in-memory JPEG cannot be encoded
   */
  private MockMultipartFile validJpegFile() throws Exception {
    BufferedImage tinyImage = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    javax.imageio.ImageIO.write(tinyImage, "jpg", baos);
    return new MockMultipartFile("file", "img.jpg", MediaType.IMAGE_JPEG_VALUE, baos.toByteArray());
  }

  // --- POST /register — valid payload → 201 Created ---

  @Test
  public void registerShouldReturnCreated() throws Exception {
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "email":    "alice@example.com",
                      "password": "SecretMonkey1028@"
                    }
                    """))
        .andExpect(status().isCreated());
  }

  // --- POST /register — missing field → 400 Bad Request ---

  @Test
  public void registerShouldReturnBadRequestWhenUsernameIsMissing() throws Exception {
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email":    "alice@example.com",
                      "password": "SecretMonkey1028@"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void registerShouldReturnBadRequestWhenWeakPassword() throws Exception {
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email":    "alice@example.com",
                      "password": "weakpassword"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void registerShouldReturnBadRequestWhenEmailIsMissing() throws Exception {
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "password": "SecretMonkey1028@"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void registerShouldReturnBadRequestWhenPasswordIsMissing() throws Exception {
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "email":    "alice@example.com"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void registerShouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "email":    "not-an-email",
                      "password": "SecretMonkey1028@"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void registerShouldReturnBadRequestWhenBodyIsEmpty() throws Exception {
    mockMvc
        .perform(post("/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
  }

  // --- POST /register — duplicate username or email → 409 Conflict ---

  @Test
  public void registerShouldReturnConflictWhenUsernameOrEmailAlreadyExists() throws Exception {
    // Override the default mock: this account already exists.
    Mockito.when(userDao.existsByUsernameOrEmail("alice", "alice@example.com")).thenReturn(true);

    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "email":    "alice@example.com",
                      "password": "SecretMonkey1028@"
                    }
                    """))
        .andExpect(status().isConflict());
  }

  @Test
  public void registerShouldReturnConflictOnSecondSubmitWithSameEmail() throws Exception {
    // First registration succeeds (default mock: no conflict).
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "bob",
                      "email":    "shared@example.com",
                      "password": "SecretGorilla9090@"
                    }
                    """))
        .andExpect(status().isCreated());

    // Simulate the DB now returning a conflict for the same email.
    Mockito.when(
            userDao.existsByUsernameOrEmail(Mockito.anyString(), Mockito.eq("shared@example.com")))
        .thenReturn(true);

    // Second registration with the same email must be rejected.
    mockMvc
        .perform(
            post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "charlie",
                      "email":    "shared@example.com",
                      "password": "SuperSecretPSW102@"
                    }
                    """))
        .andExpect(status().isConflict());
  }

  @Test
  public void loginShouldReturnOkWithValidCredentials() throws Exception {
    User user = storedUser("SecretMonkey1028@");
    Mockito.when(userDao.findByUsername("alice")).thenReturn(Optional.of(user));

    mockMvc
        .perform(
            post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "password": "SecretMonkey1028@"
                    }
                    """))
        .andExpect(status().isOk());
  }

  @Test
  public void loginShouldReturnUnauthorizedWhenPasswordIsIncorrect() throws Exception {
    User user = storedUser("SecretMonkey1028@");
    Mockito.when(userDao.findByUsername("alice")).thenReturn(Optional.of(user));

    mockMvc
        .perform(
            post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "alice",
                      "password": "Wrong-password1050"
                    }
                    """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  public void logoutShouldInvalidateSessionAndProtectedRoutesShouldBecomeInaccessible()
      throws Exception {
    User user = storedUser("SecretMonkey1028@");
    Mockito.when(userDao.findByUsername("alice")).thenReturn(Optional.of(user));
    Mockito.when(userDao.findById(1L)).thenReturn(Optional.of(user));

    MvcResult loginResult =
        mockMvc
            .perform(
                post("/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {
                          "username": "alice",
                          "password": "SecretMonkey1028@"
                        }
                        """))
            .andExpect(status().isOk())
            .andReturn();

    MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

    mockMvc
        .perform(multipart("/images").file(validJpegFile()).session(session))
        .andExpect(status().isCreated());

    mockMvc.perform(post("/logout").session(session)).andExpect(status().isOk());

    mockMvc
        .perform(multipart("/images").file(validJpegFile()).session(session))
        .andExpect(status().isUnauthorized());
  }
}
