package hu.nye.rushhour.cli;

import hu.nye.rushhour.game.Game;
import hu.nye.rushhour.game.GameListener;
import hu.nye.rushhour.game.GameRunner;
import hu.nye.rushhour.game.GameStatus;
import hu.nye.rushhour.game.Move;
import hu.nye.rushhour.game.RandomMachinePlayer;
import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.model.StandardBoards;
import hu.nye.rushhour.model.Vehicle;
import hu.nye.rushhour.persistence.BoardRepository;
import hu.nye.rushhour.persistence.PersistenceException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * The command line interface: the board editor and the entry point to a game.
 * <p>
 * The user always works on one "current board". The editor commands change it,
 * the database commands save and load it, and {@code play} starts a game on it.
 * Because boards are immutable, playing a game never changes the current board,
 * so the same layout can be played again right away.
 *
 * @author Denizhan
 */
public final class CommandLineApp {

    /** The list of commands shown by {@code help}. */
    private static final String HELP = """
            Board editor
              show                          print the current board
              new <rows> <cols>             start an empty board, e.g. 'new 6 12'
              add <id> <cell> <len> <h|v>   place a vehicle, e.g. 'add F f3 2 v'
                                            id A = your hero car, B = the machine's (both must be h)
              remove <id>                   take a vehicle off the board
              default                       go back to the built-in board
              file <path>                   load a level from a .txt file
            Database
              save <name>                   save the current board
              load <name>                   load a saved board
              list                          list the saved boards
              delete <name>                 delete a saved board
            Game
              play                          play against the machine on the current board
            Other
              help                          show this list
              quit                          leave the program
            Moves during a game: '<id> +n' slides right/down, '<id> -n' slides left/up,
            'A out' drives your hero car out through the '>' gate. The machine's car B leaves
            through the '<' gate on the left.""";

    /** Where the commands are read from. */
    private final BufferedReader in;

    /** Where the output goes. */
    private final PrintStream out;

    /** Where boards are saved. */
    private final BoardRepository repository;

    /** Source of the machine opponent's random choices. */
    private final Random random;

    /** The board the user is working on. */
    private Board board;

    /**
     * Creates the interface.
     *
     * @param in           the input to read commands from
     * @param out          the output to write to
     * @param repository   where boards are saved
     * @param random       randomness for the machine opponent
     * @param initialBoard the board to start with
     */
    public CommandLineApp(final BufferedReader in,
                          final PrintStream out,
                          final BoardRepository repository,
                          final Random random,
                          final Board initialBoard) {
        this.in = Objects.requireNonNull(in, "in must not be null");
        this.out = Objects.requireNonNull(out, "out must not be null");
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.random = Objects.requireNonNull(random, "random must not be null");
        this.board = Objects.requireNonNull(initialBoard, "initialBoard must not be null");
    }

    /**
     * Returns the board the user is currently working on.
     *
     * @return the current board
     */
    public Board board() {
        return board;
    }

    /**
     * Runs the command loop until the user quits or the input ends.
     *
     * @throws IOException if reading the input fails
     */
    public void run() throws IOException {
        out.println("Two-player Rush Hour. Type 'help' for the list of commands.");
        out.print(BoardRenderer.render(board));
        while (true) {
            out.print("> ");
            final String line = in.readLine();
            if (line == null || line.strip().equalsIgnoreCase("quit")) {
                out.println("Bye!");
                return;
            }
            if (!line.isBlank()) {
                execute(line.strip().split("\\s+"));
            }
        }
    }

    /**
     * Executes one command and reports any problem to the user instead of
     * crashing.
     *
     * @param words the command split into words
     */
    void execute(final String[] words) {
        try {
            dispatch(words);
        } catch (IllegalArgumentException | PersistenceException e) {
            // IllegalArgumentException also covers InvalidBoardException, its subclass.
            out.println("Error: " + e.getMessage());
        } catch (IOException e) {
            out.println("Error: could not read the file: " + e.getMessage());
        }
    }

    /**
     * Chooses the action belonging to the command word.
     *
     * @param words the command split into words
     * @throws IOException if a level file cannot be read
     */
    private void dispatch(final String[] words) throws IOException {
        switch (words[0].toLowerCase(Locale.ROOT)) {
            case "help" -> out.println(HELP);
            case "show" -> out.print(BoardRenderer.render(board));
            case "new" -> {
                requireArguments(words, 2, "new <rows> <cols>");
                replaceBoard(StandardBoards.create(number(words[1]), number(words[2]), List.of()));
            }
            case "add" -> {
                requireArguments(words, 4, "add <id> <cell> <len> <h|v>");
                addVehicle(words[1], words[2], words[3], words[4]);
            }
            case "remove" -> {
                requireArguments(words, 1, "remove <id>");
                removeVehicle(words[1]);
            }
            case "default" -> replaceBoard(LevelParser.defaultBoard());
            case "file" -> {
                requireArguments(words, 1, "file <path>");
                replaceBoard(LevelParser.parse(Path.of(words[1])));
            }
            case "save" -> {
                requireArguments(words, 1, "save <name>");
                repository.save(words[1], board);
                out.println("Saved as '" + words[1] + "'.");
            }
            case "load" -> {
                requireArguments(words, 1, "load <name>");
                final Optional<Board> loaded = repository.load(words[1]);
                if (loaded.isPresent()) {
                    replaceBoard(loaded.get());
                } else {
                    out.println("There is no saved board called '" + words[1] + "'.");
                }
            }
            case "list" -> {
                final List<String> names = repository.listNames();
                out.println(names.isEmpty() ? "No saved boards yet." : "Saved boards: " + String.join(", ", names));
            }
            case "delete" -> {
                requireArguments(words, 1, "delete <name>");
                out.println(repository.delete(words[1])
                        ? "Deleted '" + words[1] + "'."
                        : "There is no saved board called '" + words[1] + "'.");
            }
            case "play" -> play();
            default -> out.println("Unknown command '" + words[0] + "'. Type 'help' for the list.");
        }
    }

