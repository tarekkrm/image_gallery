package pdl.backend;
import java.util.ArrayList;
import java.util.List;

public class Image {
  private Long id;
  private String name;
  private final byte[] data;
  private List<String> keywords;
  private String type;
  private int width ;
  private int height;
  private final float[] hist1D;
  private final float[] hist2D;
  private final float[] hist3D; 

 
  //TODO manage id 

    public Image( final String name, final byte[] data,float[] hist1D , float[] hist2D, float[] hist3D, int width , int height , String type) {
    this.id = null;
    this.name = name;
    this.data = data;
    this.keywords = new ArrayList<>();
    this.hist1D = hist1D;
    this.hist2D = hist2D;
    this.hist3D = hist3D;
    this.type = type;
    this.width = width;
    this.height = height ;
    
  }

     public Image( long id ,final String name, final byte[] data) {
    this.id = id;
    this.name = name;
    this.data = data;
    this.keywords = new ArrayList<>();
    this.hist1D = null;
    this.hist2D = null;
    this.hist3D = null;
    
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

  public float[] getHist1D() {
    return this.hist1D;
  }

  public float[] getHist2D() {
    return this.hist2D;
  }
  public float[] getHist3D() {
    return this.hist3D;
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
