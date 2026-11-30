package hu.nye.rushhour.game;

import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Owner;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of the machine opponent and of {@link GameRunner}.
 */
class PlayersTest {

    /** C can go down one or two cells; both heroes have a clear road to their gates. */
    private static final Board OPEN = LevelParser.parse("""
            ..C...
            ..C...
            AA....
            ....BB""");

    /** A player that plays a fixed list of moves, then resigns. */
    private static Player scripted(final Move... moves) {
        final Deque<Move> queue = new ArrayDeque<>(List.of(moves));
        return (board, legal) -> Optional.ofNullable(queue.poll());
    }

    /** A listener that remembers what it was told. */
    private static final class Recorder implements GameListener {
        private final List<String> events = new ArrayList<>();

        @Override
        public void onMove(final Owner player, final Move move, final Board after) {
            events.add(player + " " + move.notation());
        }

        @Override
        public void onGameOver(final GameStatus result) {
            events.add("over " + result);
        }
    }

    @Test
    void machineAlwaysPicksALegalMove() {
        final RandomMachinePlayer machine = new RandomMachinePlayer(new Random(42));
        final List<Move> legal = Rules.legalMoves(OPEN);
        for (int i = 0; i < 200; i++) {
            assertTrue(legal.contains(machine.chooseMove(OPEN, legal).orElseThrow()));
        }
    }

    @Test
    void machineUsesTheRandomIndex() {
        final Random lastIndex = new Random() {
            private static final long serialVersionUID = 1L;

            @Override
            public int nextInt(final int bound) {
                return bound - 1;
            }
        };
        final List<Move> legal = Rules.legalMoves(OPEN);
        assertEquals(legal.get(legal.size() - 1),
                new RandomMachinePlayer(lastIndex).chooseMove(OPEN, legal).orElseThrow());
    }

    @Test
    void machineChoosesRoughlyUniformly() {
        final RandomMachinePlayer machine = new RandomMachinePlayer(new Random(7));
        final List<Move> legal = Rules.legalMoves(OPEN);
        final Map<Move, Integer> counts = new HashMap<>();
        final int draws = 1000 * legal.size();
        for (int i = 0; i < draws; i++) {
            counts.merge(machine.chooseMove(OPEN, legal).orElseThrow(), 1, Integer::sum);
        }
        assertEquals(legal.size(), counts.size());
        for (final int count : counts.values()) {
            assertTrue(count > 850 && count < 1150, "count was " + count);
        }
    }

    @Test
    void machineResignsWithoutMoves() {
        assertTrue(new RandomMachinePlayer(new Random()).chooseMove(OPEN, List.of()).isEmpty());
    }

    @Test
    void runnerAlternatesPlayersAndReportsEveryMove() {
        final Recorder recorder = new Recorder();
        final GameRunner runner = new GameRunner(
                scripted(Move.slide("C", 1), new Move("A", 6, true)),
                scripted(Move.slide("C", -1)),
                recorder);
        final GameStatus result = runner.run(new Game(OPEN));
        assertEquals(GameStatus.HUMAN_WON, result);
        assertEquals(List.of("HUMAN C +1", "MACHINE C -1", "HUMAN A out", "over HUMAN_WON"), recorder.events);
    }

    @Test
    void playerWithoutAMoveResigns() {
        final Recorder recorder = new Recorder();
        final GameStatus result = new GameRunner(scripted(), scripted(), recorder).run(new Game(OPEN));
        assertEquals(GameStatus.MACHINE_WON, result);
        assertEquals(List.of("over MACHINE_WON"), recorder.events);
    }

    @Test
    void twoRandomPlayersFinishTheGame() {
        final Recorder recorder = new Recorder();
        final GameStatus result = new GameRunner(
                new RandomMachinePlayer(new Random(1)),
                new RandomMachinePlayer(new Random(2)),
                recorder).run(new Game(LevelParser.defaultBoard()));
        assertTrue(result.isOver());
        assertTrue(recorder.events.get(recorder.events.size() - 1).startsWith("over"));
    }
}
