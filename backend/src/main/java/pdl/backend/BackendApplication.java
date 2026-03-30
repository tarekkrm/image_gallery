package pdl.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Spring Boot backend application.
 *
 * <p>This class only bootstraps the application context and delegates runtime initialization to the
 * configured Spring beans.
 */
@SpringBootApplication
public class BackendApplication {

  /**
   * Starts the Spring Boot backend application.
   *
   * @param args command-line arguments passed at startup
   */
  public static void main(String[] args) {
    SpringApplication.run(BackendApplication.class, args);
  }
}