    /**
     * Places a vehicle, or moves it if a vehicle with this identifier already exists.
     *
     * @param id          one character identifier
     * @param cell        the topmost or leftmost cell, e.g. {@code c3}
     * @param length      the length as typed
     * @param orientation {@code h} or {@code v}
     */
    private void addVehicle(final String id, final String cell, final String length, final String orientation) {
        if (id.length() != 1 || id.charAt(0) == LevelParser.EMPTY) {
            throw new IllegalArgumentException("A vehicle id must be a single character other than '.'.");
        }
        final String vehicleId = id.toUpperCase(Locale.ROOT);
        final Position anchor = Coordinates.parse(cell)
                .orElseThrow(() -> new IllegalArgumentException("'" + cell + "' is not a cell name like c3."));
        final Orientation axis = switch (orientation.toLowerCase(Locale.ROOT)) {
            case "h" -> Orientation.HORIZONTAL;
            case "v" -> Orientation.VERTICAL;
            default -> throw new IllegalArgumentException("Orientation must be 'h' or 'v'.");
        };
        final Owner owner = StandardBoards.ownerFor(vehicleId);
        final Vehicle vehicle = new Vehicle(vehicleId, anchor, number(length), axis, owner);

        final List<Vehicle> vehicles = new ArrayList<>(board.vehicles());
        vehicles.removeIf(existing -> existing.id().equals(vehicleId));
        vehicles.add(vehicle);
        // Rebuilt through the factory, so the gates follow a hero car that was moved to another row.
        replaceBoard(StandardBoards.create(board.rows(), board.cols(), vehicles));
    }

    /**
     * Removes a vehicle from the current board.
     *
     * @param id the identifier of the vehicle
     */
    private void removeVehicle(final String id) {
        final String vehicleId = id.toUpperCase(Locale.ROOT);
        if (board.vehicle(vehicleId).isEmpty()) {
            throw new IllegalArgumentException("There is no vehicle '" + vehicleId + "'.");
        }
        final List<Vehicle> vehicles = new ArrayList<>(board.vehicles());
        vehicles.removeIf(existing -> existing.id().equals(vehicleId));
        replaceBoard(StandardBoards.create(board.rows(), board.cols(), vehicles));
    }

    /**
     * Makes the given board the current one and shows it.
     *
     * @param next the new current board
     */
    private void replaceBoard(final Board next) {
        board = next;
        out.print(BoardRenderer.render(board));
    }

    /**
     * Plays one game on the current board.
     */
    private void play() {
        final Game game = new Game(board);
        if (game.isOver()) {
            out.println("Nobody can move on this board, so the game is a draw.");
            return;
        }
        out.println("You are A and leave on the right (>). The machine is B and leaves on the left (<).");
        final GameRunner runner = new GameRunner(
                new ConsolePlayer(in, out),
                new RandomMachinePlayer(random),
                new ConsoleListener());
        runner.run(game);
    }

    /**
     * Checks that a command got enough arguments.
     *
     * @param words    the command split into words
     * @param required the number of arguments after the command word
     * @param usage    how the command should be typed
     * @throws IllegalArgumentException if arguments are missing
     */
    private static void requireArguments(final String[] words, final int required, final String usage) {
        if (words.length < required + 1) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
    }

    /**
     * Reads a whole number typed by the user.
     *
     * @param text the typed text
     * @return the number
     * @throws IllegalArgumentException if the text is not a whole number
     */
    private static int number(final String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + text + "' is not a whole number.");
        }
    }

    /**
     * Prints the game events on the console.
     */
    private final class ConsoleListener implements GameListener {


        /** Number of moves played so far in this match. */
        private int moveCount;

        /** Creates the listener; it writes to the output of the enclosing app. */
        ConsoleListener() {
        }

        /**
         * Prints who moved and the new board.
         *
         * @param player the player who moved
         * @param move   the move
         * @param after  the board after the move
         */
        @Override
        public void onMove(final Owner player, final Move move, final Board after) {
            moveCount++;
            out.println("Turn " + moveCount + ": "
                    + (player == Owner.HUMAN ? "You played " : "Machine played ") + move.notation());
            out.print(BoardRenderer.render(after));
        }

        /**
         * Prints the result.
         *
         * @param result the final status
         */
        @Override
        public void onGameOver(final GameStatus result) {
            out.println(switch (result) {
                case HUMAN_WON -> "You won!";
                case MACHINE_WON -> "The machine won.";
                case DRAW -> "Draw: nobody can move.";
                case IN_PROGRESS -> "The game was interrupted.";
            });

            out.println("Moves played: " + moveCount);
        }
    }
}
