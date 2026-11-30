package hu.nye.rushhour.game;

/**
 * Thrown when a player tries to make a move that the rules do not allow on the
 * current board, for example sliding a vehicle through another one.
 *
 * @author Denizhan
 */
public class IllegalMoveException extends RuntimeException {

    /** Version marker used by Java serialization. */
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message meant to be shown to the player.
     *
     * @param message explanation of why the move is not allowed
     */
    public IllegalMoveException(final String message) {
        super(message);
    }
}
