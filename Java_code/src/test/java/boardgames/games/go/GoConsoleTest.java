package boardgames.games.go;

import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.session.GameCatalog;
import boardgames.session.GameSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class GoConsoleTest {
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);
    private final GoConsoleParser parser = new GoConsoleParser(out);

    @Test
    @DisplayName("Парсер повторює запит після помилки й читає кожен хід з окремого рядка")
    void testRetriesAfterInvalidInput() {
        try (Scanner scanner = new Scanner("\n2\n3 q\n9 0\n0 -1\n1 2 3\n  0\t8  \n")) {
            assertEquals(new Move.Place(0, 8), parser.parse(scanner).orElseThrow());
        }

        String transcript = output.toString(StandardCharsets.UTF_8);
        assertEquals(7, transcript.split("Введіть рядок і стовпець", -1).length - 1);
        assertEquals(6, transcript.split("Некоректний ввід", -1).length - 1);
    }

    @Test
    @DisplayName("Команди пас і pass завершують партію після двох пасів")
    void testPassCommands() {
        GameSession<Move> session = new GameSession<>(new GoGame());
        try (Scanner scanner = new Scanner("  ПАС  \npass\n")) {
            assertTrue(session.executeMove(parser.parse(scanner).orElseThrow()));
            assertFalse(session.isFinished());
            assertTrue(session.executeMove(parser.parse(scanner).orElseThrow()));
            assertTrue(session.isFinished());
            assertEquals(PlayerRole.SECOND, session.getResult().winner().orElseThrow());
        }
    }

    @Test
    @DisplayName("Команда виходу й кінець вводу повертають порожній результат")
    void testExitAndEndOfInput() {
        try (Scanner scanner = new Scanner(" -1 \n0 0\n")) {
            assertTrue(parser.parse(scanner).isEmpty());
            assertEquals("0 0", scanner.nextLine());
        }
        try (Scanner scanner = new Scanner("")) {
            assertTrue(parser.parse(scanner).isEmpty());
        }
    }

    @Test
    @DisplayName("Координата поза діапазоном int не заважає прочитати наступний хід")
    void testIntegerOverflowWithWindowsLineEndings() {
        try (Scanner scanner = new Scanner("2147483648 0\r\n8 0\r\nPaSs\r\n")) {
            assertEquals(new Move.Place(8, 0), parser.parse(scanner).orElseThrow());
            assertSame(GoPass.INSTANCE, parser.parse(scanner).orElseThrow());
        }

        assertEquals(1, output.toString(StandardCharsets.UTF_8)
                .split("Некоректний ввід", -1).length - 1);
    }

    @Test
    @DisplayName("Парсер завершує читання, якщо після помилки закінчився ввід")
    void testEndOfInputAfterInvalidLine() {
        try (Scanner scanner = new Scanner("7")) {
            assertTrue(parser.parse(scanner).isEmpty());
        }

        assertTrue(output.toString(StandardCharsets.UTF_8).contains("Некоректний ввід"));
    }

    @Test
    @DisplayName("Консоль показує координати, камені та фінальний рахунок з комі")
    void testRendersBoardAndFinalScore() {
        GoGame game = new GoGame();
        assertTrue(game.makeMove(new Move.Place(0, 0)));
        assertTrue(game.makeMove(new Move.Place(8, 8)));
        GoConsoleRenderer renderer = new GoConsoleRenderer(out);

        renderer.render(game);
        String board = output.toString(StandardCharsets.UTF_8);
        assertTrue(board.contains("   0 1 2 3 4 5 6 7 8"));
        assertTrue(board.contains("0  B · · · · · · · ·"));
        assertTrue(board.contains("8  · · · · · · · · W"));
        assertFalse(board.contains("Фінальний рахунок"));

        output.reset();
        assertTrue(game.makeMove(GoPass.INSTANCE));
        assertTrue(game.makeMove(GoPass.INSTANCE));
        renderer.render(game);
        assertTrue(output.toString(StandardCharsets.UTF_8).contains("чорні 1,0, білі 8,5"));
    }

    @Test
    @DisplayName("Каталог підключає консольні компоненти Го та створює нову партію при кожному запуску")
    void testCatalogCreatesIndependentGames() {
        var descriptor = GameCatalog.createDefaultRegistry().getGames().stream()
                .filter(game -> game.id().equals("go"))
                .findFirst()
                .orElseThrow();
        assertInstanceOf(GoConsoleParser.class, descriptor.parserFactory().get());
        assertInstanceOf(GoConsoleRenderer.class, descriptor.rendererFactory().get());

        GoGame firstGame = assertInstanceOf(GoGame.class, descriptor.gameFactory().get());
        assertTrue(firstGame.makeMove(new Move.Place(0, 0)));

        GoGame newGame = assertInstanceOf(GoGame.class, descriptor.gameFactory().get());
        assertTrue(newGame.isValidMove(new Move.Place(0, 0)));
        assertEquals(PlayerRole.FIRST, newGame.getCurrTurn());
        assertFalse(newGame.getResult().isFinished());
    }
}
