package pdl.backend;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Controller-level tests covering the HTTP contract exposed by {@link ImageController}. */
@SpringBootTest
@AutoConfigureMockMvc
@EnableAutoConfiguration(
    exclude = {
      DataSourceAutoConfiguration.class,
      DataSourceTransactionManagerAutoConfiguration.class,
      HibernateJpaAutoConfiguration.class
    })
public class ImageControllerTests {

  @MockitoBean private ImageDao imageDAO;
  @MockitoBean private Image image;
  @MockitoBean private ImageService imageService;
  @MockitoBean private UserDao userDao;
  @MockitoBean private CommentService commentService;
  @MockitoBean private CommentDao commentDao;
  @Autowired private ObjectMapper objectMapper;

  @Autowired private MockMvc mockMvc;

  /** Configures the default authenticated user returned by the mocked {@link UserDao}. */
  @BeforeEach
  public void setUp() {
    when(userDao.findById(1L))
        .thenReturn(Optional.of(new User(1L, "alice", "alice@example.com", "hash")));
  }

  /**
   * Creates a mock session containing the authenticated user identifier expected by the backend.
   *
   * @return mock HTTP session representing an authenticated user
   */
  private MockHttpSession authenticatedSession() {
    MockHttpSession session = new MockHttpSession();
    session.setAttribute(SessionService.AUTHENTICATED_USER_ID, 1L);
    return session;
  }

  @Test
  public void getImageShouldReturnSuccess() throws Exception {
    when(imageDAO.retrieve(0)).thenReturn(Optional.ofNullable(image));
    this.mockMvc.perform(get("/images/0")).andExpect(status().isOk());
    verify(imageDAO).retrieve(0);
  }

  @Test
  public void getImageShouldReturnNotFound() throws Exception {
    this.mockMvc.perform(get("/images/0")).andExpect((status().isNotFound()));
  }

  @Test
  public void addImageShouldReturnSuccess() throws Exception {
    // Create a small valid JPEG payload so the controller accepts the upload.
    BufferedImage tinyImage = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    javax.imageio.ImageIO.write(tinyImage, "jpg", baos);
    byte[] validJpegBytes = baos.toByteArray();

    MockMultipartFile file =
        new MockMultipartFile("file", "img.jpg", MediaType.IMAGE_JPEG_VALUE, validJpegBytes);

    this.mockMvc
        .perform(multipart("/images").file(file).session(authenticatedSession()))
        .andExpect(status().isCreated());
  }

