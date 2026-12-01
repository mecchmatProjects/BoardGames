package boardgames.games.renju;

import boardgames.core.Coordinate;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

public class RenjuGameTest {
    private RenjuGame game;

    @BeforeEach
    void setUp() {
        game = new RenjuGame();
    }

    @Test
    @DisplayName("Початковий стан: дошка 15x15, хід першого гравця, гра триває, рахунок 0:0")
    void testInitialState() {
        assertEquals("Рендзю (Гомоку 5 в ряд)", game.getName());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
        assertFalse(game.getResult().isFinished());
        assertEquals(15 * 15, game.getLegalMoves().size());
        assertEquals(0, game.getScore(PlayerRole.FIRST));
        assertEquals(0, game.getScore(PlayerRole.SECOND));
    }

    @Test
    @DisplayName("Конструктор відхиляє розмір дошки менше 5")
    void testConstructorRejectsSmallSize() {
        assertThrows(IllegalArgumentException.class, () -> new RenjuGame(4));
        assertThrows(IllegalArgumentException.class, () -> new RenjuGame(0));
        assertThrows(IllegalArgumentException.class, () -> new RenjuGame(-3));
    }

    @Test
    @DisplayName("makeMove встановлює камінь і перемикає чергу")
    void testMakeMoveValid() {
        Coordinate c = new Coordinate(7, 7);
        assertTrue(game.makeMove(new Move.Place(c)));
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
        assertEquals(1, game.getMoveHistory().size());
    }

    @Test
    @DisplayName("makeMove відхиляє null, Move.Place(null), вихід за межі та зайняту клітинку")
    void testMakeMoveInvalidInputs() {
        assertFalse(game.makeMove(null));
        assertFalse(game.makeMove(new Move.Place(null)));
        assertFalse(game.makeMove(new Move.Place(new Coordinate(-1, 0))));
        assertFalse(game.makeMove(new Move.Place(new Coordinate(15, 15))));

        Coordinate c = new Coordinate(7, 7);
        assertTrue(game.makeMove(new Move.Place(c)));
        assertFalse(game.makeMove(new Move.Place(c)));
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
    }

    @Test
    @DisplayName("Горизонтальна перемога: 5 каменів поспіль приносять перемогу та 1 бал")
    void testHorizontalWin() {
        for (int col = 0; col < 4; col++) {
            assertTrue(game.makeMove(new Move.Place(new Coordinate(7, col))));
            assertTrue(game.makeMove(new Move.Place(new Coordinate(8, col))));
        }
        assertTrue(game.makeMove(new Move.Place(new Coordinate(7, 4))));

        assertTrue(game.getResult().isFinished());
        assertTrue(game.getResult().isWin());
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
        assertEquals(1, game.getScore(PlayerRole.FIRST));
        assertEquals(0, game.getScore(PlayerRole.SECOND));
    }

    @Test
    @DisplayName("Вертикальна перемога другого гравця")
    void testVerticalWin() {
        game.makeMove(new Move.Place(new Coordinate(0, 0))); // FIRST зайвий хід
        for (int row = 0; row < 4; row++) {
            assertTrue(game.makeMove(new Move.Place(new Coordinate(row, 5)))); // SECOND
            assertTrue(game.makeMove(new Move.Place(new Coordinate(row, 6)))); // FIRST
        }
        assertTrue(game.makeMove(new Move.Place(new Coordinate(4, 5))));     // SECOND 5-й у стовпці

        assertTrue(game.getResult().isFinished());
        assertEquals(PlayerRole.SECOND, game.getResult().winner().orElseThrow());
        assertEquals(0, game.getScore(PlayerRole.FIRST));
        assertEquals(1, game.getScore(PlayerRole.SECOND));
    }

    @Test
    @DisplayName("Головна діагональна перемога першого гравця")
    void testMainDiagonalWin() {
        for (int i = 0; i < 4; i++) {
            game.makeMove(new Move.Place(new Coordinate(i, i)));
            game.makeMove(new Move.Place(new Coordinate(i, i + 1)));
        }
        game.makeMove(new Move.Place(new Coordinate(4, 4)));

        assertTrue(game.getResult().isFinished());
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
    }

