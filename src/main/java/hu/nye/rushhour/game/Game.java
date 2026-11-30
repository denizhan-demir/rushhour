package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Vehicle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * One match of two-player Rush Hour: the current board, whose turn it is, the
 * moves made so far and the outcome.
 * <p>
 * The boards themselves are immutable; a game simply moves from one board to the
 * next. The game enforces turn order and the end of the match, while the
 * question of what a legal move is belongs to {@link Rules}. Every move and the
 * outcome are written to the log, which satisfies the "logging for the games"
 * requirement.
 *
 * @author Denizhan
 */
public final class Game {

    /** Logger of the game events; configured in {@code Main}. */
    private static final Logger LOGGER = Logger.getLogger(Game.class.getName());

    /** The board as it is now. */
    private Board board;

    /** The player who has to move next. The human always starts. */
    private Owner currentPlayer = Owner.HUMAN;

    /** Whether the game is running, won or drawn. */
    private GameStatus status = GameStatus.IN_PROGRESS;

    /** Every move made so far, in order. */
    private final List<Move> history = new ArrayList<>();

    /**
     * Starts a new game on the given board.
     *
     * @param board the starting board, must contain both hero cars and both exits
     * @throws NullPointerException     if {@code board} is {@code null}
     * @throws IllegalArgumentException if a hero car or an exit gate is missing
     */
    public Game(final Board board) {
        this.board = Objects.requireNonNull(board, "board must not be null");
        for (final Owner player : List.of(Owner.HUMAN, Owner.MACHINE)) {
            if (board.heroOf(player).isEmpty() || board.exitOf(player).isEmpty()) {
                throw new IllegalArgumentException(
                        "The board needs a hero car and an exit for " + player + " before playing.");
            }
        }
        LOGGER.info(() -> "New game started on " + board);
        checkForDraw();
    }

    /**
     * Returns the current board.
     *
     * @return the board, never {@code null}
     */
    public Board board() {
        return board;
    }

    /**
     * Returns the player who has to move next.
     *
     * @return {@link Owner#HUMAN} or {@link Owner#MACHINE}
     */
    public Owner currentPlayer() {
        return currentPlayer;
    }

    /**
     * Returns the phase the game is in.
     *
     * @return the status, never {@code null}
     */
    public GameStatus status() {
        return status;
    }

    /**
     * Tells whether the game has finished.
     *
     * @return {@code true} if somebody won or the game is drawn
     */
    public boolean isOver() {
        return status.isOver();
    }

    /**
     * Returns the moves made so far.
     *
     * @return an unmodifiable view of the move history, oldest first
     */
    public List<Move> history() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Returns the legal moves of the player to move.
     *
     * @return all legal moves on the current board
     */
    public List<Move> legalMoves() {
        return Rules.legalMoves(board);
    }

    /**
     * Makes a move for the player whose turn it is and passes the turn on.
     * <p>
     * If the move takes a hero car out of the grid, the owner of that car wins.
     * If after the move the next player has no legal move, the game is a draw.
     *
     * @param move the move to make, must not be {@code null}
     * @throws IllegalStateException if the game is already over
     * @throws IllegalMoveException  if the move is not legal on the current board
     */
    public void play(final Move move) {
        if (isOver()) {
            throw new IllegalStateException("The game is already over: " + status);
        }
        final Vehicle moved = board.vehicle(Objects.requireNonNull(move, "move must not be null").vehicleId())
                .orElseThrow(() -> new IllegalMoveException("There is no vehicle '" + move.vehicleId() + "'."));
        board = Rules.apply(board, move);
        history.add(move);
        LOGGER.info(() -> "Turn " + history.size() + ": " + currentPlayer + " played " + move.notation());

        if (move.exit()) {
            finish(GameStatus.wonBy(moved.owner()));
            return;
        }
        currentPlayer = currentPlayer.opponent();
        checkForDraw();
    }

    /**
     * Ends the game by giving it up. The opponent of the player to move wins.
     *
     * @throws IllegalStateException if the game is already over
     */
    public void resign() {
        if (isOver()) {
            throw new IllegalStateException("The game is already over: " + status);
        }
        LOGGER.info(() -> currentPlayer + " resigned.");
        finish(GameStatus.wonBy(currentPlayer.opponent()));
    }

    /**
     * Declares a draw if the player to move is completely stuck.
     */
    private void checkForDraw() {
        if (legalMoves().isEmpty()) {
            finish(GameStatus.DRAW);
        }
    }

    /**
     * Records the end of the game.
     *
     * @param result the final status
     */
    private void finish(final GameStatus result) {
        status = result;
        LOGGER.info(() -> "Game over after " + history.size() + " moves: " + result);
    }
}
