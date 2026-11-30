package hu.nye.rushhour.model;

/**
 * The fixed axis along which a {@link Vehicle} occupies cells and may slide.
 * <p>
 * Every constant carries its own unit step vector, so the rest of the engine can
 * walk along a vehicle or slide it without ever branching on the orientation.
 * Moving one step "forward" is always
 * {@code row + rowStep()} and {@code col + colStep()}.
 *
 * @author Denizhan
 */
public enum Orientation {

    /** Occupies consecutive columns inside a single row; slides left and right. */
    HORIZONTAL(0, 1),

    /** Occupies consecutive rows inside a single column; slides up and down. */
    VERTICAL(1, 0);

    /** Row component of one forward step along this axis. */
    private final int rowStep;

    /** Column component of one forward step along this axis. */
    private final int colStep;

    /**
     * Creates an orientation with its unit step vector.
     *
     * @param rowStep row component of a single forward step
     * @param colStep column component of a single forward step
     */
    Orientation(final int rowStep, final int colStep) {
        this.rowStep = rowStep;
        this.colStep = colStep;
    }

    /**
     * Returns the row component of a single forward step along this axis.
     *
     * @return {@code 0} for {@link #HORIZONTAL}, {@code 1} for {@link #VERTICAL}
     */
    public int rowStep() {
        return rowStep;
    }

    /**
     * Returns the column component of a single forward step along this axis.
     *
     * @return {@code 1} for {@link #HORIZONTAL}, {@code 0} for {@link #VERTICAL}
     */
    public int colStep() {
        return colStep;
    }
}
