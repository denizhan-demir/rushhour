package hu.nye.rushhour.model;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Builds boards that follow the standard conventions of this program, so the
 * level file reader, the board editor and the database do not each have to
 * repeat them.
 * <p>
 * This is the <strong>Factory</strong> design pattern: the callers only hand
 * over the size and the vehicles, and the factory decides the rest. The
 * conventions are:
 * <ul>
 *     <li>the vehicle with identifier {@value #HUMAN_HERO_ID} is the hero car of the human,</li>
 *     <li>the vehicle with identifier {@value #MACHINE_HERO_ID} is the hero car of the machine,</li>
 *     <li>the human leaves through the right margin, in the row of hero car A,</li>
 *     <li>the machine leaves through the left margin, in the row of hero car B.</li>
 * </ul>
 * Because each gate follows its hero car's row, the board editor can place the
 * hero cars anywhere and the gates always line up with them.
 *
 * @author Denizhan
 */
public final class StandardBoards {

    /** Identifier of the human player's hero car. */
    public static final String HUMAN_HERO_ID = "A";

    /** Identifier of the machine player's hero car. */
    public static final String MACHINE_HERO_ID = "B";

    /** Utility class, not meant to be instantiated. */
    private StandardBoards() {
    }

    /**
     * Tells who owns the vehicle with the given identifier under the standard
     * conventions.
     *
     * @param id the vehicle identifier
     * @return {@link Owner#HUMAN} for {@code A}, {@link Owner#MACHINE} for {@code B},
     *         {@link Owner#NONE} for everything else
     */
    public static Owner ownerFor(final String id) {
        if (HUMAN_HERO_ID.equals(id)) {
            return Owner.HUMAN;
        }
        if (MACHINE_HERO_ID.equals(id)) {
            return Owner.MACHINE;
        }
        return Owner.NONE;
    }

    /**
     * Creates a board whose exit gates are derived from the rows of the hero cars.
     * A player whose hero car is missing simply gets no gate.
     *
     * @param rows     number of rows
     * @param cols     number of columns
     * @param vehicles the vehicles to place; their owners decide which ones are hero cars
     * @return the new board
     * @throws InvalidBoardException if the board breaks any rule, for example a vertical hero car
     */
    public static Board create(final int rows, final int cols, final Collection<Vehicle> vehicles) {
        final Map<Owner, Exit> exits = new EnumMap<>(Owner.class);
        for (final Vehicle vehicle : vehicles) {
            if (vehicle.owner() == Owner.HUMAN) {
                exits.put(Owner.HUMAN, new Exit(Side.RIGHT, vehicle.anchor().row()));
            } else if (vehicle.owner() == Owner.MACHINE) {
                exits.put(Owner.MACHINE, new Exit(Side.LEFT, vehicle.anchor().row()));
            }
        }
        return new Board(rows, cols, vehicles, exits);
    }
}
