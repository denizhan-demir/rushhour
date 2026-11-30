package hu.nye.rushhour.persistence;

import hu.nye.rushhour.io.LevelParser;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Owner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link JdbcBoardRepository} against a real SQLite database file in a
 * temporary folder, so every test starts with an empty database.
 */
class JdbcBoardRepositoryTest {

    @TempDir
    Path tempDir;

    private BoardRepository repository;

    @BeforeEach
    void setUp() {
        repository = new JdbcBoardRepository("jdbc:sqlite:" + tempDir.resolve("test.db"));
    }

    @Test
    void savedBoardComesBackTheSame() {
        final Board board = LevelParser.defaultBoard();
        repository.save("default", board);
        final Board loaded = repository.load("default").orElseThrow();
        assertEquals(board.rows(), loaded.rows());
        assertEquals(board.cols(), loaded.cols());
        assertEquals(Set.copyOf(board.vehicles()), Set.copyOf(loaded.vehicles()));
        assertEquals(board.exitOf(Owner.HUMAN), loaded.exitOf(Owner.HUMAN));
        assertEquals(board.exitOf(Owner.MACHINE), loaded.exitOf(Owner.MACHINE));
    }

    @Test
    void savingUnderTheSameNameReplacesTheBoard() {
        repository.save("mine", LevelParser.defaultBoard());
        final Board small = LevelParser.parse("AA..\n..BB");
        repository.save("mine", small);
        final Board loaded = repository.load("mine").orElseThrow();
        assertEquals(2, loaded.rows());
        assertEquals(2, loaded.vehicles().size());
    }

    @Test
    void unknownNameLoadsNothing() {
        assertTrue(repository.load("missing").isEmpty());
    }

    @Test
    void listsNamesAlphabetically() {
        repository.save("zeta", LevelParser.defaultBoard());
        repository.save("alpha", LevelParser.defaultBoard());
        assertEquals(List.of("alpha", "zeta"), repository.listNames());
    }

    @Test
    void deletesABoard() {
        repository.save("mine", LevelParser.defaultBoard());
        assertTrue(repository.delete("mine"));
        assertFalse(repository.delete("mine"));
        assertTrue(repository.load("mine").isEmpty());
        assertTrue(repository.listNames().isEmpty());
    }

    @Test
    void namesWithQuotesAreStoredSafely() {
        final String tricky = "it's'; DROP TABLE board; --";
        repository.save(tricky, LevelParser.defaultBoard());
        assertTrue(repository.load(tricky).isPresent());
        assertEquals(List.of(tricky), repository.listNames());
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> repository.save(" ", LevelParser.defaultBoard()));
    }
}
