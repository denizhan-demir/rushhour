package hu.nye.rushhour.io;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.InvalidBoardException;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.model.StandardBoards;
import hu.nye.rushhour.model.Vehicle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a board from the plain text level format.
 * <p>
 * The format is a picture of the grid, one line per row. A dot is an empty cell,
 * any other character is a cell of the vehicle with that one character
 * identifier. {@code A} is the human's hero car and {@code B} the machine's.
 * Empty lines and lines starting with {@code #} are ignored, so a level file can
 * carry comments. For example:
 * <pre>
 * # a tiny 3x6 level
 * ..C...
 * AAC.BB
 * ......
 * </pre>
 * The orientation and the length of each vehicle are worked out from the shape
 * of its cells, which therefore have to form one straight, unbroken line of at
 * least two cells.
 *
 * @author Denizhan
 */
public final class LevelParser {

    /** The character that marks an empty cell. */
    public static final char EMPTY = '.';

    /** The board used when no level file is given, 6 rows by 12 columns. */
    public static final String DEFAULT_LEVEL = String.join("\n",
            "..C...D.....",
            "..C...D..E..",
            "AA...F...E..",
            ".....F.G..BB",
            "HHH....G..I.",
            "......JJJ.I.");

    /** Utility class, not meant to be instantiated. */
    private LevelParser() {
    }

    /**
     * Returns the hard coded default board.
     *
     * @return the default 6x12 board
     */
    public static Board defaultBoard() {
        return parse(DEFAULT_LEVEL);
    }

    /**
     * Reads a level file.
     *
     * @param file path of a UTF-8 text file in the level format
     * @return the board described by the file
     * @throws IOException           if the file cannot be read
     * @throws InvalidBoardException if the content is not a valid level
     */
    public static Board parse(final Path file) throws IOException {
        return parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    /**
     * Reads a level from text.
     *
     * @param text the level in the text format described above
     * @return the board described by the text
     * @throws InvalidBoardException if the text is not a valid level
     */
    public static Board parse(final String text) {
        final List<String> lines = new ArrayList<>();
        for (final String line : text.split("\\R")) {
            final String trimmed = line.strip();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                lines.add(trimmed);
            }
        }
        if (lines.isEmpty()) {
            throw new InvalidBoardException("The level is empty.");
        }
        final int cols = lines.get(0).length();

        // Collect the cells of every vehicle, keyed by its character.
        final Map<Character, List<Position>> cellsById = new LinkedHashMap<>();
        for (int row = 0; row < lines.size(); row++) {
            final String line = lines.get(row);
            if (line.length() != cols) {
                throw new InvalidBoardException("Row " + (row + 1) + " has " + line.length()
                        + " cells, but the first row has " + cols + ".");
            }
            for (int col = 0; col < cols; col++) {
                final char symbol = line.charAt(col);
                if (symbol != EMPTY) {
                    cellsById.computeIfAbsent(symbol, key -> new ArrayList<>()).add(new Position(row, col));
                }
            }
        }

        final List<Vehicle> vehicles = new ArrayList<>();
        cellsById.forEach((symbol, cells) -> vehicles.add(toVehicle(String.valueOf(symbol), cells)));
        return StandardBoards.create(lines.size(), cols, vehicles);
    }

    /**
     * Turns the cells marked with one character into a vehicle.
     * <p>
     * The cells were collected row by row, left to right, so the first one is
     * always the anchor (topmost or leftmost cell).
     *
     * @param id    the identifier of the vehicle
     * @param cells the cells marked with that identifier, in reading order
     * @return the vehicle covering exactly these cells
     * @throws InvalidBoardException if the cells do not form a straight unbroken line of length two or more
     */
    private static Vehicle toVehicle(final String id, final List<Position> cells) {
        if (cells.size() < Vehicle.MIN_LENGTH) {
            throw new InvalidBoardException("Vehicle '" + id + "' covers only " + cells.size()
                    + " cell; every vehicle needs at least " + Vehicle.MIN_LENGTH + ".");
        }
        final Position anchor = cells.get(0);
        final Orientation orientation = cells.get(1).row() == anchor.row()
                ? Orientation.HORIZONTAL
                : Orientation.VERTICAL;
        final Vehicle vehicle = new Vehicle(id, anchor, cells.size(), orientation, StandardBoards.ownerFor(id));
        if (!vehicle.occupiedCells().equals(cells)) {
            throw new InvalidBoardException("The cells of vehicle '" + id
                    + "' do not form one straight, unbroken line.");
        }
        return vehicle;
    }
}
