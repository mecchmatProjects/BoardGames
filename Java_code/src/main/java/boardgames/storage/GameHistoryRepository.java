package boardgames.storage;

import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckersMove;
import boardgames.games.dots.DotsGame;
import boardgames.games.go.GoGame;
import boardgames.games.go.GoPass;
import boardgames.games.renju.RenjuGame;
import boardgames.games.tictactoe.TicTacToeGame;
import boardgames.session.GameSession;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class GameHistoryRepository {
    public static final String CHECKERS_MOVE_TYPE = "CHECKERS_MOVE";
    public static final String GO_PLACE_TYPE = "GO_PLACE";
    public static final String GO_PASS_TYPE = "GO_PASS";
    public static final String PLACE_TYPE = "PLACE";

    private record GameFormat(String title, int rulesVersion, Integer rows, Integer columns) {}
    private record EncodedMove(String type, String payload) {}
    private static final String SELECT_GAMES = """
            SELECT g.id, g.game_type, g.title, g.rules_version, g.board_rows, g.board_cols,
                   g.settings, g.started_at, g.finished_at, g.status, g.winner_role,
                   first.name AS first_name, first.score_half_points AS first_score,
                   second.name AS second_name, second.score_half_points AS second_score
            FROM games g
            JOIN game_players first ON first.game_id = g.id AND first.role = 'FIRST'
            JOIN game_players second ON second.game_id = g.id AND second.role = 'SECOND'
            """;

    public enum Status {
        COMPLETED,
        INTERRUPTED
    }

    public record ArchivedPlayer(String name, int scoreHalfPoints) {}

    public record GameSummary(
            UUID id, String gameType, String title, int rulesVersion,
            Integer boardRows, Integer boardCols, String settings,
            Instant startedAt, Instant finishedAt, Status status, Optional<PlayerRole> winner,
            ArchivedPlayer firstPlayer, ArchivedPlayer secondPlayer
    ) {}

    public record ArchivedMove(int stepNumber, PlayerRole player, String moveType, String payload) {}

    public record ArchivedGame(GameSummary summary, List<ArchivedMove> moves) {
        public ArchivedGame {
            moves = List.copyOf(moves);
        }
    }

    private final GameDatabase database;

    public GameHistoryRepository(GameDatabase database) {
        this.database = database;
    }

    public List<GameSummary> listGames() throws SQLException {
        List<GameSummary> games = new ArrayList<>();
        try (var connection = database.openConnection();
             var statement = connection.prepareStatement(SELECT_GAMES);
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                games.add(readSummary(rows));
            }
        }
        games.sort(Comparator.comparing(GameSummary::finishedAt).reversed().thenComparing(GameSummary::id));
        return List.copyOf(games);
    }

    public Optional<ArchivedGame> loadGame(UUID id) throws SQLException {
        try (var connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                GameSummary summary;
                try (var statement = connection.prepareStatement(SELECT_GAMES + "WHERE g.id = ?")) {
                    statement.setString(1, id.toString());
                    try (var rows = statement.executeQuery()) {
                        summary = rows.next() ? readSummary(rows) : null;
                    }
                }
                Optional<ArchivedGame> game = summary == null
                        ? Optional.empty()
                        : Optional.of(new ArchivedGame(summary, readMoves(connection, id)));
                connection.commit();
                return game;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private GameSummary readSummary(ResultSet row) throws SQLException {
        String winner = row.getString("winner_role");
        return new GameSummary(
                UUID.fromString(row.getString("id")),
                row.getString("game_type"),
                row.getString("title"),
                row.getInt("rules_version"),
                nullableInt(row, "board_rows"),
                nullableInt(row, "board_cols"),
                row.getString("settings"),
                Instant.parse(row.getString("started_at")),
                Instant.parse(row.getString("finished_at")),
                Status.valueOf(row.getString("status")),
                Optional.ofNullable(winner).map(PlayerRole::valueOf),
                new ArchivedPlayer(row.getString("first_name"), row.getInt("first_score")),
                new ArchivedPlayer(row.getString("second_name"), row.getInt("second_score"))
        );
    }

    private Integer nullableInt(ResultSet row, String column) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? null : value;
    }

    private List<ArchivedMove> readMoves(Connection connection, UUID id) throws SQLException {
        List<ArchivedMove> moves = new ArrayList<>();
        try (var statement = connection.prepareStatement("""
                SELECT step_number, player_role, move_type, payload
                FROM game_moves WHERE game_id = ? ORDER BY step_number
                """)) {
            statement.setString(1, id.toString());
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    moves.add(new ArchivedMove(
                            rows.getInt("step_number"), PlayerRole.valueOf(rows.getString("player_role")),
                            rows.getString("move_type"), rows.getString("payload")));
                }
            }
        }
        return moves;
    }

    public UUID saveCompletedCheckersGame(
            String gameType, GameSession<?> session, Instant startedAt, Instant finishedAt
    ) throws SQLException {
        return saveCheckersGame(gameType, session, startedAt, finishedAt, Status.COMPLETED);
    }

    public UUID saveCheckersGame(
            String gameType, GameSession<?> session, Instant startedAt, Instant finishedAt, Status status
    ) throws SQLException {
        if (!(session.getGame() instanceof AbstractCheckersGame)
                || status == null || session.isFinished() != (status == Status.COMPLETED)) {
            throw new IllegalArgumentException("Стан партії шашок не відповідає статусу для збереження.");
        }
        return saveGame(gameType, session, startedAt, finishedAt, status);
    }

    public UUID saveGame(
            String gameType, GameSession<?> session, Instant startedAt, Instant finishedAt, Status status
    ) throws SQLException {
        if (status == null || session.isFinished() != (status == Status.COMPLETED)) {
            throw new IllegalArgumentException("Стан партії не відповідає статусу для збереження.");
        }
        Game<?> game = session.getGame();
        GameFormat format = gameFormat(game);

        UUID id = UUID.randomUUID();
        try (Connection connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                insertGame(connection, id, gameType, game, format, startedAt, finishedAt, status);
                insertPlayers(connection, id, session);
                insertMoves(connection, id, session);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
        return id;
    }

    private GameFormat gameFormat(Game<?> game) {
        if (game instanceof AbstractCheckersGame checkers) {
            return new GameFormat(game.getName(), AbstractCheckersGame.RULES_VERSION,
                    checkers.getBoard().rows(), checkers.getBoard().cols());
        }
        if (game instanceof GoGame go) {
            return new GameFormat(game.getName(), GoGame.RULES_VERSION, go.getBoardSize(), go.getBoardSize());
        }
        if (game instanceof DotsGame dots) {
            return new GameFormat(game.getName(), DotsGame.RULES_VERSION, dots.getBoardSize(), dots.getBoardSize());
        }
        if (game instanceof RenjuGame renju) {
            return new GameFormat(game.getName(), RenjuGame.RULES_VERSION, renju.getBoardSize(), renju.getBoardSize());
        }
        if (game instanceof TicTacToeGame ticTacToe) {
            Integer size = ticTacToe.isInfinite() ? null : ticTacToe.getSize();
            String field = size == null ? "нескінченне поле" : size + "×" + size;
            return new GameFormat(game.getName() + " (" + field + ")", TicTacToeGame.RULES_VERSION, size, size);
        }
        throw new IllegalArgumentException("Ця гра не підтримує збереження партій.");
    }

    private void rollback(Connection connection, Exception exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

    private void insertGame(
            Connection connection, UUID id, String gameType, Game<?> game, GameFormat format,
            Instant startedAt, Instant finishedAt, Status status
    ) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO games (id, game_type, title, rules_version, board_rows, board_cols,
                                   started_at, finished_at, status, winner_role)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, id.toString());
            statement.setString(2, gameType);
            statement.setString(3, format.title());
            statement.setInt(4, format.rulesVersion());
            statement.setObject(5, format.rows());
            statement.setObject(6, format.columns());
            statement.setString(7, startedAt.toString());
            statement.setString(8, finishedAt.toString());
            statement.setString(9, status.name());
            statement.setString(10, game.getResult().winner().map(PlayerRole::name).orElse(null));
            statement.executeUpdate();
        }
    }

    private void insertPlayers(Connection connection, UUID id, GameSession<?> session) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO game_players (game_id, role, name, score_half_points) VALUES (?, ?, ?, ?)
                """)) {
            for (PlayerRole role : PlayerRole.values()) {
                statement.setString(1, id.toString());
                statement.setString(2, role.name());
                statement.setString(3, session.getPlayer(role).name());
                Game<?> game = session.getGame();
                int score = game instanceof GoGame go && go.getResult().isFinished()
                        ? (int) (go.getScoreWithKomi(role) * 2)
                        : game.getScore(role) * 2;
                statement.setInt(4, score);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertMoves(Connection connection, UUID id, GameSession<?> session) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO game_moves (game_id, step_number, player_role, move_type, payload)
                VALUES (?, ?, ?, ?, ?)
                """)) {
            int step = 1;
            for (var played : session.getPlayedMoves()) {
                EncodedMove move = encodeMove(session.getGame(), played.move());
                statement.setString(1, id.toString());
                statement.setInt(2, step++);
                statement.setString(3, played.player().name());
                statement.setString(4, move.type());
                statement.setString(5, move.payload());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private EncodedMove encodeMove(Game<?> game, Move move) {
        if (move instanceof CheckersMove checkers) {
            return new EncodedMove(CHECKERS_MOVE_TYPE, "{\"from\":[%d,%d],\"to\":[%d,%d]}".formatted(
                    checkers.from().row(), checkers.from().col(), checkers.to().row(), checkers.to().col()));
        }
        if (move instanceof Move.Place place) {
            return new EncodedMove(game instanceof GoGame ? GO_PLACE_TYPE : PLACE_TYPE,
                    "{\"to\":[%d,%d]}".formatted(place.to().row(), place.to().col()));
        }
        if (move == GoPass.INSTANCE) {
            return new EncodedMove(GO_PASS_TYPE, "{}");
        }
        throw new IllegalArgumentException("Невідомий тип ходу для архіву.");
    }
}
