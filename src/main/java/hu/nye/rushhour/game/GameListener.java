package hu.nye.rushhour.game;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Owner;

/**
 * Receives notifications about what happens during a game.
 * <p>
 * This is the <strong>Observer</strong> design pattern. The {@link GameRunner}
 * announces events without knowing who listens; the command line interface
 * listens and prints the board. The game logic therefore never writes to the
 * console itself, which is also why it can be tested without one.
 *
 * @author Denizhan
 */
public interface GameListener {

    /**
     * Called after a move has been made.
     *
     * @param player the player who made the move
     * @param move   the move that was made
     * @param after  the board after the move
     */
    void onMove(Owner player, Move move, Board after);

    /**
     * Called once, when the game has ended.
     *
     * @param result the final status of the game
     */
    void onGameOver(GameStatus result);
}
