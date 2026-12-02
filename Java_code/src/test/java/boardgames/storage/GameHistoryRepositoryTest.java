package boardgames.storage;

import boardgames.core.Coordinate;
import boardgames.core.PlayerRole;
import boardgames.games.checkers.CheckerPiece;
import boardgames.games.checkers.CheckersMove;
import boardgames.games.checkers.ClassicCheckersGame;
import boardgames.session.GameSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameHistoryRepositoryTest {
    private static final Instant START = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant END = Instant.parse("2026-01-01T12:10:00Z");

    @TempDir
    Path directory;

    private GameDatabase database;
    private GameHistoryRepository repository;

    @BeforeEach
    void initializeDatabase() throws SQLException {
        database = new GameDatabase(directory.resolve("games.sqlite"));
        database.initialize();
        repository = new GameHistoryRepository(database);
    }

    @Test
    void savesPlayersResultAndBothCapturesWithTheSamePlayer() throws SQLException {
        var id = repository.saveCompletedCheckersGame("checkers-classic", finishedSession(), START, END);

        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("""
                     SELECT g.game_type, g.winner_role, g.started_at, g.finished_at,
                            p.role, p.name, p.score_half_points
                     FROM games g JOIN game_players p ON p.game_id = g.id
                     WHERE g.id = ? ORDER BY p.role
                     """)) {
            statement.setString(1, id.toString());
            try (var rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals("checkers-classic", rows.getString("game_type"));
                assertEquals("FIRST", rows.getString("winner_role"));
                assertEquals(START.toString(), rows.getString("started_at"));
                assertEquals(END.toString(), rows.getString("finished_at"));
                assertEquals("FIRST", rows.getString("role"));
                assertEquals("Оля", rows.getString("name"));
                assertEquals(4, rows.getInt("score_half_points"));
                assertTrue(rows.next());
                assertEquals("SECOND", rows.getString("role"));
                assertEquals("Максим", rows.getString("name"));
                assertEquals(0, rows.getInt("score_half_points"));
                assertFalse(rows.next());
            }
        }

        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("""
                     SELECT step_number, player_role, move_type, payload
                     FROM game_moves WHERE game_id = ? ORDER BY step_number
                     """)) {
            statement.setString(1, id.toString());
            try (var rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt("step_number"));
                assertEquals("FIRST", rows.getString("player_role"));
                assertEquals("CHECKERS_MOVE", rows.getString("move_type"));
                assertEquals("{\"from\":[5,0],\"to\":[3,2]}", rows.getString("payload"));
                assertTrue(rows.next());
                assertEquals(2, rows.getInt("step_number"));
                assertEquals("FIRST", rows.getString("player_role"));
                assertEquals("{\"from\":[3,2],\"to\":[1,4]}", rows.getString("payload"));
                assertFalse(rows.next());
            }
        }
    }

    @Test
    void refusesToSaveAnUnfinishedGame() throws SQLException {
        var session = new GameSession<>(new ClassicCheckersGame());
        assertThrows(IllegalArgumentException.class,
                () -> repository.saveCompletedCheckersGame("checkers-classic", session, START, END));
        assertArchiveIsEmpty();
    }

    @Test
    void savesInterruptedGameWithoutWinnerAndKeepsPlayedMoves() throws SQLException {
        var session = new GameSession<>(new ClassicCheckersGame());
        assertTrue(session.executeMove(move(5, 0, 4, 1)));
        assertTrue(session.executeMove(move(2, 1, 3, 0)));

        var id = repository.saveCheckersGame(
                "checkers-classic", session, START, END, GameHistoryRepository.Status.INTERRUPTED);

        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("""
                     SELECT status, winner_role,
                            (SELECT COUNT(*) FROM game_players WHERE game_id = g.id) AS players,
                            (SELECT COUNT(*) FROM game_moves WHERE game_id = g.id) AS moves
                     FROM games g WHERE id = ?
                     """)) {
            statement.setString(1, id.toString());
            try (var rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals("INTERRUPTED", rows.getString("status"));
                assertNull(rows.getString("winner_role"));
                assertEquals(2, rows.getInt("players"));
                assertEquals(2, rows.getInt("moves"));
            }
        }
        assertFalse(session.isFinished());
    }

    @Test
    void listsCompletedAndInterruptedGamesFromNewestToOldest() throws SQLException {
        var completedId = repository.saveCompletedCheckersGame(
                "checkers-classic", finishedSession(), START, END);
        var interruptedId = repository.saveCheckersGame(
                "checkers-classic", new GameSession<>(new ClassicCheckersGame()),
                START, END.plusNanos(1), GameHistoryRepository.Status.INTERRUPTED);

        var reopened = new GameHistoryRepository(new GameDatabase(directory.resolve("games.sqlite")));
        var games = reopened.listGames();
        assertEquals(List.of(interruptedId, completedId), games.stream().map(
                GameHistoryRepository.GameSummary::id).toList());
        assertEquals(GameHistoryRepository.Status.INTERRUPTED, games.get(0).status());
        assertTrue(games.get(0).winner().isEmpty());
        assertEquals(GameHistoryRepository.Status.COMPLETED, games.get(1).status());
        assertEquals(Optional.of(PlayerRole.FIRST), games.get(1).winner());
        assertEquals("Оля", games.get(1).firstPlayer().name());
        assertEquals("Максим", games.get(1).secondPlayer().name());
        assertEquals(4, games.get(1).firstPlayer().scoreHalfPoints());
        assertTrue(reopened.loadGame(interruptedId).orElseThrow().moves().isEmpty());
    }

    @Test
    void loadsOnlyTheSelectedGamesMovesInStepOrder() throws SQLException {
        repository.saveCompletedCheckersGame("checkers-classic", finishedSession(), START, END);
        var session = new GameSession<>(new ClassicCheckersGame());
        assertTrue(session.executeMove(move(5, 0, 4, 1)));
        assertTrue(session.executeMove(move(2, 1, 3, 0)));
        var interruptedId = repository.saveCheckersGame(
                "checkers-classic", session, START, END, GameHistoryRepository.Status.INTERRUPTED);

        var game = repository.loadGame(interruptedId).orElseThrow();
        assertEquals(interruptedId, game.summary().id());
        assertEquals(GameHistoryRepository.Status.INTERRUPTED, game.summary().status());
        assertEquals(8, game.summary().boardRows());
        assertEquals(8, game.summary().boardCols());
        assertEquals(List.of(
                new GameHistoryRepository.ArchivedMove(
                        1, PlayerRole.FIRST, "CHECKERS_MOVE", "{\"from\":[5,0],\"to\":[4,1]}"),
                new GameHistoryRepository.ArchivedMove(
                        2, PlayerRole.SECOND, "CHECKERS_MOVE", "{\"from\":[2,1],\"to\":[3,0]}")
        ), game.moves());
        assertTrue(repository.loadGame(UUID.randomUUID()).isEmpty());
    }

    @Test
    void rollsBackIfASecondMoveCannotBeSaved() throws SQLException {
        try (var connection = database.openConnection();
             var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TRIGGER reject_second_move BEFORE INSERT ON game_moves
                    WHEN NEW.step_number = 2
                    BEGIN
                        SELECT RAISE(ABORT, 'simulated write failure');
                    END
                    """);
        }

        var session = finishedSession();
        assertThrows(SQLException.class,
                () -> repository.saveCompletedCheckersGame("checkers-classic", session, START, END));
        assertArchiveIsEmpty();
        assertEquals(2, session.getPlayedMoves().size());
    }

    private void assertArchiveIsEmpty() throws SQLException {
        try (var connection = database.openConnection();
             var statement = connection.createStatement();
             var counts = statement.executeQuery("""
                     SELECT (SELECT COUNT(*) FROM games),
                            (SELECT COUNT(*) FROM game_players),
                            (SELECT COUNT(*) FROM game_moves)
                     """)) {
            assertTrue(counts.next());
            assertEquals(0, counts.getInt(1));
            assertEquals(0, counts.getInt(2));
            assertEquals(0, counts.getInt(3));
        }
    }

    private GameSession<CheckersMove> finishedSession() {
        var game = new ClassicCheckersGame();
        var board = game.getBoard();
        for (int row = 0; row < board.rows(); row++) {
            for (int col = 0; col < board.cols(); col++) {
                board.clear(new Coordinate(row, col));
            }
        }
        board.set(new Coordinate(5, 0), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(4, 1), new CheckerPiece(PlayerRole.SECOND, false));
        board.set(new Coordinate(2, 3), new CheckerPiece(PlayerRole.SECOND, false));
        var session = new GameSession<>(game,
                new GameSession.SessionPlayer(PlayerRole.FIRST, "Оля", false),
                new GameSession.SessionPlayer(PlayerRole.SECOND, "Максим", false));
        assertTrue(session.executeMove(move(5, 0, 3, 2)));
        assertFalse(session.executeMove(move(3, 2, 4, 3)));
        assertTrue(session.executeMove(move(3, 2, 1, 4)));
        assertTrue(session.isFinished());
        return session;
    }

    private CheckersMove move(int fromRow, int fromCol, int toRow, int toCol) {
        return new CheckersMove(
                new Coordinate(fromRow, fromCol), new Coordinate(toRow, toCol), Optional.empty());
    }
}
