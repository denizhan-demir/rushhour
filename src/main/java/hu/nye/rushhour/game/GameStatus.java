package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Owner;

import java.util.Optional;

/**
 * The phase a {@link Game} is in.
 *
 * @author Denizhan
 */
public enum GameStatus {

    /** The game is still being played. */
    IN_PROGRESS,

    /** The human player's hero car left the grid, or the machine resigned. */
    HUMAN_WON,

    /** The machine's hero car left the grid, or the human resigned. */
    MACHINE_WON,

    /** The player to move had no legal move at all, so nobody can win. */
    DRAW;

    /**
     * Returns the status that means the given player has won.
     *
     * @param winner the winning player, must be {@link Owner#HUMAN} or {@link Owner#MACHINE}
     * @return {@link #HUMAN_WON} or {@link #MACHINE_WON}
     * @throws IllegalArgumentException if {@code winner} is {@link Owner#NONE}
     */
    public static GameStatus wonBy(final Owner winner) {
        return switch (winner) {
            case HUMAN -> HUMAN_WON;
            case MACHINE -> MACHINE_WON;
            case NONE -> throw new IllegalArgumentException("A neutral obstacle cannot win.");
        };
    }

    /**
     * Tells whether the game has finished.
     *
     * @return {@code true} for every status except {@link #IN_PROGRESS}
     */
    public boolean isOver() {
        return this != IN_PROGRESS;
    }

    /**
     * Returns the winning player, if there is one.
     *
     * @return the winner, or an empty optional while in progress or after a draw
     */
    public Optional<Owner> winner() {
        return switch (this) {
            case HUMAN_WON -> Optional.of(Owner.HUMAN);
            case MACHINE_WON -> Optional.of(Owner.MACHINE);
            default -> Optional.empty();
        };
    }
}
