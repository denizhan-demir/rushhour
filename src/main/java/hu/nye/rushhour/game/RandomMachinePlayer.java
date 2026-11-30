package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Board;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * The machine opponent required by the course: it takes every board state
 * reachable in one turn and picks one of them with uniform probability.
 * <p>
 * Every legal move leads to a different board state, so choosing a move
 * uniformly at random from {@link Rules#legalMoves(Board)} is exactly the same
 * as choosing a reachable state uniformly at random.
 * <p>
 * The random number generator is passed in from outside (dependency injection),
 * so a test can use a {@code Random} with a fixed seed and get the same choices
 * every time.
 *
 * @author Denizhan
 */
public final class RandomMachinePlayer implements Player {

    /** Source of the random choices. */
    private final Random random;

    /**
     * Creates a machine opponent using the given random number generator.
     *
     * @param random the source of randomness, must not be {@code null}
     * @throws NullPointerException if {@code random} is {@code null}
     */
    public RandomMachinePlayer(final Random random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    /**
     * Picks one of the legal moves uniformly at random.
     *
     * @param board      the current board, not used beyond what the moves already describe
     * @param legalMoves every legal move on that board
     * @return a random legal move, or an empty optional if there is none
     */
    @Override
    public Optional<Move> chooseMove(final Board board, final List<Move> legalMoves) {
        if (legalMoves.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(legalMoves.get(random.nextInt(legalMoves.size())));
    }
}
