package boardgames.session;

import boardgames.core.Coordinate;
import boardgames.core.PlayerRole;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.ArchivedMove;
import boardgames.storage.GameHistoryRepository.ArchivedPlayer;
import boardgames.storage.GameHistoryRepository.GameSummary;
import boardgames.storage.GameHistoryRepository.Status;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CheckersReplayTest {
    @Test
    void stepsThroughInterruptedGameAndRestoresCapturedStoneWhenGoingBack() {
        var replay = replay(List.of(
                new ArchivedMove(1, PlayerRole.FIRST, "CHECKERS_MOVE", "{\"from\":[5,6],\"to\":[4,5]}"),
                new ArchivedMove(2, PlayerRole.SECOND, "CHECKERS_MOVE", "{\"from\":[2,3],\"to\":[3,2]}"),
                new ArchivedMove(3, PlayerRole.FIRST, "CHECKERS_MOVE", "{\"from\":[4,5],\"to\":[3,6]}"),
                new ArchivedMove(4, PlayerRole.SECOND, "CHECKERS_MOVE", "{\"from\":[2,7],\"to\":[4,5]}")
        ));

        assertEquals(0, replay.getStep());
        assertEquals(4, replay.getTotalSteps());
        assertFalse(replay.previous());
        assertTrue(replay.getGame().getBoard().get(new Coordinate(5, 6)).isPresent());
        for (int i = 0; i < 4; i++) {
            assertTrue(replay.next());
        }
        Coordinate captured = new Coordinate(3, 6);
        assertTrue(replay.getGame().getBoard().isEmpty(captured));
        assertEquals(1, replay.getGame().getScore(PlayerRole.SECOND));
        assertFalse(replay.getGame().getResult().isFinished());
        assertFalse(replay.next());

        assertTrue(replay.previous());
        assertEquals(3, replay.getStep());
        assertEquals(PlayerRole.FIRST, replay.getGame().getBoard().get(captured).orElseThrow().owner());
        assertEquals(0, replay.getGame().getScore(PlayerRole.SECOND));
        assertTrue(replay.next());
        assertTrue(replay.getGame().getBoard().isEmpty(captured));
    }

    @Test
    void keepsPositionWhenArchivedStepHasTheWrongPlayer() {
        var replay = replay(List.of(
                new ArchivedMove(1, PlayerRole.SECOND, "CHECKERS_MOVE", "{\"from\":[5,6],\"to\":[4,5]}")
        ));
        assertThrows(IllegalArgumentException.class, replay::next);
        assertEquals(0, replay.getStep());
        assertTrue(replay.getGame().getBoard().isEmpty(new Coordinate(4, 5)));
    }

    @Test
    void emptyArchiveStaysOnTheInitialBoard() {
        var replay = replay(List.of());
        assertFalse(replay.next());
        assertFalse(replay.previous());
        assertEquals(0, replay.getStep());
        assertTrue(replay.getGame().getBoard().get(new Coordinate(5, 6)).isPresent());
    }

    @Test
    void opensInternationalCheckersWithItsOwnBoardSize() {
        var archive = new ArchivedGame(summary("checkers-international", 1, 10), List.of());
        var replay = new CheckersReplay(archive, GameCatalog.createDefaultRegistry());
        assertEquals(10, replay.getGame().getBoard().rows());
        assertEquals(10, replay.getGame().getBoard().cols());
        assertTrue(replay.getGame().getBoard().get(new Coordinate(9, 0)).isPresent());
    }

    @Test
    void refusesArchiveWithUnsupportedRulesVersion() {
        var archive = new ArchivedGame(summary("checkers-english", 2, 8), List.of());
        assertThrows(IllegalArgumentException.class,
                () -> new CheckersReplay(archive, GameCatalog.createDefaultRegistry()));
    }

    private CheckersReplay replay(List<ArchivedMove> moves) {
        return new CheckersReplay(new ArchivedGame(summary("checkers-english", 1, 8), moves),
                GameCatalog.createDefaultRegistry());
    }

    private GameSummary summary(String gameType, int rulesVersion, int size) {
        return new GameSummary(UUID.randomUUID(), gameType, "Шашки",
                rulesVersion, size, size, "{}", Instant.EPOCH, Instant.EPOCH, Status.INTERRUPTED, Optional.empty(),
                new ArchivedPlayer("Гравець 1", 0), new ArchivedPlayer("Гравець 2", 0));
    }
}
