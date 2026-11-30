package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Board;

import java.util.List;
import java.util.Optional;

/**
 * Something that can decide on a move: the person at the keyboard or the
 * machine opponent.
 * <p>
 * This is the <strong>Strategy</strong> design pattern. The {@link GameRunner}
 * only knows this interface, so it runs the game in exactly the same way whoever
 * sits on either side, and a smarter machine opponent could be added later
 * without touching the game loop.
 *
 * @author Denizhan
 */
public interface Player {

    /**
     * Chooses the next move.
     *
     * @param board      the current board, never {@code null}
     * @param legalMoves every legal move on that board, never empty when called by the runner
     * @return the chosen move, which must be one of {@code legalMoves},
     *         or an empty optional if the player resigns
     */
    Optional<Move> chooseMove(Board board, List<Move> legalMoves);
}
