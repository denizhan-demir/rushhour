package hu.nye.rushhour.model;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Collections;

/**
 * An immutable snapshot of the whole playing field: its size, every vehicle on
 * it and the two exit gates.
 * <p>
 * The vehicles are the single source of truth. Which cells are occupied is
 * derived from them once, in the constructor, and cached in a lookup map. Keeping
 * the occupancy in a second, independently updated structure would invite the
 * two to drift apart, which is a classic source of bugs in grid games.
 * <p>
 * Every operation that would change the field returns a new board instead
 * ({@link #withVehicle(Vehicle)}, {@link #withoutVehicle(String)}). Because a
 * board can never change after it has been built, the machine opponent can
 * enumerate every state reachable in one turn and hold all of them at the same
 * time without any risk of interference.
 * <p>
 * The constructor refuses to build a board that breaks the rules of the game, so
 * any {@code Board} instance that exists is a legal one.
 *
 * @author Denizhan
 */
public final class Board {

    /** Number of rows, at least one. */
    private final int rows;

    /** Number of columns, at least one. */
    private final int cols;

    /** Vehicles by identifier, in insertion order, unmodifiable. */
    private final Map<String, Vehicle> vehicles;

    /** Exit gates by owning player, unmodifiable. */
    private final Map<Owner, Exit> exits;

    /** Derived lookup from every covered cell to its vehicle, unmodifiable. */
    private final Map<Position, Vehicle> occupancy;

    /**
     * Creates a board and checks every invariant of the game.
     *
     * @param rows     number of rows, must be positive
     * @param cols     number of columns, must be positive
     * @param vehicles the vehicles to place, must not be {@code null} and must not contain {@code null}
     * @param exits    the exit gates per player, must not be {@code null}
     * @throws NullPointerException  if {@code vehicles} or {@code exits} is {@code null}
     * @throws InvalidBoardException if the size is not positive, an identifier is duplicated,
     *                               a vehicle hangs off the grid, two vehicles overlap,
     *                               a player owns more than one hero car, or a hero car is
     *                               not aligned with the gate of its own player
     */
    public Board(final int rows,
                 final int cols,
                 final Collection<Vehicle> vehicles,
                 final Map<Owner, Exit> exits) {
        Objects.requireNonNull(vehicles, "vehicles must not be null");
        Objects.requireNonNull(exits, "exits must not be null");
        if (rows <= 0 || cols <= 0) {
            throw new InvalidBoardException(
                    "Board size must be positive, but was " + rows + "x" + cols + ".");
        }
        this.rows = rows;
        this.cols = cols;

        final Map<String, Vehicle> byId = new LinkedHashMap<>();
        final Map<Position, Vehicle> cells = new HashMap<>();
        final Map<Owner, Vehicle> heroes = new EnumMap<>(Owner.class);

        for (final Vehicle vehicle : vehicles) {
            Objects.requireNonNull(vehicle, "vehicles must not contain null");
            if (byId.put(vehicle.id(), vehicle) != null) {
                throw new InvalidBoardException("Duplicate vehicle id '" + vehicle.id() + "'.");
            }
            for (final Position cell : vehicle.occupiedCells()) {
                if (!isInside(cell, rows, cols)) {
                    throw new InvalidBoardException("Vehicle '" + vehicle.id()
                            + "' reaches " + describe(cell)
                            + ", which is outside the " + rows + "x" + cols + " grid.");
                }
                final Vehicle other = cells.put(cell, vehicle);
                if (other != null) {
                    throw new InvalidBoardException("Vehicles '" + other.id() + "' and '"
                            + vehicle.id() + "' overlap at " + describe(cell) + ".");
                }
            }
            if (vehicle.isHero() && heroes.put(vehicle.owner(), vehicle) != null) {
                throw new InvalidBoardException(
                        "Player " + vehicle.owner() + " owns more than one hero car.");
            }
        }

        final Map<Owner, Exit> gates = new EnumMap<>(Owner.class);
        exits.forEach((owner, exit) -> {
            Objects.requireNonNull(owner, "exit owner must not be null");
            Objects.requireNonNull(exit, "exit must not be null");
            if (!owner.isPlayer()) {
                throw new InvalidBoardException("Only a player can own an exit, not " + owner + ".");
            }
            if (!isLineInside(exit, rows, cols)) {
                throw new InvalidBoardException("Exit of " + owner + " is on line " + exit.line()
                        + ", which is outside the " + rows + "x" + cols + " grid.");
            }
            final Vehicle hero = heroes.get(owner);
            if (hero != null && !exit.isAlignedWith(hero)) {
                throw new InvalidBoardException("Hero car '" + hero.id() + "' of " + owner
                        + " is not aligned with its own " + exit.side() + " exit on line " + exit.line() + ".");
            }
            gates.put(owner, exit);
        });

        this.vehicles = Collections.unmodifiableMap(byId);
        this.occupancy = Map.copyOf(cells);
        this.exits = Map.copyOf(gates);
    }

    /**
     * Describes a cell for an error message, counting rows and columns from one
     * as people do.
     *
     * @param position the cell
     * @return a text such as {@code row 3, column 5}
     */
    private static String describe(final Position position) {
        return "row " + (position.row() + 1) + ", column " + (position.col() + 1);
    }

