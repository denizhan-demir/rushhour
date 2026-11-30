package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Owner;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Drives a {@link Game} from start to end by asking the players for moves in
 * turn and reporting each step to a listener.
 *
 * @author Denizhan
 */
public final class GameRunner {

    /** Plays for the human side. */
    private final Player human;

    /** Plays for the machine side. */
    private final Player machine;

    /** Is told about every move and about the result. */
    private final GameListener listener;

    /**
     * Creates a runner for the given players.
     *
     * @param human    the player controlling hero car A, must not be {@code null}
     * @param machine  the player controlling hero car B, must not be {@code null}
     * @param listener receives the game events, must not be {@code null}
     */
    public GameRunner(final Player human, final Player machine, final GameListener listener) {
        this.human = Objects.requireNonNull(human, "human must not be null");
        this.machine = Objects.requireNonNull(machine, "machine must not be null");
        this.listener = Objects.requireNonNull(listener, "listener must not be null");
    }

    /**
     * Plays the game until it is over.
     * <p>
     * A player that returns no move resigns.
     *
     * @param game the game to play, must not be {@code null}
     * @return the final status of the game
     * @throws IllegalMoveException if a player returns a move that is not legal,
     *                              which would be a programming error in that player
     */
    public GameStatus run(final Game game) {
        Objects.requireNonNull(game, "game must not be null");
        while (!game.isOver()) {
            final Owner mover = game.currentPlayer();
            final Player player = mover == Owner.HUMAN ? human : machine;
            final List<Move> legal = game.legalMoves();
            final Optional<Move> choice = player.chooseMove(game.board(), legal);
            if (choice.isEmpty()) {
                game.resign();
            } else {
                game.play(choice.get());
                listener.onMove(mover, choice.get(), game.board());
            }
        }
        listener.onGameOver(game.status());
        return game.status();
    }
}
