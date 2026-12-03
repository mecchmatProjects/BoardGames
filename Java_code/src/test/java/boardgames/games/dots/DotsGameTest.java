package boardgames.games.dots;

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
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

public class DotsGameTest {
    private DotsGame game;

    @BeforeEach
    void setUp() {
        game = new DotsGame(10);
    }

    @Test
    @DisplayName("Початковий стан: черга першого, рахунок 0:0, гра триває")
    void testInitialState() {
        assertEquals("Точки", game.getName());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
        assertEquals(0, game.getScore(PlayerRole.FIRST));
        assertEquals(0, game.getScore(PlayerRole.SECOND));
        assertFalse(game.getResult().isFinished());
        assertEquals(100, game.getLegalMoves().size());
    }

    @Test
    @DisplayName("Валідація конструктора та некоректних ходів (null, зайнята клітинка, межі поля)")
    void testValidationAndInvalidMoves() {
        assertThrows(IllegalArgumentException.class, () -> new DotsGame(2));
        assertThrows(IllegalArgumentException.class, () -> new DotsGame(0));
        assertThrows(IllegalArgumentException.class, () -> new DotsGame(-5));

        assertFalse(game.makeMove(null));
        assertFalse(game.makeMove(new Move.Place(null)));
        assertFalse(game.makeMove(new Move.Place(new Coordinate(-1, 0))));
        assertFalse(game.makeMove(new Move.Place(new Coordinate(10, 10))));

        Coordinate c = new Coordinate(4, 4);
        assertTrue(game.makeMove(new Move.Place(c)));
        assertFalse(game.makeMove(new Move.Place(c)));
        assertEquals(1, game.getMoveHistory().size());
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
    }

    @Test
    @DisplayName("BFS-захоплення: оточення ворожої точки приносить очко та фарбує вузол")
    void testCaptureSurroundedEnemyDot() {
        game.makeMove(new Move.Place(new Coordinate(1, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(2, 2))); // SECOND (жертва)

        game.makeMove(new Move.Place(new Coordinate(3, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(8, 8))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(8, 9))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 3))); // FIRST замикає контур

