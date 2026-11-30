package hu.nye.rushhour.persistence;

import hu.nye.rushhour.model.Board;

import java.util.List;
import java.util.Optional;

/**
 * Stores boards under a name and gives them back later.
 * <p>
 * This is the <strong>Repository</strong> design pattern (also known as DAO,
 * Data Access Object). The rest of the program talks to this interface only and
 * never sees any SQL, so the storage could be swapped, for example for a file
 * based one in the tests, without touching the callers.
 *
 * @author Denizhan
 */
public interface BoardRepository {

    /**
     * Saves a board, replacing any board already saved under the same name.
     *
     * @param name  the name to save under, must not be blank
     * @param board the board to save
     * @throws PersistenceException if the storage fails
     */
    void save(String name, Board board);

    /**
     * Loads the board saved under the given name.
     *
     * @param name the name the board was saved under
     * @return the board, or an empty optional if there is no board with that name
     * @throws PersistenceException if the storage fails
     */
    Optional<Board> load(String name);

    /**
     * Lists the names of all saved boards in alphabetical order.
     *
     * @return the names, possibly empty
     * @throws PersistenceException if the storage fails
     */
    List<String> listNames();

    /**
     * Deletes the board saved under the given name.
     *
     * @param name the name of the board to delete
     * @return {@code true} if a board was deleted, {@code false} if there was none
     * @throws PersistenceException if the storage fails
     */
    boolean delete(String name);
}
