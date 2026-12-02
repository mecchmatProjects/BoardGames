package boardgames.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class GameDatabaseTest {
    @TempDir
    Path directory;

    @Test
    void reopensDatabaseWithoutLosingHistory() throws SQLException {
        Path file = directory.resolve("games.sqlite");
        GameDatabase database = new GameDatabase(file);
        database.initialize();

        try (var connection = database.openConnection();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO games (id, game_type, title, rules_version, board_rows, board_cols,
                                       started_at, finished_at, winner_role)
                    VALUES ('game-1', 'checkers-classic', 'Класичні шашки', 1, 8, 8,
                            '2026-01-01T12:00:00Z', '2026-01-01T12:10:00Z', 'FIRST')
                    """);
            statement.executeUpdate("""
                    INSERT INTO game_players (game_id, role, name, score_half_points)
                    VALUES ('game-1', 'FIRST', 'Оля', 2), ('game-1', 'SECOND', 'Максим', 0)
                    """);
            statement.executeUpdate("""
                    INSERT INTO game_moves (game_id, step_number, player_role, move_type, payload)
                    VALUES ('game-1', 1, 'FIRST', 'CHECKERS_MOVE', '{}')
                    """);
        }

        GameDatabase reopened = new GameDatabase(file);
        reopened.initialize();
        try (var connection = reopened.openConnection();
             var statement = connection.createStatement();
             var moves = statement.executeQuery("""
                     SELECT gm.step_number, gp.name, gm.move_type
                     FROM game_moves gm
                     JOIN game_players gp ON gp.game_id = gm.game_id AND gp.role = gm.player_role
                     WHERE gm.game_id = 'game-1'
                     ORDER BY gm.step_number
                     """)) {
            assertTrue(moves.next());
            assertEquals(1, moves.getInt("step_number"));
            assertEquals("Оля", moves.getString("name"));
            assertEquals("CHECKERS_MOVE", moves.getString("move_type"));
            assertFalse(moves.next());
        }
    }

    @Test
    void rejectsMoveWithoutPlayerInThatGame() throws SQLException {
        GameDatabase database = new GameDatabase(directory.resolve("games.sqlite"));
        database.initialize();

        try (var connection = database.openConnection();
             var statement = connection.createStatement()) {
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO game_moves (game_id, step_number, player_role, move_type, payload)
                    VALUES ('missing-game', 1, 'FIRST', 'CHECKERS_MOVE', '{}')
                    """));
        }
    }

    @Test
    void upgradesExistingArchiveAndKeepsItsCompletedGames() throws SQLException {
        GameDatabase database = new GameDatabase(directory.resolve("legacy.sqlite"));
        database.initialize();
        try (var connection = database.openConnection();
             var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE games DROP COLUMN status");
            statement.executeUpdate("""
                    INSERT INTO games (id, game_type, title, rules_version, board_rows, board_cols,
                                       started_at, finished_at, winner_role)
                    VALUES ('old-game', 'checkers-classic', 'Шашки', 1, 8, 8,
                            '2026-01-01T12:00:00Z', '2026-01-01T12:10:00Z', 'SECOND')
                    """);
        }

        database.initialize();
        database.initialize();
        try (var connection = database.openConnection();
             var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT status, winner_role FROM games WHERE id = 'old-game'")) {
            assertTrue(rows.next());
            assertEquals("COMPLETED", rows.getString("status"));
            assertEquals("SECOND", rows.getString("winner_role"));
        }
    }
}
