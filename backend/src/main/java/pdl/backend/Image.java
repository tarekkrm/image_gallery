package pdl.backend;

public class Image {
  private Long id;
  private String name;
  private final byte[] data;
  private String type;
  private int width ;
  private int height;

 

    public Image( final String name, final byte[] data, int width , int height , String type) {
    this.id = null;
    this.name = name;
    this.data = data;
    this.type = type;
    this.width = width;
    this.height = height ;
    
  }

     public Image( long id ,final String name, final byte[] data) {
    this.id = id;
    this.name = name;
    this.data = data;
    
  }

  public long getId() {
    return id;
  }
  public int getWidth() {
    return this.width;
  }
  public int getHeight() {
    return this.height;
  }
  public String getType(){
    return this.type;
  }
  public void setId(final long id){
    this.id = id;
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
