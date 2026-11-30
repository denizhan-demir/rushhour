package hu.nye.rushhour.persistence;

/**
 * Thrown when saving or loading a board fails because of the storage itself,
 * for example a database error.
 * <p>
 * It is unchecked, so the callers of {@link BoardRepository} do not have to know
 * about {@link java.sql.SQLException}, which would leak the JDBC implementation
 * into the rest of the program.
 *
 * @author Denizhan
 */
public class PersistenceException extends RuntimeException {

    /** Version marker used by Java serialization. */
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception, keeping the original cause.
     *
     * @param message what was being attempted
     * @param cause   the underlying error
     */
    public PersistenceException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
