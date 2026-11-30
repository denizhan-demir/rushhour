package hu.nye.rushhour.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link Vehicle} and the small value types it is built from.
 */
class VehicleTest {

    private final Vehicle horizontal =
            new Vehicle("A", new Position(2, 1), 2, Orientation.HORIZONTAL, Owner.HUMAN);
    private final Vehicle vertical = Vehicle.obstacle("T", new Position(0, 5), 3, Orientation.VERTICAL);

    @Test
    void horizontalVehicleCoversCellsToTheRight() {
        assertEquals(List.of(new Position(2, 1), new Position(2, 2)), horizontal.occupiedCells());
        assertEquals(new Position(2, 2), horizontal.farEnd());
    }

    @Test
    void verticalVehicleCoversCellsDownwards() {
        assertEquals(List.of(new Position(0, 5), new Position(1, 5), new Position(2, 5)),
                vertical.occupiedCells());
        assertEquals(new Position(2, 5), vertical.farEnd());
    }

    @Test
    void occupiesOnlyItsOwnCells() {
        assertTrue(vertical.occupies(new Position(1, 5)));
        assertFalse(vertical.occupies(new Position(3, 5)));
        assertFalse(vertical.occupies(new Position(1, 4)));
    }

    @Test
    void movedByReturnsANewVehicleAndLeavesTheOriginalUnchanged() {
        final Vehicle moved = horizontal.movedBy(3);
        assertEquals(new Position(2, 4), moved.anchor());
        assertEquals(new Position(2, 1), horizontal.anchor());
        assertEquals(horizontal.id(), moved.id());
        assertEquals(horizontal.owner(), moved.owner());
    }

    @Test
    void movedByFollowsTheAxisOfTheVehicle() {
        assertEquals(new Position(2, 5), vertical.movedBy(2).anchor());
        assertEquals(new Position(2, 0), horizontal.movedBy(-1).anchor());
    }

    @Test
    void movedByZeroReturnsTheSameInstance() {
        assertSame(horizontal, horizontal.movedBy(0));
    }

    @Test
    void movingThereAndBackGivesAnEqualVehicle() {
        assertEquals(horizontal, horizontal.movedBy(4).movedBy(-4));
        assertEquals(horizontal.hashCode(), horizontal.movedBy(4).movedBy(-4).hashCode());
    }

    @Test
    void vehiclesInDifferentPlacesAreNotEqual() {
        assertNotEquals(horizontal, horizontal.movedBy(1));
    }

    @Test
    void onlyPlayerOwnedVehiclesAreHeroes() {
        assertTrue(horizontal.isHero());
        assertFalse(vertical.isHero());
    }

    @Test
    void rejectsTooShortVehicle() {
        assertThrows(IllegalArgumentException.class,
                () -> Vehicle.obstacle("X", new Position(0, 0), 1, Orientation.HORIZONTAL));
    }

    @Test
    void rejectsBlankId() {
        assertThrows(IllegalArgumentException.class,
                () -> Vehicle.obstacle(" ", new Position(0, 0), 2, Orientation.HORIZONTAL));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class,
                () -> Vehicle.obstacle("X", null, 2, Orientation.HORIZONTAL));
        assertThrows(NullPointerException.class,
                () -> Vehicle.obstacle("X", new Position(0, 0), 2, null));
    }

    @Test
    void positionStepsAlongBothAxes() {
        final Position start = new Position(3, 3);
        assertEquals(new Position(3, 5), start.step(Orientation.HORIZONTAL, 2));
        assertEquals(new Position(1, 3), start.step(Orientation.VERTICAL, -2));
    }

    @Test
    void ownerOpponents() {
        assertEquals(Owner.MACHINE, Owner.HUMAN.opponent());
        assertEquals(Owner.HUMAN, Owner.MACHINE.opponent());
        assertThrows(IllegalStateException.class, Owner.NONE::opponent);
    }
}
