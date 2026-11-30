package hu.nye.rushhour.game;

import java.util.Objects;

/**
 * One turn of the game: slide a single vehicle along its own axis.
 * <p>
 * A positive {@code distance} slides right (horizontal vehicle) or down
 * (vertical vehicle), a negative one slides left or up. An <em>exit move</em>
 * slides a hero car completely out of the grid through its gate; the distance of
 * such a move is the number of cells needed to leave the grid entirely.
 * <p>
 * A move is only a request. Whether it is legal on a given board is decided by
 * {@link Rules}.
 *
 * @param vehicleId identifier of the vehicle to slide
 * @param distance  signed number of cells to slide, never zero
 * @param exit      {@code true} if the vehicle leaves the grid with this move
 * @author Denizhan
 */
public record Move(String vehicleId, int distance, boolean exit) {

    /**
     * Validates the components of the move.
     *
     * @throws NullPointerException     if {@code vehicleId} is {@code null}
     * @throws IllegalArgumentException if {@code distance} is zero
     */
    public Move {
        Objects.requireNonNull(vehicleId, "vehicleId must not be null");
        if (distance == 0) {
            throw new IllegalArgumentException("A move must slide at least one cell.");
        }
    }

    /**
     * Creates an ordinary slide that keeps the vehicle on the board.
     *
     * @param vehicleId identifier of the vehicle to slide
     * @param distance  signed number of cells, never zero
     * @return the new move
     */
    public static Move slide(final String vehicleId, final int distance) {
        return new Move(vehicleId, distance, false);
    }

    /**
     * Returns the move in the notation the player types on the command line,
     * for example {@code F -2} or {@code A out}.
     *
     * @return the human readable notation of this move
     */
    public String notation() {
        if (exit) {
            return vehicleId + " out";
        }
        return vehicleId + " " + (distance > 0 ? "+" : "") + distance;
    }
}
