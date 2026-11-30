package hu.nye.rushhour.io;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Exit;
import hu.nye.rushhour.model.InvalidBoardException;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.model.Side;
import hu.nye.rushhour.model.Vehicle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests of {@link LevelParser}.
 */
class LevelParserTest {

    @TempDir
    Path tempDir;

    @Test
    void defaultBoardIsSixByTwelveWithBothHeroes() {
        final Board board = LevelParser.defaultBoard();
        assertEquals(6, board.rows());
        assertEquals(12, board.cols());
        assertEquals(new Exit(Side.RIGHT, 2), board.exitOf(Owner.HUMAN).orElseThrow());
        assertEquals(new Exit(Side.LEFT, 3), board.exitOf(Owner.MACHINE).orElseThrow());
    }

    @Test
    void readsShapeOrientationAndOwner() {
        final Board board = LevelParser.parse("""
                ..C...
                AAC.BB
                .DDD..""");
        assertEquals(3, board.rows());
        assertEquals(6, board.cols());
        assertEquals(new Vehicle("C", new Position(0, 2), 2, Orientation.VERTICAL, Owner.NONE),
                board.vehicle("C").orElseThrow());
        assertEquals(new Vehicle("D", new Position(2, 1), 3, Orientation.HORIZONTAL, Owner.NONE),
                board.vehicle("D").orElseThrow());
        assertEquals(Owner.HUMAN, board.vehicle("A").orElseThrow().owner());
        assertEquals(Owner.MACHINE, board.vehicle("B").orElseThrow().owner());
    }

    @Test
    void ignoresCommentsAndBlankLines() {
        final Board board = LevelParser.parse("""
                # a comment

                DD..
                ....
                """);
        assertEquals(2, board.rows());
        assertEquals(1, board.vehicles().size());
    }

    @Test
    void readsAFile() throws IOException {
        final Path file = tempDir.resolve("level.txt");
        Files.writeString(file, "AA..\n..BB\n");
        assertEquals(2, LevelParser.parse(file).vehicles().size());
    }

    @Test
    void rejectsRowsOfDifferentLength() {
        assertThrows(InvalidBoardException.class, () -> LevelParser.parse("DD..\nDD."));
    }

    @Test
    void rejectsSingleCellVehicle() {
        assertThrows(InvalidBoardException.class, () -> LevelParser.parse("D...\n...."));
    }

    @Test
    void rejectsBentVehicle() {
        assertThrows(InvalidBoardException.class, () -> LevelParser.parse("DD..\nD..."));
    }

    @Test
    void rejectsBrokenVehicle() {
        assertThrows(InvalidBoardException.class, () -> LevelParser.parse("D.D.\n...."));
    }

    @Test
    void rejectsVerticalHero() {
        assertThrows(InvalidBoardException.class, () -> LevelParser.parse("A...\nA..."));
    }

    @Test
    void rejectsEmptyLevel() {
        assertThrows(InvalidBoardException.class, () -> LevelParser.parse("# nothing\n\n"));
    }
}