    /**
     * Tells whether a cell lies inside a grid of the given size.
     *
     * @param position the cell to test
     * @param rows     number of rows of the grid
     * @param cols     number of columns of the grid
     * @return {@code true} if both indices are within bounds
     */
    private static boolean isInside(final Position position, final int rows, final int cols) {
        return position.row() >= 0 && position.row() < rows
                && position.col() >= 0 && position.col() < cols;
    }

    /**
     * Tells whether the row or column an exit is aligned with exists in a grid of
     * the given size.
     *
     * @param exit the gate to test
     * @param rows number of rows of the grid
     * @param cols number of columns of the grid
     * @return {@code true} if the line index is within bounds
     */
    private static boolean isLineInside(final Exit exit, final int rows, final int cols) {
        final int limit = exit.side().axis() == Orientation.HORIZONTAL ? rows : cols;
        return exit.line() >= 0 && exit.line() < limit;
    }

    /**
     * Returns the number of rows of this grid.
     *
     * @return the row count, always positive
     */
    public int rows() {
        return rows;
    }

    /**
     * Returns the number of columns of this grid.
     *
     * @return the column count, always positive
     */
    public int cols() {
        return cols;
    }

    /**
     * Returns every vehicle currently on the board, in the order they were placed.
     *
     * @return an unmodifiable collection of vehicles, possibly empty
     */
    public Collection<Vehicle> vehicles() {
        return vehicles.values();
    }

    /**
     * Looks a vehicle up by its identifier.
     *
     * @param id the identifier to look for, may be {@code null}
     * @return the vehicle, or an empty optional if no vehicle has this identifier
     */
    public Optional<Vehicle> vehicle(final String id) {
        return Optional.ofNullable(vehicles.get(id));
    }

    /**
     * Returns the vehicle covering the given cell.
     *
     * @param position the cell to look at, must not be {@code null}
     * @return the vehicle covering it, or an empty optional if the cell is free
     * @throws NullPointerException if {@code position} is {@code null}
     */
    public Optional<Vehicle> vehicleAt(final Position position) {
        Objects.requireNonNull(position, "position must not be null");
        return Optional.ofNullable(occupancy.get(position));
    }

    /**
     * Tells whether a cell lies inside this grid.
     *
     * @param position the cell to test, must not be {@code null}
     * @return {@code true} if the cell is within the bounds of this board
     * @throws NullPointerException if {@code position} is {@code null}
     */
    public boolean isInside(final Position position) {
        Objects.requireNonNull(position, "position must not be null");
        return isInside(position, rows, cols);
    }

    /**
     * Tells whether a cell lies inside this grid and is not covered by any vehicle.
     *
     * @param position the cell to test, must not be {@code null}
     * @return {@code true} if the cell exists and is empty
     * @throws NullPointerException if {@code position} is {@code null}
     */
    public boolean isFree(final Position position) {
        return isInside(position) && !occupancy.containsKey(position);
    }

    /**
     * Returns the exit gate of the given player.
     *
     * @param owner the player whose gate is wanted, may be {@code null}
     * @return the gate, or an empty optional if this player has none
     */
    public Optional<Exit> exitOf(final Owner owner) {
        return Optional.ofNullable(exits.get(owner));
    }

    /**
     * Returns the hero car of the given player.
     *
     * @param owner the player whose hero car is wanted, may be {@code null}
     * @return the hero car, or an empty optional if this player has none on the board
     */
    public Optional<Vehicle> heroOf(final Owner owner) {
        return vehicles.values().stream()
                .filter(vehicle -> vehicle.owner() == owner && vehicle.isHero())
                .findFirst();
    }

    /**
     * Returns a copy of this board with the given vehicle added, or with the
     * vehicle of the same identifier replaced.
     * <p>
     * This single operation serves both purposes of the program: the board editor
     * uses it to place a vehicle, and the game uses it to put a slid vehicle back.
     * The result is validated like any other board, so an overlapping or
     * overhanging placement is rejected rather than silently accepted.
     *
     * @param vehicle the vehicle to add or replace, must not be {@code null}
     * @return a new board containing the vehicle; this board is left unchanged
     * @throws NullPointerException  if {@code vehicle} is {@code null}
     * @throws InvalidBoardException if the resulting board would be illegal
     */
    public Board withVehicle(final Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "vehicle must not be null");
        final Map<String, Vehicle> next = new LinkedHashMap<>(vehicles);
        next.put(vehicle.id(), vehicle);
        return new Board(rows, cols, next.values(), exits);
    }

    /**
     * Returns a copy of this board without the vehicle of the given identifier.
     * <p>
     * Removing a hero car is how a player wins: the car has left the grid, so it
     * is no longer on the board.
     *
     * @param id the identifier of the vehicle to remove, may be {@code null}
     * @return a new board without that vehicle, or this board if no vehicle matched
     */
    public Board withoutVehicle(final String id) {
        if (!vehicles.containsKey(id)) {
            return this;
        }
        final Map<String, Vehicle> next = new LinkedHashMap<>(vehicles);
        next.remove(id);
        return new Board(rows, cols, next.values(), exits);
    }

    /**
     * Returns a short, developer readable description of this board.
     *
     * @return a string naming the size and the number of vehicles
     */
    @Override
    public String toString() {
        return "Board[" + rows + "x" + cols + ", " + vehicles.size() + " vehicles]";
    }
}
