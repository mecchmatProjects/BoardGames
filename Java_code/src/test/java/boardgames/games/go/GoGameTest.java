package boardgames.games.go;

import boardgames.core.Coordinate;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GoGameTest {
    private GoGame game;

    @BeforeEach
    void setUp() {
        game = new GoGame();
    }

    @Test
    @DisplayName("На порожній дошці 9×9 чорні можуть зіграти на будь-який перетин")
    void testInitialState() {
        assertEquals(9, game.getBoardSize());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
        assertFalse(game.getResult().isFinished());
        assertEquals(0, game.getScore(PlayerRole.FIRST));
        assertEquals(0, game.getScore(PlayerRole.SECOND));

        var moves = game.getLegalMoves();
        assertEquals(82, moves.size());
        assertTrue(moves.contains(GoPass.INSTANCE));
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                Move.Place move = new Move.Place(row, col);
                assertTrue(game.getStoneAt(move.to()).isEmpty());
                assertTrue(moves.contains(move));
            }
        }
    }

    @Test
    @DisplayName("Після постановки каменя хід переходить до суперника")
    void testPlacementAlternatesTurns() {
        Move.Place firstMove = new Move.Place(0, 0);
        Move.Place secondMove = new Move.Place(8, 8);

        assertTrue(game.isValidMove(firstMove));
        assertTrue(game.makeMove(firstMove));
        assertEquals(PlayerRole.FIRST, game.getStoneAt(firstMove.to()).orElseThrow());
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
        assertFalse(game.isValidMove(firstMove));
        assertFalse(game.getLegalMoves().contains(firstMove));

        assertTrue(game.makeMove(secondMove));
        assertEquals(PlayerRole.SECOND, game.getStoneAt(secondMove.to()).orElseThrow());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
        assertEquals(80, game.getLegalMoves().size());
    }

    @Test
    @DisplayName("Некоректний хід не змінює чергу й не перезаписує камінь")
    void testInvalidMovesDoNotChangeState() {
        Move.Place occupied = new Move.Place(4, 4);
        assertTrue(game.makeMove(occupied));

        Move[] invalidMoves = {
                occupied,
                new Move.Place(-1, 0),
                new Move.Place(0, 9),
                new Move.Place(null),
                new Move.Transition(4, 4, 4, 5),
                null
        };
        for (Move move : invalidMoves) {
            assertFalse(game.isValidMove(move));
            assertFalse(game.makeMove(move));
        }

        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
        assertEquals(PlayerRole.FIRST, game.getStoneAt(occupied.to()).orElseThrow());
        assertEquals(81, game.getLegalMoves().size());
    }

    @Test
    @DisplayName("Взяття останнього вільного перетину знімає всю з'єднану групу")
    void testCaptureConnectedGroup() {
        play(1, 0);
        play(0, 0);
        play(1, 1);
        play(0, 1);

        Move.Place capture = new Move.Place(0, 2);
        assertTrue(game.isValidMove(capture));
        assertTrue(game.getLegalMoves().contains(capture));
        assertTrue(game.getStoneAt(capture.to()).isEmpty());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(0, 0)).orElseThrow());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(0, 1)).orElseThrow());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());

        assertTrue(game.makeMove(capture));
        assertTrue(game.getStoneAt(new Coordinate(0, 0)).isEmpty());
        assertTrue(game.getStoneAt(new Coordinate(0, 1)).isEmpty());
        assertEquals(PlayerRole.FIRST, game.getStoneAt(capture.to()).orElseThrow());
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
    }

    @Test
    @DisplayName("Захоплення в куті залишає діагональний камінь суперника на дошці")
    void testDiagonalStonesAreSeparateGroups() {
        play(0, 1);
        play(0, 0);
        play(8, 8);
        play(1, 1);
        play(1, 0);

        assertTrue(game.getStoneAt(new Coordinate(0, 0)).isEmpty());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(1, 1)).orElseThrow());
    }

    @Test
    @DisplayName("Камінь у куті виживає завдяки вільному перетину сусіднього каменя")
    void testPlacementCanUseConnectedStonesLiberty() {
        play(0, 1);
        play(1, 0);
        play(8, 8);
        play(0, 2);

        Move.Place corner = new Move.Place(0, 0);
        assertTrue(game.isValidMove(corner));
        play(0, 0);
        assertEquals(PlayerRole.FIRST, game.getStoneAt(corner.to()).orElseThrow());

        play(1, 1);
        assertTrue(game.getStoneAt(corner.to()).isEmpty());
        assertTrue(game.getStoneAt(new Coordinate(0, 1)).isEmpty());
    }

    @Test
    @DisplayName("Постановка в останній вільний перетин своєї групи заборонена")
    void testCannotFillLastLibertyOfOwnGroup() {
        play(0, 1);
        play(0, 2);
        play(8, 8);
        play(1, 1);
        play(8, 7);
        play(1, 0);

        Move.Place lastLiberty = new Move.Place(0, 0);
        assertFalse(game.getLegalMoves().contains(lastLiberty));
        assertFalse(game.makeMove(lastLiberty));
        assertTrue(game.getStoneAt(lastLiberty.to()).isEmpty());
        assertEquals(PlayerRole.FIRST, game.getStoneAt(new Coordinate(0, 1)).orElseThrow());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
    }

    @Test
    @DisplayName("Самозахоплення заборонено й воно не змінює стан гри")
    void testRejectsSuicide() {
        play(8, 8);
        play(0, 1);
        play(8, 7);
        play(1, 0);

        Move.Place suicide = new Move.Place(0, 0);
        assertFalse(game.isValidMove(suicide));
        assertFalse(game.getLegalMoves().contains(suicide));
        assertFalse(game.makeMove(suicide));
        assertTrue(game.getStoneAt(suicide.to()).isEmpty());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(0, 1)).orElseThrow());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(1, 0)).orElseThrow());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
    }

    @Test
    @DisplayName("Хід дозволений, якщо зняття кількох груп звільняє сусідні перетини")
    void testCapturesMultipleGroupsBeforeCheckingSuicide() {
        play(1, 1);
        play(0, 1);
        play(0, 2);
        play(1, 0);
        play(2, 0);
        play(8, 8);

        Move.Place capture = new Move.Place(0, 0);
        assertTrue(game.isValidMove(capture));
        assertTrue(game.makeMove(capture));
        assertEquals(PlayerRole.FIRST, game.getStoneAt(capture.to()).orElseThrow());
        assertTrue(game.getStoneAt(new Coordinate(0, 1)).isEmpty());
        assertTrue(game.getStoneAt(new Coordinate(1, 0)).isEmpty());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(8, 8)).orElseThrow());
    }

    @Test
    @DisplayName("Ко забороняє негайне зворотне взяття і зберігає позицію")
    void testKoRejectsImmediateRecapture() {
        createKoPosition();

        Move.Place recapture = new Move.Place(1, 1);
        assertTrue(game.isValidMove(new Move.Place(6, 6)));
        assertFalse(game.isValidMove(recapture));
        assertFalse(game.getLegalMoves().contains(recapture));
        assertFalse(game.makeMove(recapture));
        assertFalse(game.isValidMove(recapture));
        assertTrue(game.getStoneAt(recapture.to()).isEmpty());
        assertEquals(PlayerRole.FIRST, game.getStoneAt(new Coordinate(1, 2)).orElseThrow());
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
    }

    @Test
    @DisplayName("Після обміну ходами в іншій частині дошки ко можна взяти назад")
    void testKoAllowsRecaptureAfterPlayingElsewhere() {
        createKoPosition();
        play(6, 6);
        play(7, 7);

        Move.Place recapture = new Move.Place(1, 1);
        assertTrue(game.isValidMove(recapture));
        assertTrue(game.getLegalMoves().contains(recapture));
        assertTrue(game.makeMove(recapture));
        assertEquals(PlayerRole.SECOND, game.getStoneAt(recapture.to()).orElseThrow());
        assertTrue(game.getStoneAt(new Coordinate(1, 2)).isEmpty());
        assertFalse(game.isValidMove(new Move.Place(1, 2)));
    }

    @Test
    @DisplayName("Пас і відповідь в іншій частині дошки дозволяють взяти ко назад")
    void testKoAllowsRecaptureAfterPassAndPlacement() {
        createKoPosition();
        assertTrue(game.makeMove(GoPass.INSTANCE));
        play(7, 7);
        play(1, 1);

        assertTrue(game.getStoneAt(new Coordinate(1, 2)).isEmpty());
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(1, 1)).orElseThrow());
        assertFalse(game.isValidMove(new Move.Place(1, 2)));
        assertFalse(game.getResult().isFinished());
    }

    @Test
    @DisplayName("Негайне зворотне взяття дозволене, якщо позиція змінюється")
    void testKoAllowsRecaptureThatTakesMoreStones() {
        play(0, 1);
        play(1, 1);
        play(1, 0);
        play(0, 2);
        play(2, 1);
        play(2, 2);
        play(1, 3);
        play(0, 3);
        play(8, 8);
        play(2, 3);
        play(8, 7);
        play(1, 4);
        play(1, 2);

        assertTrue(game.getStoneAt(new Coordinate(1, 1)).isEmpty());
        play(1, 1);
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Coordinate(1, 1)).orElseThrow());
        assertTrue(game.getStoneAt(new Coordinate(1, 2)).isEmpty());
        assertTrue(game.getStoneAt(new Coordinate(1, 3)).isEmpty());
    }

    @Test
    @DisplayName("Два паси завершують партію, а на порожній дошці виграють білі за комі")
    void testConsecutivePassesFinishGame() {
        assertTrue(game.isValidMove(GoPass.INSTANCE));
        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertFalse(game.getResult().isFinished());
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
        assertTrue(game.getStoneAt(new Coordinate(0, 0)).isEmpty());

        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertTrue(game.getResult().isFinished());
        assertEquals(PlayerRole.SECOND, game.getResult().winner().orElseThrow());
        assertEquals(0.0, game.getScoreWithKomi(PlayerRole.FIRST));
        assertEquals(7.5, game.getScoreWithKomi(PlayerRole.SECOND));
        assertTrue(game.getLegalMoves().isEmpty());
        assertFalse(game.isValidMove(GoPass.INSTANCE));
        assertFalse(game.makeMove(GoPass.INSTANCE));
        Move.Place placement = new Move.Place(4, 4);
        assertFalse(game.isValidMove(placement));
        assertFalse(game.makeMove(placement));
        assertTrue(game.getStoneAt(placement.to()).isEmpty());
    }

    @Test
    @DisplayName("Постановка каменя перериває серію пасів, а відхилений хід зберігає її")
    void testPassStreakOnlyResetsOnSuccessfulPlacement() {
        assertTrue(game.makeMove(GoPass.INSTANCE));
        play(4, 4);
        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertFalse(game.getResult().isFinished());
        assertFalse(game.makeMove(new Move.Place(4, 4)));
        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertTrue(game.getResult().isFinished());
    }

    @Test
    @DisplayName("Площа включає камені й оточені одним кольором перетини")
    void testAreaScoreCountsTerritoryAndExcludesSharedSpace() {
        play(0, 1);
        play(8, 7);
        play(1, 0);
        play(7, 8);
        play(0, 4);
        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertTrue(game.makeMove(GoPass.INSTANCE));

        assertEquals(4, game.getScore(PlayerRole.FIRST));
        assertEquals(3, game.getScore(PlayerRole.SECOND));
        assertEquals(10.5, game.getScoreWithKomi(PlayerRole.SECOND));
        assertEquals(PlayerRole.SECOND, game.getResult().winner().orElseThrow());
    }

    @Test
    @DisplayName("Чорні виграють із перевагою в площі понад 7,5 очка")
    void testBlackWinsWhenAreaLeadExceedsKomi() {
        play(0, 0);
        play(8, 8);
        for (int col = 1; col < 9; col++) {
            play(0, col);
            assertTrue(game.makeMove(GoPass.INSTANCE));
        }
        assertTrue(game.makeMove(GoPass.INSTANCE));

        assertEquals(9.0, game.getScoreWithKomi(PlayerRole.FIRST));
        assertEquals(8.5, game.getScoreWithKomi(PlayerRole.SECOND));
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
    }

    @Test
    @DisplayName("Звільнені захопленням перетини враховуються в площі по одному разу")
    void testAreaScoreAfterCaptureDoesNotCountPrisonersSeparately() {
        play(1, 0);
        play(0, 0);
        play(1, 1);
        play(0, 1);
        play(0, 2);
        play(8, 8);
        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertTrue(game.makeMove(GoPass.INSTANCE));

        assertEquals(5.0, game.getScoreWithKomi(PlayerRole.FIRST));
        assertEquals(8.5, game.getScoreWithKomi(PlayerRole.SECOND));
        assertEquals(PlayerRole.SECOND, game.getResult().winner().orElseThrow());
    }

    private void createKoPosition() {
        play(0, 1);
        play(1, 1);
        play(1, 0);
        play(0, 2);
        play(2, 1);
        play(2, 2);
        play(8, 8);
        play(1, 3);
        play(1, 2);
    }

    private void play(int row, int col) {
        Move.Place move = new Move.Place(row, col);
        assertTrue(game.makeMove(move), () -> "Очікувався легальний хід " + move);
    }
}
