package hu.nye.rushhour.model;

/**
 * A single cell of the grid, addressed by a zero based row and column index.
 * <p>
 * Rows grow downwards and columns grow to the right, so {@code (0, 0)} is the
 * top left cell. This class deliberately knows nothing about the letter and
 * number notation the user sees ({@code c3} and the like): the course
 * specification requires the engine to be independent of the coordinate
 * representation, so that translation lives in the command line layer.
 * <p>
 * Implemented as a record, which makes it an immutable value object with
 * generated {@code equals}, {@code hashCode} and {@code toString}. Correct
 * equality matters here, because positions are used as keys of the occupancy map
 * in {@link Board}.
 *
 * @param row zero based row index, growing downwards
 * @param col zero based column index, growing to the right
 * @author Denizhan
 */
public record Position(int row, int col) {

    /**
     * Returns the position reached by stepping {@code distance} cells along the
     * given axis. A negative distance steps backwards.
     *
     * @param orientation the axis to step along
     * @param distance    number of cells to step, may be negative or zero
     * @return a new position offset along the axis; this position is left unchanged
     * @throws NullPointerException if {@code orientation} is {@code null}
     */
    public Position step(final Orientation orientation, final int distance) {
        if (orientation == null) {
            throw new NullPointerException("orientation must not be null");
        }
        return new Position(
                row + orientation.rowStep() * distance,
                col + orientation.colStep() * distance);
    }
}
