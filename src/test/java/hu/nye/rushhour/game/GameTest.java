package hu.nye.rushhour.game;

import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Owner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link Game}: turn order, winning, resigning and draws.
 */
class GameTest {

    /** C can go down one or two cells; both heroes have a clear road to their gates. */
    private static final Board OPEN = LevelParser.parse("""
            ..C...
            ..C...
            AA....
            ....BB""");

    @Test
    void humanMovesFirst() {
        final Game game = new Game(OPEN);
        assertEquals(Owner.HUMAN, game.currentPlayer());
        assertEquals(GameStatus.IN_PROGRESS, game.status());
        assertFalse(game.isOver());
    }

    @Test
    void turnPassesToTheOtherPlayer() {
        final Game game = new Game(OPEN);
        game.play(Move.slide("C", 1));
        assertEquals(Owner.MACHINE, game.currentPlayer());
        game.play(Move.slide("C", -1));
        assertEquals(Owner.HUMAN, game.currentPlayer());
        assertEquals(List.of(Move.slide("C", 1), Move.slide("C", -1)), game.history());
    }

    @Test
    void drivingYourHeroOutWins() {
        final Game game = new Game(OPEN);
        game.play(new Move("A", 6, true));
        assertEquals(GameStatus.HUMAN_WON, game.status());
        assertEquals(Owner.HUMAN, game.status().winner().orElseThrow());
    }

    @Test
    void pushingTheOpponentsHeroOutMakesTheOpponentWin() {
        final Game game = new Game(OPEN);
        game.play(new Move("B", -6, true));
        assertEquals(GameStatus.MACHINE_WON, game.status());
    }

    @Test
    void noMovesAfterTheGameIsOver() {
        final Game game = new Game(OPEN);
        game.play(new Move("A", 6, true));
        assertThrows(IllegalStateException.class, () -> game.play(Move.slide("C", 1)));
        assertThrows(IllegalStateException.class, game::resign);
    }

    @Test
    void illegalMoveIsRejectedAndChangesNothing() {
        final Game game = new Game(OPEN);
        final Board before = game.board();
        assertThrows(IllegalMoveException.class, () -> game.play(Move.slide("C", 3)));
        assertThrows(IllegalMoveException.class, () -> game.play(Move.slide("Z", 1)));
        assertSame(before, game.board());
        assertEquals(Owner.HUMAN, game.currentPlayer());
        assertTrue(game.history().isEmpty());
    }

    @Test
    void resigningGivesTheWinToTheOpponent() {
        final Game game = new Game(OPEN);
        game.resign();
        assertEquals(GameStatus.MACHINE_WON, game.status());
    }

    @Test
    void completelyStuckBoardIsADraw() {
        final Board stuck = LevelParser.parse("""
                AAC..
                ..CBB""");
        final Game game = new Game(stuck);
        assertEquals(GameStatus.DRAW, game.status());
        assertTrue(game.status().winner().isEmpty());
    }

    @Test
    void needsBothHeroCars() {
        final Board onlyA = LevelParser.parse("""
                AA....
                ......""");
        assertThrows(IllegalArgumentException.class, () -> new Game(onlyA));
    }

    @Test
    void historyCannotBeModifiedFromOutside() {
        final Game game = new Game(OPEN);
        assertThrows(UnsupportedOperationException.class, () -> game.history().add(Move.slide("C", 1)));
    }
}
