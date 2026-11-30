package hu.nye.rushhour.model;

/**
 * The gate on the margin of the grid through which one player's hero car has to
 * leave in order to win.
 * <p>
 * The gate is described by the margin it sits on and by the single row or column
 * it is aligned with. For {@link Side#LEFT} and {@link Side#RIGHT} the
 * {@code line} is a row index, for {@link Side#TOP} and {@link Side#BOTTOM} it is
 * a column index.
 *
 * @param side the margin the gate opens on
 * @param line the row index for a left or right gate, the column index otherwise
 * @author Denizhan
 */
public record Exit(Side side, int line) {

    /**
     * Validates the components of the gate.
     *
     * @throws NullPointerException     if {@code side} is {@code null}
     * @throws IllegalArgumentException if {@code line} is negative
     */
    public Exit {
        if (side == null) {
            throw new NullPointerException("side must not be null");
        }
        if (line < 0) {
            throw new IllegalArgumentException("Exit line must not be negative, but was " + line);
        }
    }

    /**
     * Tells whether the given vehicle lies on the track that leads to this gate,
     * that is, whether it has the right orientation and sits on the right line.
     * <p>
     * This only checks the alignment. Whether the path is actually clear is
     * decided later by the rules, against a concrete board.
     *
     * @param vehicle the vehicle to check, must not be {@code null}
     * @return {@code true} if the vehicle is aligned with this gate
     * @throws NullPointerException if {@code vehicle} is {@code null}
     */
    public boolean isAlignedWith(final Vehicle vehicle) {
        if (vehicle == null) {
            throw new NullPointerException("vehicle must not be null");
        }
        if (vehicle.orientation() != side.axis()) {
            return false;
        }
        final Position anchor = vehicle.anchor();
        return side.axis() == Orientation.HORIZONTAL
                ? anchor.row() == line
                : anchor.col() == line;
    }
}
