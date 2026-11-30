package hu.nye.rushhour.game;

import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Position;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link Rules}: move generation and applying moves.
 * The boards are written in the level text format, so each test shows its board.
 */
class RulesTest {

    @Test
    void generatesExactlyTheFreeSlides() {
        final Board board = LevelParser.parse("""
                ..C...
                AAC.BB
                ......""");
        // A is blocked by C on the right and cannot leave on the left (that is not its gate).
        // C can only go down one cell. B can go left one cell before hitting C.
        assertEquals(Set.of(Move.slide("C", 1), Move.slide("B", -1)),
                new HashSet<>(Rules.legalMoves(board)));
    }

    @Test
    void longSlidesAreGeneratedForEveryDistance() {
        final Board board = LevelParser.parse("""
                C.....
                C.....
                ......""");
        // No heroes here, so only C moves: down by one cell is the only room.
        assertEquals(List.of(Move.slide("C", 1)), Rules.legalMoves(board));

        final Board wide = LevelParser.parse("""
                DD....
                ......""");
        assertEquals(Set.of(Move.slide("D", 1), Move.slide("D", 2), Move.slide("D", 3), Move.slide("D", 4)),
                new HashSet<>(Rules.legalMoves(wide)));
    }

    @Test
    void vehiclesCannotJumpOverEachOther() {
        final Board board = LevelParser.parse("""
                DD.EE.
                ......""");
        assertTrue(Rules.isLegal(board, Move.slide("D", 1)));
        assertFalse(Rules.isLegal(board, Move.slide("D", 2)));
        assertFalse(Rules.isLegal(board, Move.slide("D", 4)));
    }

    @Test
    void heroWithAClearPathCanExitThroughItsOwnGate() {
        final Board board = LevelParser.parse("""
                ......
                AA....
                BB....""");
        // A: four free cells to the margin, then its own length of two.
        assertTrue(Rules.legalMoves(board).contains(new Move("A", 6, true)));
        // B is already at its left margin, so it only needs its own length.
        assertTrue(Rules.legalMoves(board).contains(new Move("B", -2, true)));
    }

    @Test
    void heroCannotExitThroughTheWrongMargin() {
        final Board board = LevelParser.parse("""
                ....AA
                BB....""");
        // A touches the right margin, which is its gate: it may exit.
        assertTrue(Rules.legalMoves(board).stream().anyMatch(m -> m.exit() && m.vehicleId().equals("A")));
        // B touches the left margin: it may exit. Moving right to the other margin gives no exit.
        assertFalse(Rules.legalMoves(board).stream()
                .anyMatch(m -> m.exit() && m.vehicleId().equals("B") && m.distance() > 0));
    }

    @Test
    void blockedHeroCannotExit() {
        final Board board = LevelParser.parse("""
                ...C..
                AA.C..
                ......""");
        assertFalse(Rules.legalMoves(board).stream().anyMatch(Move::exit));
    }

    @Test
    void obstacleNeverLeavesTheGrid() {
        final Board board = LevelParser.parse("""
                ....DD
                ......""");
        assertFalse(Rules.legalMoves(board).stream().anyMatch(Move::exit));
    }

    @Test
    void applyMovesTheVehicleAndKeepsTheOriginalBoard() {
        final Board board = LevelParser.parse("""
                DD....
                ......""");
        final Board after = Rules.apply(board, Move.slide("D", 3));
        assertEquals(new Position(0, 3), after.vehicle("D").orElseThrow().anchor());
        assertEquals(new Position(0, 0), board.vehicle("D").orElseThrow().anchor());
    }

    @Test
    void applyExitRemovesTheHeroCar() {
        final Board board = LevelParser.parse("""
                ....AA
                BB....""");
        final Board after = Rules.apply(board, new Move("A", 2, true));
        assertTrue(after.heroOf(Owner.HUMAN).isEmpty());
        assertTrue(after.heroOf(Owner.MACHINE).isPresent());
    }

    @Test
    void applyRejectsIllegalMove() {
        final Board board = LevelParser.parse("""
                DD.EE.
                ......""");
        assertThrows(IllegalMoveException.class, () -> Rules.apply(board, Move.slide("D", 2)));
        assertThrows(IllegalMoveException.class, () -> Rules.apply(board, Move.slide("Z", 1)));
    }

    @Test
    void everyLegalMoveLeadsToADifferentBoard() {
        final Board board = LevelParser.defaultBoard();
        final List<Move> moves = Rules.legalMoves(board);
        final Set<String> states = new HashSet<>();
        for (final Move move : moves) {
            states.add(Rules.apply(board, move).vehicles().toString());
        }
        assertEquals(moves.size(), states.size());
    }

    @Test
    void moveNotation() {
        assertEquals("F -2", Move.slide("F", -2).notation());
        assertEquals("E +1", Move.slide("E", 1).notation());
        assertEquals("A out", new Move("A", 6, true).notation());
        assertThrows(IllegalArgumentException.class, () -> Move.slide("F", 0));
    }
}
