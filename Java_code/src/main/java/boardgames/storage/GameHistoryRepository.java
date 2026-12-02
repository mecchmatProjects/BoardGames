package boardgames.storage;

import boardgames.core.PlayerRole;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckersMove;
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
        if (!(session.getGame() instanceof AbstractCheckersGame game)
                || status == null || session.isFinished() != (status == Status.COMPLETED)) {
            throw new IllegalArgumentException("Стан партії шашок не відповідає статусу для збереження.");
        }

        UUID id = UUID.randomUUID();
        try (Connection connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                insertGame(connection, id, gameType, game, startedAt, finishedAt, status);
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

    private void rollback(Connection connection, Exception exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

    private void insertGame(
            Connection connection, UUID id, String gameType, AbstractCheckersGame game,
            Instant startedAt, Instant finishedAt, Status status
    ) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO games (id, game_type, title, rules_version, board_rows, board_cols,
                                   started_at, finished_at, status, winner_role)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, id.toString());
            statement.setString(2, gameType);
            statement.setString(3, game.getName());
            statement.setInt(4, AbstractCheckersGame.RULES_VERSION);
            statement.setInt(5, game.getBoard().rows());
            statement.setInt(6, game.getBoard().cols());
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
                statement.setInt(4, session.getGame().getScore(role) * 2);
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
                CheckersMove move = (CheckersMove) played.move();
                statement.setString(1, id.toString());
                statement.setInt(2, step++);
                statement.setString(3, played.player().name());
                statement.setString(4, CHECKERS_MOVE_TYPE);
                // Рушій обчислює взяття за координатами й позицією перед ходом.
                statement.setString(5, "{\"from\":[%d,%d],\"to\":[%d,%d]}".formatted(
                        move.from().row(), move.from().col(), move.to().row(), move.to().col()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }
}
