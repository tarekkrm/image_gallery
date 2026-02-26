package pdl.backend;

public class Image {
  private final Long id;
  private String name;
  private byte[] data;

  public Image(long id, final String name, final byte[] data) {
    this.id = id;
    this.name = name;
    this.data = data;
  }
  //TODO manage id 

    public Image( final String name, final byte[] data) {
    this.id = null;
    this.name = name;
    this.data = data;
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
}
