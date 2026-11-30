package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Exit;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.model.Vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The movement rules of two-player Rush Hour.
 * <p>
 * The whole game is defined by two questions, and this class answers both:
 * <ul>
 *     <li>which moves are legal on a board ({@link #legalMoves(Board)}), and</li>
 *     <li>what the board looks like after a legal move ({@link #apply(Board, Move)}).</li>
 * </ul>
 * Legality is defined in one single place, the move generator. {@link #isLegal}
 * simply asks whether a move is among the generated ones, so the human player,
 * the machine opponent and the tests can never disagree about what is allowed.
 * <p>
 * Rule interpretation: either player may slide any vehicle, including the
 * opponent's hero car. A hero car may only leave the grid through the gate of its
 * own owner, and when it leaves, its owner wins, no matter who pushed it out.
 * No other vehicle can ever leave the grid.
 * <p>
 * The class has no state, so all methods are static.
 *
 * @author Denizhan
 */
public final class Rules {

    /** Utility class, not meant to be instantiated. */
    private Rules() {
    }

    /**
     * Generates every legal move on the given board.
     * <p>
     * For each vehicle the generator walks both ways along its axis, one cell at
     * a time, and records a move for every free cell it reaches. It stops at the
     * first occupied cell, which is what forbids jumping over another vehicle.
     * When the walk reaches the margin of the grid and the vehicle is a hero car
     * lined up with its own gate on that side, one extra exit move is recorded.
     * <p>
     * Every move leads to a different board, so this list is also the list of all
     * board states reachable in one turn.
     *
     * @param board the board to move on, must not be {@code null}
     * @return all legal moves, possibly empty, never {@code null}
     * @throws NullPointerException if {@code board} is {@code null}
     */
    public static List<Move> legalMoves(final Board board) {
        Objects.requireNonNull(board, "board must not be null");
        final List<Move> moves = new ArrayList<>();
        for (final Vehicle vehicle : board.vehicles()) {
            addMovesInDirection(board, vehicle, -1, moves);
            addMovesInDirection(board, vehicle, +1, moves);
        }
        return moves;
    }

    /**
     * Collects the legal moves of one vehicle in one direction.
     *
     * @param board     the board to move on
     * @param vehicle   the vehicle to slide
     * @param direction {@code -1} for left or up, {@code +1} for right or down
     * @param moves     the list the found moves are appended to
     */
    private static void addMovesInDirection(final Board board,
                                            final Vehicle vehicle,
                                            final int direction,
                                            final List<Move> moves) {
        // The cell in front of the vehicle is next to the far end when moving
        // forwards, and next to the anchor when moving backwards.
        final Position front = direction > 0 ? vehicle.farEnd() : vehicle.anchor();
        int steps = 1;
        Position next = front.step(vehicle.orientation(), direction);
        while (board.isFree(next)) {
            moves.add(Move.slide(vehicle.id(), direction * steps));
            steps++;
            next = front.step(vehicle.orientation(), direction * steps);
        }
        if (!board.isInside(next) && canExit(board, vehicle, direction)) {
            // steps - 1 free cells up to the margin, then the whole length to leave.
            final int distance = direction * (steps - 1 + vehicle.length());
            moves.add(new Move(vehicle.id(), distance, true));
        }
    }

    /**
     * Tells whether the vehicle may leave the grid when sliding in the given
     * direction, assuming its path to the margin is already known to be clear.
     *
     * @param board     the board the vehicle is on
     * @param vehicle   the vehicle that would leave
     * @param direction {@code -1} or {@code +1}
     * @return {@code true} if the vehicle is a hero car heading for its own gate
     */
    private static boolean canExit(final Board board, final Vehicle vehicle, final int direction) {
        if (!vehicle.isHero()) {
            return false;
        }
        final Optional<Exit> exit = board.exitOf(vehicle.owner());
        return exit.isPresent()
                && exit.get().side().direction() == direction
                && exit.get().isAlignedWith(vehicle);
    }

    /**
     * Tells whether a move is legal on the given board.
     *
     * @param board the board to move on, must not be {@code null}
     * @param move  the move to check, must not be {@code null}
     * @return {@code true} if the move is one of {@link #legalMoves(Board)}
     */
    public static boolean isLegal(final Board board, final Move move) {
        Objects.requireNonNull(move, "move must not be null");
        return legalMoves(board).contains(move);
    }

    /**
     * Returns the board that results from making a legal move.
     *
     * @param board the board to move on, must not be {@code null}; it is not changed
     * @param move  the move to make, must not be {@code null}
     * @return a new board after the move; an exit move removes the hero car from the board
     * @throws IllegalMoveException if the move is not legal on this board
     */
    public static Board apply(final Board board, final Move move) {
        if (!isLegal(board, move)) {
            throw new IllegalMoveException("Move '" + move.notation() + "' is not allowed on this board.");
        }
        if (move.exit()) {
            return board.withoutVehicle(move.vehicleId());
        }
        final Vehicle vehicle = board.vehicle(move.vehicleId()).orElseThrow();
        return board.withVehicle(vehicle.movedBy(move.distance()));
    }
}
