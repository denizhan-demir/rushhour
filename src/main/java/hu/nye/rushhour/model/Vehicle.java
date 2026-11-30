package hu.nye.rushhour.model;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * An immutable sliding block on the board: either a neutral obstacle or one of
 * the two hero cars.
 * <p>
 * A vehicle covers {@code length} consecutive cells starting at its
 * {@linkplain #anchor() anchor}, which is always the topmost cell of a vertical
 * vehicle and the leftmost cell of a horizontal one. Its orientation never
 * changes: vehicles slide but never rotate.
 * <p>
 * Instances are immutable, so {@link #movedBy(int)} returns a new vehicle
 * instead of modifying this one. That is what makes it safe for the machine
 * opponent to generate hundreds of candidate board states without any of them
 * corrupting the others.
 *
 * @author Denizhan
 */
public final class Vehicle {

    /** The shortest vehicle the game allows; below this the orientation would be ambiguous. */
    public static final int MIN_LENGTH = 2;

    /** Unique, non blank identifier of this vehicle on its board. */
    private final String id;

    /** Topmost cell if vertical, leftmost cell if horizontal. */
    private final Position anchor;

    /** Number of consecutive cells covered, at least {@link #MIN_LENGTH}. */
    private final int length;

    /** The immutable axis this vehicle slides along. */
    private final Orientation orientation;

    /** The player whose winning condition this vehicle serves, or {@link Owner#NONE}. */
    private final Owner owner;

    /**
     * Creates a vehicle.
     *
     * @param id          unique identifier, must not be {@code null} or blank
     * @param anchor      topmost or leftmost occupied cell, must not be {@code null}
     * @param length      number of cells covered, at least {@link #MIN_LENGTH}
     * @param orientation the axis to slide along, must not be {@code null}
     * @param owner       the owning player, or {@link Owner#NONE} for an obstacle
     * @throws NullPointerException     if any reference argument is {@code null}
     * @throws IllegalArgumentException if {@code id} is blank or {@code length} is too small
     */
    public Vehicle(final String id,
                   final Position anchor,
                   final int length,
                   final Orientation orientation,
                   final Owner owner) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.anchor = Objects.requireNonNull(anchor, "anchor must not be null");
        this.orientation = Objects.requireNonNull(orientation, "orientation must not be null");
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Vehicle id must not be blank.");
        }
        if (length < MIN_LENGTH) {
            throw new IllegalArgumentException(
                    "Vehicle '" + id + "' must be at least " + MIN_LENGTH + " cells long, but was " + length);
        }
        this.length = length;
    }

    /**
     * Creates a neutral obstacle, owned by nobody.
     *
     * @param id          unique identifier
     * @param anchor      topmost or leftmost occupied cell
     * @param length      number of cells covered
     * @param orientation the axis to slide along
     * @return a new obstacle vehicle
     */
    public static Vehicle obstacle(final String id,
                                   final Position anchor,
                                   final int length,
                                   final Orientation orientation) {
        return new Vehicle(id, anchor, length, orientation, Owner.NONE);
    }

    /**
     * Returns the unique identifier of this vehicle.
     *
     * @return the identifier, never {@code null} or blank
     */
    public String id() {
        return id;
    }

    /**
     * Returns the topmost cell of a vertical vehicle or the leftmost cell of a
     * horizontal one.
     *
     * @return the anchor cell, never {@code null}
     */
    public Position anchor() {
        return anchor;
    }

    /**
     * Returns the number of cells this vehicle covers.
     *
     * @return the length, at least {@link #MIN_LENGTH}
     */
    public int length() {
        return length;
    }

    /**
     * Returns the axis this vehicle slides along.
     *
     * @return the orientation, never {@code null}
     */
    public Orientation orientation() {
        return orientation;
    }

    /**
     * Returns the player this vehicle belongs to.
     *
     * @return the owner, never {@code null}
     */
    public Owner owner() {
        return owner;
    }

    /**
     * Tells whether this vehicle is a hero car, that is, whether sliding it out
     * of the grid wins the game for somebody.
     *
     * @return {@code true} if the owner is an actual player
     */
    public boolean isHero() {
        return owner.isPlayer();
    }

    /**
     * Returns the far end of this vehicle: the bottommost cell if vertical, the
     * rightmost cell if horizontal.
     *
     * @return the last occupied cell, never {@code null}
     */
    public Position farEnd() {
        return anchor.step(orientation, length - 1);
    }

    /**
     * Returns every cell covered by this vehicle, ordered from the anchor towards
     * the far end.
     *
     * @return an immutable list of exactly {@link #length()} positions
     */
    public List<Position> occupiedCells() {
        return IntStream.range(0, length)
                .mapToObj(offset -> anchor.step(orientation, offset))
                .toList();
    }

    /**
     * Tells whether this vehicle covers the given cell.
     *
     * @param position the cell to test, must not be {@code null}
     * @return {@code true} if the cell is covered by this vehicle
     * @throws NullPointerException if {@code position} is {@code null}
     */
    public boolean occupies(final Position position) {
        Objects.requireNonNull(position, "position must not be null");
        return occupiedCells().contains(position);
    }

    /**
     * Returns a copy of this vehicle slid along its own axis.
     * <p>
     * Nothing is validated here: whether the destination is inside the grid and
     * free is a question about a whole board, not about a single vehicle, so it
     * is answered by the rules layer.
     *
     * @param distance signed number of cells to slide; positive goes right or down
     * @return a new vehicle at the shifted position, or this one if {@code distance} is zero
     */
    public Vehicle movedBy(final int distance) {
        if (distance == 0) {
            return this;
        }
        return new Vehicle(id, anchor.step(orientation, distance), length, orientation, owner);
    }

    /**
     * Compares this vehicle with another one field by field.
     *
     * @param other the object to compare with
     * @return {@code true} if the other object is a vehicle with equal state
     */
    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Vehicle that)) {
            return false;
        }
        return length == that.length
                && id.equals(that.id)
                && anchor.equals(that.anchor)
                && orientation == that.orientation
                && owner == that.owner;
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code of this vehicle
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, anchor, length, orientation, owner);
    }

    /**
     * Returns a short, developer readable description of this vehicle.
     *
     * @return a string such as {@code Vehicle[A (0,1) len=2 HORIZONTAL HUMAN]}
     */
    @Override
    public String toString() {
        return "Vehicle[" + id + " (" + anchor.row() + "," + anchor.col() + ") len=" + length
                + " " + orientation + " " + owner + "]";
    }
}
