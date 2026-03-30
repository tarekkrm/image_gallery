package pdl.backend;

import java.util.List;
import java.util.Optional;

/**
 * Generic contract shared by DAO implementations used in the project.
 *
 * @param <T> type of entity handled by the DAO
 */
public interface Dao<T> {

  /**
   * Persists an entity and its descriptors, then returns the generated identifier.
   *
   * @param t entity to persist
   * @param hist1D first descriptor vector associated with the entity
   * @param hist2D second descriptor vector associated with the entity
   * @param hist3D third descriptor vector associated with the entity
   * @return generated database identifier for the stored entity
   */
  long create(final T t, float[] hist1D, float[] hist2D, float[] hist3D);

  /**
   * Returns the entity matching the given identifier when it exists.
   *
   * @param id identifier of the requested entity
   * @return an {@link Optional} containing the entity when found
   */
  Optional<T> retrieve(final long id);

  /**
   * Returns all entities currently managed by the DAO.
   *
   * @return list of all persisted entities visible through this DAO
   */
  List<T> retrieveAll();

  /**
   * Updates the given entity using the provided parameters.
   *
   * @param t entity to update
   * @param params update parameters used by the implementation
   */
  void update(final T t, final String[] params);

  /**
   * Removes the given entity from persistent storage.
   *
   * @param t entity to delete
   */
  void delete(final T t);
}
