package pdl.backend;

/**
 * In-memory representation of an image stored by the application.
 *
 * <p>The object keeps both binary data and the metadata needed by the API and persistence layer.
 */
public class Image {
  private Long id;
  private String name;
  private final byte[] data;
  private String type;
  private int width;
  private int height;

  /**
   * Builds a complete image model with binary content and metadata.
   *
   * @param name original file name of the image
   * @param data raw bytes of the image
   * @param width image width in pixels
   * @param height image height in pixels
   * @param type MIME type associated with the image
   */
  public Image(final String name, final byte[] data, int width, int height, String type) {
    this.id = null;
    this.name = name;
    this.data = data;
    this.type = type;
    this.width = width;
    this.height = height;
  }

  /**
   * Builds an image model from an existing identifier and raw content.
   *
   * @param id existing database identifier
   * @param name original file name of the image
   * @param data raw bytes of the image
   */
  public Image(long id, final String name, final byte[] data) {
    this.id = id;
    this.name = name;
    this.data = data;
  }

  /**
   * Returns the database identifier of the image.
   *
   * @return image identifier
   */
  public long getId() {
    return id;
  }

  /**
   * Returns the image width in pixels.
   *
   * @return width of the image
   */
  public int getWidth() {
    return this.width;
  }

  /**
   * Returns the image height in pixels.
   *
   * @return height of the image
   */
  public int getHeight() {
    return this.height;
  }

  /**
   * Returns the MIME type associated with the image.
   *
   * @return image MIME type
   */
  public String getType() {
    return this.type;
  }

  /**
   * Assigns the database identifier after persistence.
   *
   * @param id generated identifier to store in the model
   */
  public void setId(final long id) {
    this.id = id;
  }

  /**
   * Returns the original file name of the image.
   *
   * @return image file name
   */
  public String getName() {
    return name;
  }

  /**
   * Updates the display name stored for the image.
   *
   * @param name new image name
   */
  public void setName(final String name) {
    this.name = name;
  }

  /**
   * Returns the raw bytes of the image file.
   *
   * @return binary image content
   */
  public byte[] getData() {
    return data;
  }
}
