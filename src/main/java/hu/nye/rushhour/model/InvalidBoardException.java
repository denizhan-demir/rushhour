package hu.nye.rushhour.model;

/**
 * Thrown when a board would violate one of its own invariants, for example
 * because two vehicles overlap or a vehicle hangs over the margin of the grid.
 * <p>
 * It extends {@link IllegalArgumentException} because such a board is always the
 * result of a bad argument, whether it came from a level file or from the board
 * editor. Keeping a dedicated type lets the command line layer report a level
 * file problem differently from an ordinary programming mistake.
 *
 * @author Denizhan
 */
public class InvalidBoardException extends IllegalArgumentException {

    /** Version marker used by Java serialization. */
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message describing the broken invariant.
     *
     * @param message the detail message, meant to be shown to the user
     */
    public InvalidBoardException(final String message) {
        super(message);
    }
}
