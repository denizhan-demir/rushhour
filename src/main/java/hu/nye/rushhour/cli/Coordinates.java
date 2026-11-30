package hu.nye.rushhour.cli;

import hu.nye.rushhour.model.Position;

import java.util.Locale;
import java.util.Optional;

/**
 * Translates between the cell names the user types, such as {@code c3}, and the
 * zero based {@link Position} the engine works with.
 * <p>
 * Columns are letters starting at {@code a}, rows are numbers starting at
 * {@code 1}. Keeping this translation in the command line layer is what keeps
 * the engine independent of the coordinate representation, as the course
 * specification asks.
 *
 * @author Denizhan
 */
public final class Coordinates {

    /** Utility class, not meant to be instantiated. */
    private Coordinates() {
    }

    /**
     * Returns the letter naming a column.
     *
     * @param col zero based column index, between 0 and 25
     * @return {@code a} for column 0, {@code b} for column 1 and so on
     */
    public static char columnLetter(final int col) {
        return (char) ('a' + col);
    }

    /**
     * Reads a cell name such as {@code c3} or {@code L6}.
     *
     * @param text the cell name typed by the user, may be {@code null}
     * @return the position, or an empty optional if the text is not a cell name
     */
    public static Optional<Position> parse(final String text) {
        if (text == null || text.length() < 2) {
            return Optional.empty();
        }
        final String lower = text.toLowerCase(Locale.ROOT);
        final char letter = lower.charAt(0);
        if (letter < 'a' || letter > 'z') {
            return Optional.empty();
        }
        try {
            final int row = Integer.parseInt(lower.substring(1));
            return row < 1 ? Optional.empty() : Optional.of(new Position(row - 1, letter - 'a'));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * Returns the name of a cell, for example {@code c3}.
     *
     * @param position the cell
     * @return the cell name the user would type
     */
    public static String format(final Position position) {
        return columnLetter(position.col()) + String.valueOf(position.row() + 1);
    }
}
