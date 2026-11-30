# Two-player Rush Hour

BPI1116 Programming technologies, semester project.

A command line Java program with a board editor and a game of two-player Rush Hour,
where the human plays against a machine opponent that picks a uniformly random move.
Boards can be loaded from `.txt` level files and saved into a local SQLite database.

## Build and run

Requires Java 17+ and Maven.

```bash
mvn clean package                                   # compiles, runs the tests, builds the jar
java -jar target/rushhour-1.0-SNAPSHOT.jar          # starts with the default 6x12 board
java -jar target/rushhour-1.0-SNAPSHOT.jar src/main/resources/levels/sample.txt
mvn test                                            # tests only
mvn javadoc:javadoc                                 # docs in target/site/apidocs
```

The database file `rushhour.db` and the game log `logs/rushhour.log` are created in
the folder the program is started from.

## Playing

Type `help` for all commands. The board is shown like this:

```
     a b c d e f g h i j k l
   +-------------------------+
 1 | . . C . . . D . . . . . |
 2 | . . C . . . D . . E . . |
 3 | A A . . . F . . . E . . > A
 4 < . . . . . F . G . . B B |
 5 | H H H . . . . G . . I . |
 6 | . . . . . . J J J . I . |
   +-------------------------+
```

You are `A` and leave through the `>` gate on the right; the machine is `B` and leaves
through the `<` gate on the left. A move is `<id> +n` (right or down), `<id> -n`
(left or up) or `A out`. Type `moves` during a game to list every legal move.

## Rules as implemented

* Any player may slide any vehicle, including the opponent's hero car.
* Vehicles slide any number of free cells along their own axis; no jumping, no rotation.
* A hero car may leave the grid only through its owner's gate. When it leaves, **its
  owner wins**, whoever pushed it. Obstacles never leave the grid.
* If the player to move has no legal move at all, the game is a draw.
* The machine takes all states reachable in one turn and picks one uniformly at random.
  Every legal move leads to a different state, so this is a uniform choice among
  `Rules.legalMoves(board)`.

## Level file format

One line per row, `.` for an empty cell, any other character for a cell of the
vehicle with that id. `A` is the human's hero, `B` the machine's. Lines starting
with `#` are comments. Orientation and length are inferred from the shape.

```
..C...
AAC.BB
......
```

## Structure

| Package       | Responsibility                                               |
|---------------|--------------------------------------------------------------|
| `model`       | Immutable domain: `Board`, `Vehicle`, `Position`, `Exit`, ... |
| `game`        | Rules, move generation, game state, players, game loop       |
| `io`          | Reading level files                                          |
| `persistence` | Saving boards in a relational database (JDBC)                |
| `cli`         | Command line editor, console player, board drawing           |

## Design patterns

| Pattern              | Where                                                          |
|----------------------|----------------------------------------------------------------|
| Strategy             | `Player` with `ConsolePlayer` and `RandomMachinePlayer`        |
| Observer             | `GameListener`, notified by `GameRunner`                       |
| Repository / DAO     | `BoardRepository` with `JdbcBoardRepository`                   |
| Factory              | `StandardBoards.create`, `Vehicle.obstacle`, `Move.slide`      |
| Immutable value object | `Board`, `Vehicle`, `Position`, `Move`                      |
