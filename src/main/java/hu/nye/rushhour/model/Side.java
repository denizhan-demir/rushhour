package hu.nye.rushhour.model;

/**
 * One of the four margins of the grid, used to place an {@link Exit}.
 *
 * @author Denizhan
 */
public enum Side {

    /** The left margin, beyond column {@code 0}. */
    LEFT(Orientation.HORIZONTAL, -1),

    /** The right margin, beyond the last column. */
    RIGHT(Orientation.HORIZONTAL, 1),

    /** The top margin, above row {@code 0}. */
    TOP(Orientation.VERTICAL, -1),

    /** The bottom margin, below the last row. */
    BOTTOM(Orientation.VERTICAL, 1);

    /** The axis a vehicle must have in order to leave through this side. */
    private final Orientation axis;

    /** {@code +1} if leaving means growing indices, {@code -1} if shrinking. */
    private final int direction;

    /**
     * Creates a side with the axis and the sign of the escaping direction.
     *
     * @param axis      the orientation a hero car needs to exit here
     * @param direction {@code +1} towards growing indices, {@code -1} towards shrinking ones
     */
    Side(final Orientation axis, final int direction) {
        this.axis = axis;
        this.direction = direction;
    }

    /**
     * Returns the orientation a hero car must have to leave through this side.
     *
     * @return {@link Orientation#HORIZONTAL} for the left and right margins,
     *         {@link Orientation#VERTICAL} for the top and bottom ones
     */
    public Orientation axis() {
        return axis;
    }

    /**
     * Returns the sign of the movement that leads out through this side.
     *
     * @return {@code +1} when escaping increases the index, {@code -1} when it decreases it
     */
    public int direction() {
        return direction;
    }
}
