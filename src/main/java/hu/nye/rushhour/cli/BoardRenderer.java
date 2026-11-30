package hu.nye.rushhour.cli;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Exit;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.model.Side;

import java.util.Optional;

/**
 * Draws a board as text for the console.
 * <p>
 * Example output for a small board, where the human's gate is on row 2 and the
 * machine's on row 3:
 * <pre>
 *      a b c d e f
 *    +-------------+
 *  1 | . . C . . . |
 *  2 | A A C . . . &gt; A
 *  3 &lt; . . . . B B |
 *    +-------------+
 * </pre>
 *
 * @author Denizhan
 */
public final class BoardRenderer {

    /** Utility class, not meant to be instantiated. */
    private BoardRenderer() {
    }

    /**
     * Renders the board with column letters, row numbers and exit markers.
     *
     * @param board the board to draw
     * @return the multi line drawing, ending with a line break
     */
    public static String render(final Board board) {
        final StringBuilder out = new StringBuilder();
        out.append("     ");
        for (int col = 0; col < board.cols(); col++) {
            out.append(Coordinates.columnLetter(col)).append(' ');
        }
        out.append('\n');
        final String border = "   +" + "-".repeat(board.cols() * 2 + 1) + "+\n";
        out.append(border);

        for (int row = 0; row < board.rows(); row++) {
            out.append(String.format("%2d ", row + 1));
            out.append(hasExit(board, Owner.MACHINE, Side.LEFT, row) ? "< " : "| ");
            for (int col = 0; col < board.cols(); col++) {
                out.append(board.vehicleAt(new Position(row, col))
                        .map(vehicle -> vehicle.id().charAt(0))
                        .orElse('.'));
                out.append(' ');
            }
            out.append(hasExit(board, Owner.HUMAN, Side.RIGHT, row) ? "> A" : "|");
            out.append('\n');
        }
        out.append(border);
        return out.toString();
    }

    /**
     * Tells whether the given player's gate opens on the given side of the given row.
     *
     * @param board the board
     * @param owner the player
     * @param side  the expected side
     * @param row   the row index
     * @return {@code true} if the gate is exactly there
     */
    private static boolean hasExit(final Board board, final Owner owner, final Side side, final int row) {
        final Optional<Exit> exit = board.exitOf(owner);
        return exit.isPresent() && exit.get().side() == side && exit.get().line() == row;
    }
}
