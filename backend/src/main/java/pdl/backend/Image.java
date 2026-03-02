package pdl.backend;
import java.util.ArrayList;
import java.util.List;

public class Image {
  private final Long id;
  private String name;
  private byte[] data;
  private List<String> keywords;

  public Image(long id, final String name, final byte[] data) {
    this.id = id;
    this.name = name;
    this.data = data;
    this.keywords = new ArrayList<>();
  }
  //TODO manage id 

    public Image( final String name, final byte[] data) {
    this.id = null;
    this.name = name;
    this.data = data;
    this.keywords = new ArrayList<>();
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(final String name) {
    this.name = name;
  }

  public byte[] getData() {
    return data;
  }

  public List<String> getKeywords() {
    return keywords;
  }

  public void addKeyword(final String keyword) {
      if (!keywords.contains(keyword)) {
        keywords.add(keyword);
      }
    }
}