  @Test
  public void addImageShouldReturnUnsupportedMediaType() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "file.pdf", "application/pdf", "image content".getBytes());

    this.mockMvc
        .perform(multipart("/images").file(file).session(authenticatedSession()))
        .andExpect(status().isUnsupportedMediaType());
  }

  @Test
  public void deleteImagesShouldReturnMethodNotAllowed() throws Exception {
    this.mockMvc.perform(delete("/images")).andExpect(status().isMethodNotAllowed());
  }

  @Test
  public void deleteImageShouldReturnNotFound() throws Exception {
    when(imageDAO.retrieve(0L)).thenReturn(Optional.empty());
    this.mockMvc
        .perform(delete("/images/0").session(authenticatedSession()))
        .andExpect(status().isNotFound());
    verify(imageDAO, never()).delete(any(Image.class));
  }

  @Test
  public void deleteImageShouldReturnSuccess() throws Exception {
    when(imageDAO.retrieve(1)).thenReturn(Optional.of(image));
    this.mockMvc
        .perform(delete("/images/1").session(authenticatedSession()))
        .andExpect(status().isNoContent());
    verify(imageDAO).retrieve(1);
    verify(imageDAO).delete(image);
  }

  @Test
  public void getImageListShouldReturnSuccess() throws Exception {
    when(imageDAO.retrieveAll()).thenReturn(new ArrayList<Image>());
    this.mockMvc.perform(get("/images")).andExpect(status().isOk());
    verify(imageDAO).retrieveAll();
  }

  @Test
  public void addKeywordShouldReturnSuccess() throws Exception {
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));
    this.mockMvc
        .perform(put("/images/1/keywords").param("tag", "mer").session(authenticatedSession()))
        .andExpect(status().isNoContent());
    verify(imageDAO).addKeyword(1L, "mer");
  }

  @Test
  public void addKeywordShouldReturnNotFound() throws Exception {
    when(imageDAO.retrieve(0L)).thenReturn(Optional.empty());
    this.mockMvc
        .perform(put("/images/0/keywords").param("tag", "mer").session(authenticatedSession()))
        .andExpect(status().isNotFound());
    verify(imageDAO, never()).addKeyword(anyLong(), anyString());
  }

  @Test
  public void addKeywordShouldReturnBadRequest() throws Exception {
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));
    this.mockMvc
        .perform(put("/images/1/keywords").param("tag", "").session(authenticatedSession()))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void deleteKeywordShouldReturnSuccess() throws Exception {
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));
    this.mockMvc
        .perform(delete("/images/1/keywords").param("tag", "mer").session(authenticatedSession()))
        .andExpect(status().isNoContent());
    verify(imageDAO).deleteKeyword(1L, "mer");
  }

  @Test
  public void deleteKeywordShouldReturnNotFound() throws Exception {
    when(imageDAO.retrieve(0L)).thenReturn(Optional.empty());
    this.mockMvc
        .perform(delete("/images/0/keywords").param("tag", "mer").session(authenticatedSession()))
        .andExpect(status().isNotFound());
    verify(imageDAO, never()).deleteKeyword(anyLong(), anyString());
  }

  @Test
  public void deleteKeywordShouldReturnBadRequest() throws Exception {
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));
    doThrow(new IllegalArgumentException("Keyword not found"))
        .when(imageDAO)
        .deleteKeyword(1L, "inexistant");
    this.mockMvc
        .perform(
            delete("/images/1/keywords").param("tag", "inexistant").session(authenticatedSession()))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void addImageShouldReturnUnauthorizedWhenNotAuthenticated() throws Exception {
    BufferedImage tinyImage = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    javax.imageio.ImageIO.write(tinyImage, "jpg", baos);

    MockMultipartFile file =
        new MockMultipartFile("file", "img.jpg", MediaType.IMAGE_JPEG_VALUE, baos.toByteArray());

    this.mockMvc.perform(multipart("/images").file(file)).andExpect(status().isUnauthorized());
  }

  @Test
  public void getImageListShouldReturnKeywords() throws Exception {
    when(imageDAO.retrieveAll()).thenReturn(new ArrayList<Image>());
    this.mockMvc.perform(get("/images")).andExpect(status().isOk());
    verify(imageDAO).retrieveAll();
  }

  @Test
  public void getMetaDataShouldReturnMetaData() throws Exception {
    when(imageDAO.retrieve(0)).thenReturn(Optional.of(image));
    this.mockMvc.perform(get("/images/0/metadata")).andExpect(status().isOk());
    verify(imageService).getImageMetadata(image);
  }

  @Test
  public void getMetaDataShouldReturnNotFound() throws Exception {
    when(imageDAO.retrieve(0)).thenReturn(Optional.empty());
    this.mockMvc.perform(get("/images/0/metadata")).andExpect(status().isNotFound());
    verify(imageService, never()).getImageMetadata(any());
  }

  @Test
  public void getKeywordsShouldReturnKeywords() throws Exception {
    when(imageDAO.retrieveAllKeywords()).thenReturn(new ArrayList<>());
    this.mockMvc.perform(get("/images/keywords")).andExpect(status().isOk());
    verify(imageDAO).retrieveAllKeywords();
  }

  // One positive and one negative case per search mode is enough here because the
  // controller always returns a plain list of identifiers when the DAO finds matches.

  @Test
  public void searchImagesShouldReturnSuccess() throws Exception {
    List<Long> results = new ArrayList<>();
    results.add(1L);
    results.add(2L);
    when(imageDAO.search(null, "image/jpeg", null, null, null)).thenReturn(results);
    this.mockMvc
        .perform(get("/images/search").param("format", "image/jpeg"))
        .andExpect(status().isOk());
    verify(imageDAO).search(null, "image/jpeg", null, null, null);
  }

  @Test
  public void searchImagesShouldReturnNotFound() throws Exception {
    when(imageDAO.search(null, "image/jpeg", null, null, null)).thenReturn(new ArrayList<>());
    this.mockMvc
        .perform(get("/images/search").param("format", "image/jpeg"))
        .andExpect(status().isNotFound());
  }

  @Test
  public void searchImagesByKeywordShouldReturnSuccess() throws Exception {
    List<Long> results = new ArrayList<>();
    results.add(1L);
    when(imageDAO.search(any(), any(), any(), any(), any())).thenReturn(results);
    this.mockMvc.perform(get("/images/search").param("keyword", "mer")).andExpect(status().isOk());
  }

  @Test
  public void searchImagesByNameShouldReturnSuccess() throws Exception {
    List<Long> results = new ArrayList<>();
    results.add(1L);
    when(imageDAO.search("photo", null, null, null, null)).thenReturn(results);
    this.mockMvc.perform(get("/images/search").param("name", "photo")).andExpect(status().isOk());
    verify(imageDAO).search("photo", null, null, null, null);
  }

  @Test
  public void searchImagesByMultipleParamsShouldReturnSuccess() throws Exception {
    List<Long> results = new ArrayList<>();
    results.add(1L);
    when(imageDAO.search(any(), any(), any(), any(), any())).thenReturn(results);
    this.mockMvc
        .perform(get("/images/search").param("name", "photo").param("format", "image/jpeg"))
        .andExpect(status().isOk());
    verify(imageDAO).search("photo", "image/jpeg", null, null, null);
  }

  @Test
  public void searchImagesByMultipleKeywordsShouldReturnSuccess() throws Exception {
    List<Long> results = new ArrayList<>();
    results.add(1L);
    when(imageDAO.search(any(), any(), any(), any(), any())).thenReturn(results);
    this.mockMvc
        .perform(get("/images/search").param("keyword", "mer").param("keyword", "vacances"))
        .andExpect(status().isOk());
  }

  @Test
  public void searchImagesByMultipleKeywordsShouldReturnNotFound() throws Exception {
    when(imageDAO.search(any(), any(), any(), any(), any())).thenReturn(new ArrayList<>());
    this.mockMvc
        .perform(get("/images/search").param("keyword", "mer").param("keyword", "vacances"))
        .andExpect(status().isNotFound());
  }

  @Test
  public void getSimilarImagesShouldReturnSuccess() throws Exception {
    // Mock the presence of the source image and a similarity result list.
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));

    List<Map<String, Object>> mockResults = new ArrayList<>();
    mockResults.add(Map.of("id", 2L, "score", 0.15));
    mockResults.add(Map.of("id", 3L, "score", 0.42));

    when(imageService.searchSimilarImages(1L, "rgb", 2)).thenReturn(mockResults);

    this.mockMvc
        .perform(get("/images/1/similar").param("descriptor", "rgb").param("number", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(2))
        .andExpect(jsonPath("$[0].score").value(0.15))
        .andExpect(jsonPath("$[1].id").value(3))
        .andExpect(jsonPath("$.length()").value(2));

    verify(imageService).searchSimilarImages(1L, "rgb", 2);
  }

  @Test
  public void getSimilarImagesShouldReturnNotFound() throws Exception {
    // Source image is missing, so the controller should stop before calling the service.
    when(imageDAO.retrieve(99L)).thenReturn(Optional.empty());

    this.mockMvc
        .perform(get("/images/99/similar").param("descriptor", "rgb"))
        .andExpect(status().isNotFound());

    verify(imageService, never()).searchSimilarImages(anyLong(), anyString(), anyInt());
  }

  @Test
  public void getSimilarImagesShouldReturnBadRequest() throws Exception {
    // Source image exists but the descriptor type is invalid.
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));

    this.mockMvc
        .perform(get("/images/1/similar").param("descriptor", "invalid_type"))
        .andExpect(status().isBadRequest());

    verify(imageService, never()).searchSimilarImages(anyLong(), anyString(), anyInt());
  }

  @Test
  public void getSimilarImagesShouldWorkWithDefaultLimit() throws Exception {
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));
    when(imageService.searchSimilarImages(1L, "hsv", 10)).thenReturn(new ArrayList<>());

    // Omit the number parameter to ensure the controller default value is used.
    this.mockMvc
        .perform(get("/images/1/similar").param("descriptor", "hsv"))
        .andExpect(status().isOk());

    verify(imageService).searchSimilarImages(1L, "hsv", 10);
  }

  @Test
  public void searchImagesByBodyShouldReturnSuccess() throws Exception {
    List<Long> results = List.of(10L, 20L);
    ImageController.ImageSearchRequest searchRequest =
        new ImageController.ImageSearchRequest("vacances", "image/jpeg", null, null, null);

    when(imageDAO.search("vacances", "image/jpeg", null, null, null)).thenReturn(results);

    this.mockMvc
        .perform(
            get("/images/search")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(searchRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0]").value(10))
        .andExpect(jsonPath("$[1]").value(20));

    verify(imageDAO).search("vacances", "image/jpeg", null, null, null);
  }

  @Test
  public void searchImagesByBodyShouldReturnNotFound() throws Exception {
    ImageController.ImageSearchRequest searchRequest =
        new ImageController.ImageSearchRequest("introuvable", null, null, null, null);

    when(imageDAO.search("introuvable", null, null, null, null)).thenReturn(new ArrayList<>());

    this.mockMvc
        .perform(
            get("/images/search")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(searchRequest)))
        .andExpect(status().isNotFound());
  }

  @Test
  public void searchImagesByBodyWithKeywordsShouldReturnSuccess() throws Exception {
    List<String> tags = List.of("mer", "soleil");
    ImageController.ImageSearchRequest searchRequest =
        new ImageController.ImageSearchRequest(null, null, null, null, tags);

    when(imageDAO.search(null, null, null, null, tags)).thenReturn(List.of(1L));

    this.mockMvc
        .perform(
            get("/images/search")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(searchRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0]").value(1));
  }

  @Test
  public void getLikeUsersShouldReturnSuccess() throws Exception {
    when(imageDAO.retrieve(1L)).thenReturn(Optional.of(image));
    when(imageDAO.getLikeUsers(1L))
        .thenReturn(List.of(new ImageLikeUserView(1L, "alice"), new ImageLikeUserView(2L, "bob")));

    this.mockMvc
        .perform(get("/images/1/likes/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].username").value("alice"))
        .andExpect(jsonPath("$[1].username").value("bob"));
  }

  @Test
  public void getLikeUsersShouldReturnNotFound() throws Exception {
    when(imageDAO.retrieve(404L)).thenReturn(Optional.empty());

    this.mockMvc.perform(get("/images/404/likes/users")).andExpect(status().isNotFound());
    verify(imageDAO, never()).getLikeUsers(anyLong());
  }
}
