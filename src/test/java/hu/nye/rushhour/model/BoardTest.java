package hu.nye.rushhour.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link Board}, especially of the invariants its constructor enforces.
 */
class BoardTest {

    private final Vehicle heroA = new Vehicle("A", new Position(2, 1), 2, Orientation.HORIZONTAL, Owner.HUMAN);
    private final Vehicle heroB = new Vehicle("B", new Position(4, 8), 2, Orientation.HORIZONTAL, Owner.MACHINE);
    private final Vehicle wall = Vehicle.obstacle("T", new Position(0, 5), 3, Orientation.VERTICAL);
    private final Map<Owner, Exit> exits = Map.of(
            Owner.HUMAN, new Exit(Side.RIGHT, 2),
            Owner.MACHINE, new Exit(Side.LEFT, 4));
    private final Board board = new Board(6, 12, List.of(heroA, heroB, wall), exits);

    @Test
    void knowsItsSizeAndVehicles() {
        assertEquals(6, board.rows());
        assertEquals(12, board.cols());
        assertEquals(3, board.vehicles().size());
        assertSame(heroA, board.vehicle("A").orElseThrow());
        assertTrue(board.vehicle("nope").isEmpty());
    }

    @Test
    void findsTheVehicleCoveringACell() {
        assertSame(wall, board.vehicleAt(new Position(1, 5)).orElseThrow());
        assertTrue(board.vehicleAt(new Position(0, 0)).isEmpty());
    }

    @Test
    void cellIsFreeOnlyIfInsideAndEmpty() {
        assertTrue(board.isFree(new Position(0, 0)));
        assertFalse(board.isFree(new Position(2, 1)));
        assertFalse(board.isFree(new Position(-1, 0)));
        assertFalse(board.isFree(new Position(0, 12)));
    }

    @Test
    void findsHeroesAndExits() {
        assertSame(heroA, board.heroOf(Owner.HUMAN).orElseThrow());
        assertSame(heroB, board.heroOf(Owner.MACHINE).orElseThrow());
        assertEquals(Side.LEFT, board.exitOf(Owner.MACHINE).orElseThrow().side());
    }

    @Test
    void withVehicleReturnsANewBoardAndKeepsTheOldOne() {
        final Board next = board.withVehicle(heroA.movedBy(2));
        assertNotSame(board, next);
        assertFalse(board.isFree(new Position(2, 1)));
        assertTrue(next.isFree(new Position(2, 1)));
        assertFalse(next.isFree(new Position(2, 4)));
    }

    @Test
    void withoutVehicleRemovesIt() {
        assertTrue(board.withoutVehicle("A").heroOf(Owner.HUMAN).isEmpty());
        assertSame(board, board.withoutVehicle("unknown"));
    }

    @Test
    void vehicleListCannotBeModifiedFromOutside() {
        assertThrows(UnsupportedOperationException.class, () -> board.vehicles().clear());
    }

    @Test
    void rejectsOverlappingVehicles() {
        assertThrows(InvalidBoardException.class, () -> board.withVehicle(heroA.movedBy(3)));
    }

    @Test
    void rejectsVehicleOutsideTheGrid() {
        final Vehicle hanging = Vehicle.obstacle("X", new Position(5, 11), 2, Orientation.HORIZONTAL);
        assertThrows(InvalidBoardException.class, () -> new Board(6, 12, List.of(hanging), Map.of()));
    }

    @Test
    void rejectsDuplicateIds() {
        final Vehicle twin = Vehicle.obstacle("T", new Position(5, 0), 2, Orientation.HORIZONTAL);
        assertThrows(InvalidBoardException.class, () -> new Board(6, 12, List.of(wall, twin), Map.of()));
    }

    @Test
    void rejectsTwoHeroesForOnePlayer() {
        final Vehicle secondHero = new Vehicle("C", new Position(2, 8), 2, Orientation.HORIZONTAL, Owner.HUMAN);
        assertThrows(InvalidBoardException.class,
                () -> new Board(6, 12, List.of(heroA, secondHero), Map.of()));
    }

    @Test
    void rejectsHeroNotAlignedWithItsExit() {
        assertThrows(InvalidBoardException.class,
                () -> new Board(6, 12, List.of(heroA), Map.of(Owner.HUMAN, new Exit(Side.RIGHT, 3))));
    }

    @Test
    void rejectsVerticalHeroForASideExit() {
        final Vehicle upright = new Vehicle("A", new Position(2, 1), 2, Orientation.VERTICAL, Owner.HUMAN);
        assertThrows(InvalidBoardException.class,
                () -> new Board(6, 12, List.of(upright), Map.of(Owner.HUMAN, new Exit(Side.RIGHT, 2))));
    }

    @Test
    void rejectsExitOutsideTheGrid() {
        assertThrows(InvalidBoardException.class,
                () -> new Board(6, 12, List.of(), Map.of(Owner.HUMAN, new Exit(Side.RIGHT, 6))));
    }

    @Test
    void rejectsExitForNeutralOwner() {
        assertThrows(InvalidBoardException.class,
                () -> new Board(6, 12, List.of(), Map.of(Owner.NONE, new Exit(Side.RIGHT, 1))));
    }

    @Test
    void rejectsNonPositiveSize() {
        assertThrows(InvalidBoardException.class, () -> new Board(0, 12, List.of(), Map.of()));
        assertThrows(InvalidBoardException.class, () -> new Board(6, -1, List.of(), Map.of()));
    }

    @Test
    void standardBoardsDeriveExitsFromHeroRows() {
        final Board standard = StandardBoards.create(6, 12, List.of(heroA, heroB));
        assertEquals(new Exit(Side.RIGHT, 2), standard.exitOf(Owner.HUMAN).orElseThrow());
        assertEquals(new Exit(Side.LEFT, 4), standard.exitOf(Owner.MACHINE).orElseThrow());
    }

    @Test
    void standardOwnersFollowTheIds() {
        assertEquals(Owner.HUMAN, StandardBoards.ownerFor("A"));
        assertEquals(Owner.MACHINE, StandardBoards.ownerFor("B"));
        assertEquals(Owner.NONE, StandardBoards.ownerFor("C"));
    }
}
