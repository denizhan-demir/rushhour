package hu.nye.rushhour;

import hu.nye.rushhour.cli.CommandLineApp;
import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.InvalidBoardException;
import hu.nye.rushhour.persistence.JdbcBoardRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Entry point of the program. It wires the parts together and starts the
 * command line interface.
 * <p>
 * Usage: {@code java -jar rushhour.jar [level-file.txt]}. Without an argument, or
 * if the file cannot be used, the built-in default board is loaded.
 *
 * @author Denizhan
 */
public final class Main {

    /** The SQLite database file next to where the program is started. */
    private static final String DATABASE_URL = "jdbc:sqlite:rushhour.db";

    /** The file the game log is written to. */
    private static final Path LOG_FILE = Path.of("logs", "rushhour.log");

    /** Entry point class, not meant to be instantiated. */
    private Main() {
    }

    /**
     * Starts the program.
     *
     * @param args an optional path of a level file
     * @throws IOException if the console cannot be read
     */
    public static void main(final String[] args) throws IOException {
        configureLogging();
        final Board initial = initialBoard(args);
        final BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new CommandLineApp(in, System.out, new JdbcBoardRepository(DATABASE_URL), new Random(), initial).run();
    }

    /**
     * Loads the level file given on the command line, or the default board.
     *
     * @param args the command line arguments
     * @return the board to start with
     */
    private static Board initialBoard(final String[] args) {
        if (args.length == 0) {
            return LevelParser.defaultBoard();
        }
        try {
            return LevelParser.parse(Path.of(args[0]));
        } catch (IOException | InvalidBoardException e) {
            System.out.println("Could not use level file '" + args[0] + "' (" + e.getMessage()
                    + "). Starting with the default board.");
            return LevelParser.defaultBoard();
        }
    }

    /**
     * Sends INFO and above to {@code logs/rushhour.log} and keeps only warnings
     * on the console, so the log does not clutter the game screen.
     *
     * @throws IOException if the log file cannot be created
     */
    private static void configureLogging() throws IOException {
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");
        Files.createDirectories(LOG_FILE.getParent());
        final Logger root = Logger.getLogger("");
        for (final Handler handler : root.getHandlers()) {
            handler.setLevel(Level.WARNING);
        }
        final FileHandler file = new FileHandler(LOG_FILE.toString(), true);
        file.setFormatter(new SimpleFormatter());
        file.setLevel(Level.INFO);
        root.addHandler(file);
    }
}
