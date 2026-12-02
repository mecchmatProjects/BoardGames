package boardgames.storage;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class GameDatabase {
    private final String url;

    public GameDatabase(Path file) {
        url = "jdbc:sqlite:" + file.toAbsolutePath().normalize();
    }

    public Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try {
            try (var statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            return connection;
        } catch (SQLException exception) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }

    public void initialize() throws SQLException {
        try (var connection = openConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.createStatement()) {
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS games (
                            id TEXT PRIMARY KEY NOT NULL,
                            game_type TEXT NOT NULL,
                            title TEXT NOT NULL,
                            rules_version INTEGER NOT NULL CHECK (rules_version > 0),
                            board_rows INTEGER,
                            board_cols INTEGER,
                            settings TEXT NOT NULL DEFAULT '{}',
                            started_at TEXT NOT NULL,
                            finished_at TEXT NOT NULL,
                            status TEXT NOT NULL DEFAULT 'COMPLETED'
                                CHECK (status IN ('COMPLETED', 'INTERRUPTED')),
                            winner_role TEXT CHECK (winner_role IN ('FIRST', 'SECOND')),
                            CHECK (
                                (board_rows IS NULL AND board_cols IS NULL)
                                OR (board_rows IS NOT NULL AND board_cols IS NOT NULL
                                    AND board_rows > 0 AND board_cols > 0)
                            )
                        )
                        """);
                boolean hasStatus = false;
                try (var columns = statement.executeQuery("PRAGMA table_info(games)")) {
                    while (columns.next()) {
                        if ("status".equals(columns.getString("name"))) {
                            hasStatus = true;
                            break;
                        }
                    }
                }
                if (!hasStatus) {
                    statement.execute("""
                            ALTER TABLE games ADD COLUMN status TEXT NOT NULL DEFAULT 'COMPLETED'
                                CHECK (status IN ('COMPLETED', 'INTERRUPTED'))
                            """);
                }
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS game_players (
                            game_id TEXT NOT NULL REFERENCES games(id) ON DELETE CASCADE,
                            role TEXT NOT NULL CHECK (role IN ('FIRST', 'SECOND')),
                            name TEXT NOT NULL,
                            score_half_points INTEGER NOT NULL,
                            PRIMARY KEY (game_id, role)
                        )
                        """);
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS game_moves (
                            game_id TEXT NOT NULL,
                            step_number INTEGER NOT NULL CHECK (step_number > 0),
                            player_role TEXT NOT NULL,
                            move_type TEXT NOT NULL,
                            payload TEXT NOT NULL,
                            PRIMARY KEY (game_id, step_number),
                            FOREIGN KEY (game_id, player_role)
                                REFERENCES game_players(game_id, role) ON DELETE CASCADE
                        )
                        """);
                connection.commit();
            } catch (SQLException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }
}
