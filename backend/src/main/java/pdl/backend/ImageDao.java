package pdl.backend;

import java.io.IOException;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.core.RowMapper;

import java.sql.PreparedStatement;
import java.sql.Statement;

@Repository
public class ImageDao implements Dao<Image>, InitializingBean {

  private final Map<Long, Image> images = new HashMap<>();

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Override
  public Optional<Image> retrieve(final long id) {
    Image m = images.get(id);
    return Optional.ofNullable(m);
  }

  @Override
  public List<Image> retrieveAll() {
    return new ArrayList<Image>(images.values());
  }

  @Override
  public void create(final Image img) {
    // 1) INSERT sans id (PostgreSQL le génère)
    KeyHolder keyHolder = new GeneratedKeyHolder();
    //TODO request on try block 
    jdbcTemplate.update(connection -> {
      PreparedStatement ps = connection.prepareStatement(
              "INSERT INTO images (name, type) VALUES (?, ?)",
              Statement.RETURN_GENERATED_KEYS
      );
      ps.setString(1, img.getName());
      ps.setString(2, MediaType.IMAGE_JPEG_VALUE);
      return ps;
    }, keyHolder);

    // 2) récupérer l'id généré (extraire spécifiquement la clé "id")
    Long id = ((Number) keyHolder.getKeys().get("id")).longValue();

    // 3) écrire le fichier image avec cet id
    String filename = id + ".jpg";
    String outPath = "../images/" + filename;
    //TODO define constant for path for reuse

    try (FileOutputStream fos = new FileOutputStream(outPath)) {
      fos.write(img.getData());
    } catch (IOException e) {
      throw new RuntimeException(e);
      //TODO specify exception
    }

    // 4) stocker en mémoire avec le BON id
    Image stored = new Image(id, img.getName(), img.getData());
    images.put(id, stored);
    }

  @Override
  public void update(final Image img, final String[] params) {
    // Not used
  }

  @Override
  public void delete(final Image img) {

    Long id = img.getId();
    // 1) Supprimer de la base de données
    this.jdbcTemplate.update("DELETE FROM images WHERE id = ?", id);

    // 2) Supprimer le fichier du disque
    String filepath = "../images/" + id + ".jpg";
    try {
      Files.deleteIfExists(Paths.get(filepath));
    } catch (IOException e) {
      throw new RuntimeException("Impossible de supprimer le fichier " + id + ".jpg", e);
    }

    // 3) Supprimer de la HashMap
    images.remove(id);
  }

  public List<String> getKeywords(final long id) {
      Image img = images.get(id);
      if (img == null) return new ArrayList<>();
      return img.getKeywords();
  }

  public void addKeyword(final long id, final String keyword) {
    // Verify that image exists
    Image img = images.get(id);
    if (img == null) {
      throw new RuntimeException("Image introuvable : " + id);
    }

    // Insert into DB (ignore if the keyword already exists)
    jdbcTemplate.update(
      "INSERT INTO image_keywords (image_id, keyword) VALUES (?, ?) ON CONFLICT DO NOTHING",
      id, keyword
    );

    // Hashtable Update
    img.addKeyword(keyword);
  }

  @Override
  public void afterPropertiesSet() throws Exception {
    
    // Create images table
    this.jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS images (id bigserial PRIMARY KEY, name character varying(255), type varchar(255))");

    // Create keywords table
    jdbcTemplate.execute( "CREATE TABLE IF NOT EXISTS image_keywords ( image_id bigint REFERENCES images(id), keyword varchar(255), PRIMARY KEY (image_id, keyword))");

    images.clear();

    // RowMapper simple : transformer chaque ligne SQL en une entrée Map
      jdbcTemplate.query("SELECT id, name, type FROM images", (rs) -> {
      Long id = rs.getLong("id");
      String name = rs.getString("name");

      // Lire le fichier image depuis le disque
      String filepath = "../images/" + id + ".jpg";
      byte[] data;
      try {
        data = Files.readAllBytes(Paths.get(filepath));
      } catch (IOException e) {
        throw new RuntimeException("Impossible de lire l'image " + id + ".jpg", e);
      }

      // Créer l'image et la stocker dans la HashMap
      Image img = new Image(id, name, data);
      images.put(id, img);
    });

      // Charger les mots-clés depuis la BDD
      jdbcTemplate.query("SELECT image_id, keyword FROM image_keywords", (rs) -> {
        Long imageId = rs.getLong("image_id");
        String keyword = rs.getString("keyword");
        Image img = images.get(imageId);
        if (img != null) {
          img.addKeyword(keyword);
        }
      });
  }
}