    @Test
    @DisplayName("Побічна діагональна перемога першого гравця")
    void testAntiDiagonalWin() {
        for (int i = 0; i < 4; i++) {
            assertTrue(game.makeMove(new Move.Place(new Coordinate(i, 4 - i)))); // FIRST: (0,4),(1,3),(2,2),(3,1)
            assertTrue(game.makeMove(new Move.Place(new Coordinate(i, 0))));     // SECOND
        }
        assertTrue(game.makeMove(new Move.Place(new Coordinate(4, 0))));         // FIRST: (4,0)

        assertTrue(game.getResult().isFinished());
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
    }

    @Test
    @DisplayName("Після завершення гри нові ходи заборонені, а стан не змінюється")
    void testMovesRejectedAfterGameFinished() {
        for (int col = 0; col < 4; col++) {
            game.makeMove(new Move.Place(new Coordinate(0, col)));
            game.makeMove(new Move.Place(new Coordinate(1, col)));
        }
        game.makeMove(new Move.Place(new Coordinate(0, 4))); // перемога FIRST

        assertTrue(game.getResult().isFinished());
        assertTrue(game.getLegalMoves().isEmpty());
        assertFalse(game.makeMove(new Move.Place(new Coordinate(5, 5))));
        assertEquals(9, game.getMoveHistory().size());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
    }

    @Test
    @DisplayName("Нічия при заповненні всієї дошки 5x5 без лінії з 5 фішок")
    void testDrawOnFullBoard() {
        RenjuGame smallGame = new RenjuGame(5);
        // Шаблон заповнення 5x5 без жодної лінії з 5 однакових символів по рядках, стовпцях і діагоналях:
        // X X O O X
        // O O X X O
        // X X O O X
        // O O X X O
        // X O X O X
        int[][] firstMoves = {
                {0, 0}, {0, 1}, {0, 4},
                {1, 2}, {1, 3},
                {2, 0}, {2, 1}, {2, 4},
                {3, 2}, {3, 3},
                {4, 0}, {4, 2}, {4, 4}
        };
        int[][] secondMoves = {
                {0, 2}, {0, 3},
                {1, 0}, {1, 1}, {1, 4},
                {2, 2}, {2, 3},
                {3, 0}, {3, 1}, {3, 4},
                {4, 1}, {4, 3}
        };

        for (int i = 0; i < secondMoves.length; i++) {
            assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(firstMoves[i][0], firstMoves[i][1]))));
            assertFalse(smallGame.getResult().isFinished());
            assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(secondMoves[i][0], secondMoves[i][1]))));
            assertFalse(smallGame.getResult().isFinished());
        }
        // 25-й фінальний хід першого гравця
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(firstMoves[12][0], firstMoves[12][1]))));

        assertTrue(smallGame.getResult().isFinished());
        assertTrue(smallGame.getResult().isDraw());
        assertTrue(smallGame.getResult().winner().isEmpty());
        assertEquals(0, smallGame.getScore(PlayerRole.FIRST));
        assertEquals(0, smallGame.getScore(PlayerRole.SECOND));
    }

    @Test
    @DisplayName("RenjuConsoleRenderer коректно малює поле і кидає виняток на null")
    void testRendererValidationAndOutput() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        RenjuConsoleRenderer renderer = new RenjuConsoleRenderer(new PrintStream(buffer, true, StandardCharsets.UTF_8));

        assertThrows(IllegalArgumentException.class, () -> renderer.render(null));

        game.makeMove(new Move.Place(new Coordinate(0, 0)));
        renderer.render(game);
        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("X"));
        assertTrue(output.contains("."));
    }

    @Test
    @DisplayName("RenjuConsoleParser парсить координати та повертає empty при -1")
    void testConsoleParser() {
        RenjuConsoleParser parser = new RenjuConsoleParser();
        assertEquals(new Coordinate(3, 4), parser.parse(new Scanner("3 4\n")).orElseThrow().getTo());
        assertTrue(parser.parse(new Scanner("-1\n")).isEmpty());
    }
}
