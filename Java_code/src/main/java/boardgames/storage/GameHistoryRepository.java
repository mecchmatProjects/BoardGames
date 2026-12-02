package boardgames.storage;

import boardgames.core.PlayerRole;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckersMove;
import boardgames.session.GameSession;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

public class GameHistoryRepository {
    private static final int CHECKERS_RULES_VERSION = 1;

    public enum Status {
        COMPLETED,
        INTERRUPTED
    }

    private final GameDatabase database;

    public GameHistoryRepository(GameDatabase database) {
        this.database = database;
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
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
        return id;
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
            statement.setInt(4, CHECKERS_RULES_VERSION);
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
                VALUES (?, ?, ?, 'CHECKERS_MOVE', ?)
                """)) {
            int step = 1;
            for (var played : session.getPlayedMoves()) {
                CheckersMove move = (CheckersMove) played.move();
                statement.setString(1, id.toString());
                statement.setInt(2, step++);
                statement.setString(3, played.player().name());
                // Рушій обчислює взяття за координатами й позицією перед ходом.
                statement.setString(4, "{\"from\":[%d,%d],\"to\":[%d,%d]}".formatted(
                        move.from().row(), move.from().col(), move.to().row(), move.to().col()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }
}