        assertEquals(1, game.getScore(PlayerRole.FIRST));
        assertEquals(PlayerRole.FIRST, game.getBoard().get(new Coordinate(2, 2)).orElseThrow());
    }

    @Test
    @DisplayName("Оточення області з порожніми клітинками: бали лише за точки суперника, порожні не фарбуються")
    void testSurroundedAreaWithEmptyCellsInside() {
        game.makeMove(new Move.Place(new Coordinate(1, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(2, 2))); // SECOND (жертва)

        game.makeMove(new Move.Place(new Coordinate(1, 3))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 0))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(3, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 1))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(3, 3))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 2))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 3))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 4))); // FIRST замикає область

        assertEquals(1, game.getScore(PlayerRole.FIRST));
        assertEquals(PlayerRole.FIRST, game.getBoard().get(new Coordinate(2, 2)).orElseThrow());
        assertTrue(game.getBoard().get(new Coordinate(2, 3)).isEmpty());
    }

    @Test
    @DisplayName("Захоплення групи з кількох зв'язних точок суперника")
    void testCaptureConnectedGroupOfEnemyDots() {
        game.makeMove(new Move.Place(new Coordinate(1, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(2, 2))); // SECOND 1

        game.makeMove(new Move.Place(new Coordinate(1, 3))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(2, 3))); // SECOND 2

        game.makeMove(new Move.Place(new Coordinate(3, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 0))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(3, 3))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 1))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 2))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 4))); // FIRST замикає групу

        assertEquals(2, game.getScore(PlayerRole.FIRST));
        assertEquals(PlayerRole.FIRST, game.getBoard().get(new Coordinate(2, 2)).orElseThrow());
        assertEquals(PlayerRole.FIRST, game.getBoard().get(new Coordinate(2, 3)).orElseThrow());
    }

    @Test
    @DisplayName("Самозахват: гравець ставить точку в уже замкнений контур суперника")
    void testSelfCaptureInsideEnemyLoop() {
        game.makeMove(new Move.Place(new Coordinate(1, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 0))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(3, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 1))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 2))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(2, 3))); // FIRST

        assertTrue(game.makeMove(new Move.Place(new Coordinate(2, 2))));

        assertEquals(1, game.getScore(PlayerRole.FIRST));
        assertEquals(PlayerRole.FIRST, game.getBoard().get(new Coordinate(2, 2)).orElseThrow());
    }

    @Test
    @DisplayName("Точки біля краю дошки не вважаються оточеними")
    void testEdgeDotsNotCaptured() {
        game.makeMove(new Move.Place(new Coordinate(1, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(0, 1))); // SECOND (на краю)

        game.makeMove(new Move.Place(new Coordinate(0, 0))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 9))); // SECOND

        game.makeMove(new Move.Place(new Coordinate(0, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(9, 8))); // SECOND

        assertEquals(0, game.getScore(PlayerRole.FIRST));
    }

    @Test
    @DisplayName("Дострокове завершення гри за поточним рахунком через finishGame()")
    void testEarlyFinishGameByScore() {
        game.makeMove(new Move.Place(new Coordinate(1, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(2, 2))); // SECOND
        game.makeMove(new Move.Place(new Coordinate(3, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(8, 8))); // SECOND
        game.makeMove(new Move.Place(new Coordinate(2, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(8, 9))); // SECOND
        game.makeMove(new Move.Place(new Coordinate(2, 3))); // FIRST -> рахунок 1:0

        game.finishGame();

        assertTrue(game.getResult().isFinished());
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
        assertFalse(game.makeMove(new Move.Place(new Coordinate(5, 5))));
    }

    @Test
    @DisplayName("Завершення гри на дошці 3x3 та заборона ходів після завершення")
    void testGameFinishOnFullBoardAndRejectMovesAfterFinish() {
        DotsGame smallGame = new DotsGame(3);
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(0, 1)))); // FIRST
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(1, 1)))); // SECOND
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(1, 0)))); // FIRST
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(0, 0)))); // SECOND
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(1, 2)))); // FIRST
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(0, 2)))); // SECOND
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(2, 1)))); // FIRST -> захоплює (1,1)
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(2, 0)))); // SECOND
        assertTrue(smallGame.makeMove(new Move.Place(new Coordinate(2, 2)))); // FIRST (9-й хід)

        assertTrue(smallGame.getResult().isFinished());
        assertEquals(PlayerRole.FIRST, smallGame.getResult().winner().orElseThrow());
        assertTrue(smallGame.getLegalMoves().isEmpty());
        assertFalse(smallGame.makeMove(new Move.Place(new Coordinate(1, 1))));
    }

    @Test
    @DisplayName("DotsConsoleRenderer і DotsConsoleParser працюють коректно")
    void testRendererAndParser() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DotsConsoleRenderer renderer = new DotsConsoleRenderer(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class, () -> renderer.render(null));

        game.makeMove(new Move.Place(new Coordinate(0, 0)));
        renderer.render(game);
        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("R"));
        assertTrue(output.contains("+"));

        DotsConsoleParser parser = new DotsConsoleParser();
        assertEquals(new Coordinate(2, 5), parser.parse(new Scanner("2 q\n2\n2 5\n")).orElseThrow().getTo());
        assertTrue(parser.parse(new Scanner("-1\n")).isEmpty());
    }

    @Test
    @DisplayName("Команда finish у парсері та рушії завершує гру за поточним рахунком")
    void testFinishCommandCompletesGameWithCurrentScore() {
        // Перший гравець захоплює 1 точку
        game.makeMove(new Move.Place(new Coordinate(1, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(2, 2))); // SECOND
        game.makeMove(new Move.Place(new Coordinate(3, 2))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(8, 8))); // SECOND
        game.makeMove(new Move.Place(new Coordinate(2, 1))); // FIRST
        game.makeMove(new Move.Place(new Coordinate(8, 9))); // SECOND
        game.makeMove(new Move.Place(new Coordinate(2, 3))); // FIRST (захоплення)

        DotsConsoleParser parser = new DotsConsoleParser();
        try (Scanner scanner = new Scanner("finish\n")) {
            Move.Place move = parser.parse(scanner).orElseThrow();
            assertEquals(DotsGame.FINISH_MOVE, move);
            assertTrue(game.makeMove(move));
        }

        assertTrue(game.getResult().isFinished());
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
    }

    @Test
    @DisplayName("Вичерпання часу таймера автоматично завершує партію за поточним рахунком")
    void testTimerExpirationFinishesGame() throws InterruptedException {
        DotsGame timedGame = new DotsGame(10, Duration.ofMillis(40));
        assertFalse(timedGame.getResult().isFinished());

        Thread.sleep(60);

        assertTrue(timedGame.isTimeExpired());
        assertTrue(timedGame.getResult().isFinished());
        assertTrue(timedGame.getResult().isDraw());
        assertFalse(timedGame.makeMove(new Move.Place(new Coordinate(0, 0))));
    }
}
