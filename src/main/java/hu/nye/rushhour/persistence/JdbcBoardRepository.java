package hu.nye.rushhour.persistence;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Owner;
import hu.nye.rushhour.model.Position;
import hu.nye.rushhour.model.StandardBoards;
import hu.nye.rushhour.model.Vehicle;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Stores boards in a relational database through JDBC.
 * <p>
 * The schema has two tables: {@code board} holds one row per saved board with
 * its size, and {@code vehicle} holds one row per vehicle, pointing back to its
 * board with a foreign key. The exit gates are not stored, because they follow
 * from the hero cars (see {@link StandardBoards}).
 * <p>
 * Every statement uses {@link PreparedStatement} with {@code ?} placeholders, so
 * a board name typed by the user can never be executed as SQL (no SQL
 * injection). Saving runs in one transaction, so a failure half way never leaves
 * a board with only some of its vehicles.
 * <p>
 * The program uses an SQLite file ({@code jdbc:sqlite:rushhour.db}), which needs
 * no database server, but any JDBC URL works the same way.
 *
 * @author Denizhan
 */
public final class JdbcBoardRepository implements BoardRepository {

    /** Logger of the database operations. */
    private static final Logger LOGGER = Logger.getLogger(JdbcBoardRepository.class.getName());

    /** Creates the board table if it does not exist yet. */
    private static final String CREATE_BOARD_TABLE = """
            CREATE TABLE IF NOT EXISTS board (
                name      TEXT    PRIMARY KEY,
                row_count INTEGER NOT NULL,
                col_count INTEGER NOT NULL,
                saved_at  TEXT    NOT NULL
            )""";

    /** Creates the vehicle table if it does not exist yet. */
    private static final String CREATE_VEHICLE_TABLE = """
            CREATE TABLE IF NOT EXISTS vehicle (
                board_name  TEXT    NOT NULL REFERENCES board(name),
                id          TEXT    NOT NULL,
                row_index   INTEGER NOT NULL,
                col_index   INTEGER NOT NULL,
                length      INTEGER NOT NULL,
                orientation TEXT    NOT NULL,
                owner       TEXT    NOT NULL,
                PRIMARY KEY (board_name, id)
            )""";

    /** The JDBC connection URL. */
    private final String url;

    /**
     * Creates the repository and makes sure the tables exist.
     *
     * @param url the JDBC URL of the database, for example {@code jdbc:sqlite:rushhour.db}
     * @throws PersistenceException if the database cannot be reached or prepared
     */
    public JdbcBoardRepository(final String url) {
        this.url = Objects.requireNonNull(url, "url must not be null");
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(CREATE_BOARD_TABLE);
            statement.execute(CREATE_VEHICLE_TABLE);
        } catch (SQLException e) {
            throw new PersistenceException("Could not prepare the database at " + url, e);
        }
    }

    /**
     * Opens a new connection to the database.
     *
     * @return an open connection, to be closed by the caller
     * @throws SQLException if the connection fails
     */
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void save(final String name, final Board board) {
        requireName(name);
        Objects.requireNonNull(board, "board must not be null");
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                deleteRows(connection, name);
                try (PreparedStatement insertBoard = connection.prepareStatement(
                        "INSERT INTO board (name, row_count, col_count, saved_at) VALUES (?, ?, ?, ?)")) {
                    insertBoard.setString(1, name);
                    insertBoard.setInt(2, board.rows());
                    insertBoard.setInt(3, board.cols());
                    insertBoard.setString(4, Instant.now().toString());
                    insertBoard.executeUpdate();
                }
                try (PreparedStatement insertVehicle = connection.prepareStatement(
                        "INSERT INTO vehicle (board_name, id, row_index, col_index, length, orientation, owner)"
                                + " VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    for (final Vehicle vehicle : board.vehicles()) {
                        insertVehicle.setString(1, name);
                        insertVehicle.setString(2, vehicle.id());
                        insertVehicle.setInt(3, vehicle.anchor().row());
                        insertVehicle.setInt(4, vehicle.anchor().col());
                        insertVehicle.setInt(5, vehicle.length());
                        insertVehicle.setString(6, vehicle.orientation().name());
                        insertVehicle.setString(7, vehicle.owner().name());
                        insertVehicle.addBatch();
                    }
                    insertVehicle.executeBatch();
                }
                connection.commit();
                LOGGER.info(() -> "Saved board '" + name + "' (" + board + ")");
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not save board '" + name + "'", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Board> load(final String name) {
        requireName(name);
        try (Connection connection = connect()) {
            final int rows;
            final int cols;
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT row_count, col_count FROM board WHERE name = ?")) {
                query.setString(1, name);
                try (ResultSet result = query.executeQuery()) {
                    if (!result.next()) {
                        return Optional.empty();
                    }
                    rows = result.getInt("row_count");
                    cols = result.getInt("col_count");
                }
            }
            final List<Vehicle> vehicles = new ArrayList<>();
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id, row_index, col_index, length, orientation, owner"
                            + " FROM vehicle WHERE board_name = ? ORDER BY id")) {
                query.setString(1, name);
                try (ResultSet result = query.executeQuery()) {
                    while (result.next()) {
                        vehicles.add(new Vehicle(
                                result.getString("id"),
                                new Position(result.getInt("row_index"), result.getInt("col_index")),
                                result.getInt("length"),
                                Orientation.valueOf(result.getString("orientation")),
                                Owner.valueOf(result.getString("owner"))));
                    }
                }
            }
            LOGGER.info(() -> "Loaded board '" + name + "'");
            return Optional.of(StandardBoards.create(rows, cols, vehicles));
        } catch (SQLException e) {
            throw new PersistenceException("Could not load board '" + name + "'", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<String> listNames() {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT name FROM board ORDER BY name")) {
            final List<String> names = new ArrayList<>();
            while (result.next()) {
                names.add(result.getString("name"));
            }
            return names;
        } catch (SQLException e) {
            throw new PersistenceException("Could not list the saved boards", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean delete(final String name) {
        requireName(name);
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                final boolean deleted = deleteRows(connection, name);
                connection.commit();
                return deleted;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not delete board '" + name + "'", e);
        }
    }

    /**
     * Removes a board and its vehicles inside the caller's transaction.
     * The vehicles go first, because they refer to the board.
     *
     * @param connection an open connection with auto commit switched off
     * @param name       the name of the board
     * @return {@code true} if a board row was removed
     * @throws SQLException if a statement fails
     */
    private static boolean deleteRows(final Connection connection, final String name) throws SQLException {
        try (PreparedStatement vehicles = connection.prepareStatement("DELETE FROM vehicle WHERE board_name = ?");
             PreparedStatement board = connection.prepareStatement("DELETE FROM board WHERE name = ?")) {
            vehicles.setString(1, name);
            vehicles.executeUpdate();
            board.setString(1, name);
            return board.executeUpdate() > 0;
        }
    }

    /**
     * Checks that a board name is usable.
     *
     * @param name the name to check
     * @throws IllegalArgumentException if the name is {@code null} or blank
     */
    private static void requireName(final String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Board name must not be blank.");
        }
    }
}
