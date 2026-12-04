package hu.nye.rushhour.cli;

import hu.nye.rushhour.game.Move;
import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.persistence.BoardRepository;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the command line layer: cell names, typed moves and editor commands.
 * The database is replaced by an in-memory map, which is possible because the
 * interface only depends on {@link BoardRepository}.
 */
class CommandLineTest {

    /** A repository that keeps boards in a map instead of a database. */
    private static final class InMemoryRepository implements BoardRepository {
        private final Map<String, Board> boards = new TreeMap<>();

        @Override
        public void save(final String name, final Board board) {
            boards.put(name, board);
        }

        @Override
        public Optional<Board> load(final String name) {
            return Optional.ofNullable(boards.get(name));
        }

        @Override
        public List<String> listNames() {
            return new ArrayList<>(boards.keySet());
        }

        @Override
        public boolean delete(final String name) {
            return boards.remove(name) != null;
        }
    }

    private final ByteArrayOutputStream output = new ByteArrayOutputStream();

    /** Runs the program on the given typed lines and returns the final app. */
    private CommandLineApp run(final String... lines) throws IOException {
        final BufferedReader in = new BufferedReader(new StringReader(String.join("\n", lines)));
        final PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);
        final CommandLineApp app = new CommandLineApp(in, out, new InMemoryRepository(), new Random(3),
                LevelParser.defaultBoard());
        app.run();
        return app;
    }

    private String printed() {
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void parsesCellNames() {
        assertEquals(Optional.of(new Position(2, 2)), Coordinates.parse("c3"));
        assertEquals(Optional.of(new Position(5, 11)), Coordinates.parse("L6"));
        assertTrue(Coordinates.parse("3c").isEmpty());
        assertTrue(Coordinates.parse("c0").isEmpty());
        assertTrue(Coordinates.parse("c").isEmpty());
        assertTrue(Coordinates.parse(null).isEmpty());
        assertEquals("c3", Coordinates.format(new Position(2, 2)));
    }

    @Test
    void matchesTypedMovesAgainstLegalOnes() {
        final List<Move> legal = List.of(Move.slide("F", -2), Move.slide("E", 1), new Move("A", 6, true));
        assertEquals(Optional.of(Move.slide("F", -2)), ConsolePlayer.parse("F -2", legal));
        assertEquals(Optional.of(Move.slide("F", -2)), ConsolePlayer.parse("  f   -2 ", legal));
        assertEquals(Optional.of(Move.slide("E", 1)), ConsolePlayer.parse("E +1", legal));
        assertEquals(Optional.of(new Move("A", 6, true)), ConsolePlayer.parse("a out", legal));
        assertTrue(ConsolePlayer.parse("F -3", legal).isEmpty());
        assertTrue(ConsolePlayer.parse("F", legal).isEmpty());
        assertTrue(ConsolePlayer.parse("F two", legal).isEmpty());
        assertTrue(ConsolePlayer.parse("E out", legal).isEmpty());
    }

    @Test
    void consolePlayerKeepsAskingUntilTheMoveIsLegal() {
        final BufferedReader in = new BufferedReader(new StringReader("nonsense\nmoves\nE +1\n"));
        final PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);
        final List<Move> legal = List.of(Move.slide("E", 1));
        assertEquals(Optional.of(Move.slide("E", 1)),
                new ConsolePlayer(in, out).chooseMove(LevelParser.defaultBoard(), legal));
        assertTrue(printed().contains("not a legal move"));
    }

    @Test
    void consolePlayerResigns() {
        final PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);
        assertTrue(new ConsolePlayer(new BufferedReader(new StringReader("resign\n")), out)
                .chooseMove(LevelParser.defaultBoard(), List.of()).isEmpty());
        assertTrue(new ConsolePlayer(new BufferedReader(new StringReader("")), out)
                .chooseMove(LevelParser.defaultBoard(), List.of()).isEmpty());
    }

    @Test
    void editorBuildsABoard() throws IOException {
        final CommandLineApp app = run("new 4 8", "add A a2 2 h", "add B g3 2 h", "add x d1 3 v", "quit");
        final Board board = app.board();
        assertEquals(4, board.rows());
        assertEquals(8, board.cols());
        assertEquals(Orientation.VERTICAL, board.vehicle("X").orElseThrow().orientation());
        assertEquals(Owner.HUMAN, board.vehicle("A").orElseThrow().owner());
        assertEquals(2, board.exitOf(Owner.MACHINE).orElseThrow().line());
    }

    @Test
    void movingAHeroInTheEditorMovesItsGate() throws IOException {
        final CommandLineApp app = run("add A a6 2 h", "quit");
        assertEquals(5, app.board().exitOf(Owner.HUMAN).orElseThrow().line());
    }

    @Test
    void editorReportsMistakesWithoutChangingTheBoard() throws IOException {
        final CommandLineApp app = run("add Q a1 3 h","add Z zz 2 h", "add Z a1 2 x", "remove Q", "frobnicate",
                "quit");
        assertEquals(LevelParser.defaultBoard().vehicles().size(), app.board().vehicles().size());
        assertTrue(printed().contains("overlap"));
        assertTrue(printed().contains("not a cell name"));
        assertTrue(printed().contains("Orientation must be"));
        assertTrue(printed().contains("There is no vehicle 'Q'"));
        assertTrue(printed().contains("Unknown command"));
    }

    @Test
    void savesAndLoadsThroughTheRepository() throws IOException {
        final CommandLineApp app = run("new 3 6", "add A a2 2 h", "save small", "default", "list", "load small",
                "quit");
        assertEquals(3, app.board().rows());
        assertTrue(printed().contains("Saved boards: small"));
    }

    @Test
    void playsAGameToTheEnd() throws IOException {
        run("new 3 6", "add A a2 2 h", "add B e3 2 h", "play", "A out", "quit");
        assertTrue(printed().contains("You won!"));
        assertTrue(printed().contains("Turn 1: You played A out"));
        assertTrue(printed().contains("Moves played: 1"));
    }
}
