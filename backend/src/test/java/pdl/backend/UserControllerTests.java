package pdl.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(webEnvironment = WebEnvironment.MOCK)
@AutoConfigureMockMvc
public class UserControllerTests {

  @Autowired private MockMvc mockMvc;

  // Mock UserDao so no real DB is needed during tests — same pattern as ImageDao in
  // ImageControllerTests.
  @MockitoBean private UserDao userDao;

  @BeforeEach
  public void setUp() {
    // Default: no conflict — username and email are both available.
    Mockito.when(userDao.existsByUsernameOrEmail(Mockito.anyString(), Mockito.anyString()))
        .thenReturn(false);

    // Simulate the DB assigning id=1 on every INSERT.
    Mockito.when(userDao.create(Mockito.any(User.class))).thenReturn(1L);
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
                      "password": "secret123"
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
                      "password": "secret123"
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
                      "password": "secret123"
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
                      "password": "secret123"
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
                      "password": "secret123"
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
                      "password": "pass1"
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
                      "password": "pass2"
                    }
                    """))
        .andExpect(status().isConflict());
  }
}
