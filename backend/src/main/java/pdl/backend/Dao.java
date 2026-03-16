package pdl.backend;

import java.util.List;
import java.util.Optional;

public interface Dao<T> {

  long create(
      final T t,
      float[] hist1D,
      float[] hist2D,
      float[]
          hist3D); // create must return the id cause id is manage by the DB and DAO is the only one
                   // service who interact with DB

  Optional<T> retrieve(final long id);

  List<T> retrieveAll();

  void update(final T t, final String[] params);

  void delete(final T t);
}
