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
        assertEquals(81, moves.size());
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
        assertEquals(79, game.getLegalMoves().size());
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
        assertEquals(80, game.getLegalMoves().size());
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

    private void play(int row, int col) {
        Move.Place move = new Move.Place(row, col);
        assertTrue(game.makeMove(move), () -> "Очікувався легальний хід " + move);
    }
}
