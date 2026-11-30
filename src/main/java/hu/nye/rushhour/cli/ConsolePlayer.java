package hu.nye.rushhour.cli;

import hu.nye.rushhour.game.Move;
import hu.nye.rushhour.game.Player;
import hu.nye.rushhour.model.Board;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The human player: reads moves typed on the console.
 * <p>
 * A move is typed as a vehicle identifier followed by a signed distance, for
 * example {@code F -2} (two cells up or left) or {@code E +1} (one cell down or
 * right), or as {@code A out} to drive a hero car out of the grid. The typed
 * move is only accepted if it is one of the legal moves, so an illegal move can
 * never reach the game.
 *
 * @author Denizhan
 */
public final class ConsolePlayer implements Player {

    /** Where the moves are read from. */
    private final BufferedReader in;

    /** Where prompts and messages are written to. */
    private final PrintStream out;

    /**
     * Creates a console player.
     *
     * @param in  the input to read moves from, shared with the rest of the interface
     * @param out the output to write prompts to
     */
    public ConsolePlayer(final BufferedReader in, final PrintStream out) {
        this.in = Objects.requireNonNull(in, "in must not be null");
        this.out = Objects.requireNonNull(out, "out must not be null");
    }

    /**
     * Asks the user for a move until a legal one is typed.
     *
     * @param board      the current board
     * @param legalMoves every legal move on that board
     * @return the chosen move, or an empty optional if the user resigns or the input ends
     * @throws UncheckedIOException if reading the input fails
     */
    @Override
    public Optional<Move> chooseMove(final Board board, final List<Move> legalMoves) {
        while (true) {
            out.print("Your move (e.g. 'F -2', 'A out', 'moves', 'resign')> ");
            final String line = readLine();
            if (line == null) {
                return Optional.empty();
            }
            final String input = line.strip();
            if (input.equalsIgnoreCase("resign")) {
                return Optional.empty();
            }
            if (input.equalsIgnoreCase("moves")) {
                out.println(describe(legalMoves));
                continue;
            }
            final Optional<Move> move = parse(input, legalMoves);
            if (move.isPresent()) {
                return move;
            }
            out.println("That is not a legal move. Type 'moves' to see all legal moves.");
        }
    }

    /**
     * Matches the typed text against the legal moves.
     *
     * @param input      the typed text, for example {@code F -2}
     * @param legalMoves the legal moves
     * @return the matching legal move, or an empty optional if nothing matches
     */
    static Optional<Move> parse(final String input, final List<Move> legalMoves) {
        final String[] parts = input.strip().split("\\s+");
        if (parts.length != 2) {
            return Optional.empty();
        }
        final String id = parts[0].toUpperCase(Locale.ROOT);
        if (parts[1].equalsIgnoreCase("out")) {
            return legalMoves.stream()
                    .filter(move -> move.exit() && move.vehicleId().equalsIgnoreCase(id))
                    .findFirst();
        }
        final int distance;
        try {
            distance = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        return legalMoves.stream()
                .filter(move -> !move.exit()
                        && move.vehicleId().equalsIgnoreCase(id)
                        && move.distance() == distance)
                .findFirst();
    }

    /**
     * Lists the legal moves grouped by vehicle, one vehicle per line.
     *
     * @param legalMoves the legal moves
     * @return a readable listing
     */
    private static String describe(final List<Move> legalMoves) {
        return legalMoves.stream()
                .collect(Collectors.groupingBy(Move::vehicleId, TreeMap::new,
                        Collectors.mapping(Move::notation, Collectors.joining(", "))))
                .values().stream()
                .collect(Collectors.joining("\n  ", "  ", ""));
    }

    /**
     * Reads one line of input.
     *
     * @return the line, or {@code null} at the end of the input
     * @throws UncheckedIOException if reading fails
     */
    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
