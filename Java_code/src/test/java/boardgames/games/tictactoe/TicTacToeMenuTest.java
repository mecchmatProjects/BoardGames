package boardgames.games.tictactoe;

import boardgames.Main;
import boardgames.session.GameCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicTacToeMenuTest {
    @TempDir
    Path directory;

    @Test
    void playsFromSharedMenuAndReturnsAfterWinningOrQuitting() {
        String input = menuChoice("tictactoe-classic") + """
                a b
                1 1
                1 1
                2 1
                1 2
                2 2
                1 3
                """ + menuChoice("tictactoe-infinite") + """
                -1 -1
                q
                0
                """;

        var originalIn = System.in;
        var originalOut = System.out;
        String property = "boardgames.history.path";
        String originalHistoryPath = System.getProperty(property);
        var output = new ByteArrayOutputStream();
        try (var stream = new PrintStream(output, true, UTF_8)) {
            System.setIn(new ByteArrayInputStream(input.getBytes(UTF_8)));
            System.setOut(stream);
            System.setProperty(property, directory.resolve("games.sqlite").toString());
            Main.main(new String[0]);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
            if (originalHistoryPath == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, originalHistoryPath);
            }
        }

        String result = output.toString(UTF_8);
        assertTrue(result.contains("не ціле число"));
        assertTrue(result.contains("Некоректний хід!"));
        assertTrue(result.contains("Переміг: Гравець 1"));
        assertTrue(result.contains("на нескінченне поле"));
        assertTrue(result.contains("  -1   .  .  X"));
        assertTrue(result.contains("Дякуємо за гру!"));
    }

    private static String menuChoice(String id) {
        var games = GameCatalog.createDefaultRegistry().getGames();
        for (int i = 0; i < games.size(); i++) {
            if (games.get(i).id().equals(id)) {
                return (i + 1) + "\n";
            }
        }
        throw new AssertionError("Гру не зареєстровано: " + id);
    }
}
