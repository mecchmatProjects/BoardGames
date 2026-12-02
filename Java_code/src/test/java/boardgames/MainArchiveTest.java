package boardgames;

import boardgames.core.PlayerRole;
import boardgames.session.GameCatalog;
import boardgames.storage.GameDatabase;
import boardgames.storage.GameHistoryRepository;
import boardgames.storage.GameHistoryRepository.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class MainArchiveTest {
    @TempDir
    Path directory;

    @Test
    void savesAndReplaysInterruptedGameAfterRestart() throws Exception {
        String saved = runMain("""
                2
                5 6 4 5
                5 6 4 5
                2 3 3 2
                4 5 3 6
                2 7 4 5
                -1
                0
                """);
        assertTrue(saved.contains("Некоректний хід!"));
        assertTrue(saved.contains("Партію перервано."));
        assertTrue(saved.contains("Партію збережено."));

        String replay = runMain(archiveMenuInput() + """
                q
                9
                1
                -
                +
                +
                +
                +
                +
                -
                0
                0
                0
                """);
        assertTrue(replay.contains("Перервана"));
        assertTrue(replay.contains("Введіть номер партії або 0."));
        assertTrue(replay.contains("Такого номера партії немає."));
        assertTrue(replay.contains("Це початкова позиція."));
        assertTrue(replay.contains("Це останній збережений крок."));
        var steps = Pattern.compile("Крок (\\d+/\\d+)").matcher(replay).results()
                .map(match -> match.group(1)).toList();
        assertEquals(List.of("0/4", "1/4", "2/4", "3/4", "4/4", "3/4"), steps);
        assertTrue(replay.contains("Рахунок — Гравець 1 0, Гравець 2 1"));
        assertTrue(replay.substring(replay.lastIndexOf("Крок 3/4"))
                .contains("Рахунок — Гравець 1 0, Гравець 2 0"));
        assertTrue(replay.contains("Дякуємо за гру!"));

        var archive = repository();
        var games = archive.listGames();
        assertEquals(1, games.size());
        assertEquals(Status.INTERRUPTED, games.get(0).status());
        assertTrue(games.get(0).winner().isEmpty());
        assertEquals(4, archive.loadGame(games.get(0).id()).orElseThrow().moves().size());
    }

    @Test
    void replaysCompletedGameWithCaptureChainAndArchivedResult() throws Exception {
        try (var gameInput = getClass().getResourceAsStream("/checkers/finished-english-game.txt")) {
            assertNotNull(gameInput);
            assertTrue(runMain(new String(gameInput.readAllBytes(), UTF_8)).contains("Партію збережено."));
        }

        var archive = repository();
        var saved = archive.loadGame(archive.listGames().get(0).id()).orElseThrow();
        assertEquals(Status.COMPLETED, saved.summary().status());
        assertEquals(Optional.of(PlayerRole.FIRST), saved.summary().winner());
        assertEquals(44, saved.moves().size());
        assertEquals(PlayerRole.SECOND, saved.moves().get(23).player());
        assertEquals(PlayerRole.SECOND, saved.moves().get(24).player());

        String replay = runMain(archiveMenuInput() + "1\n" + "+\n".repeat(44) + "-\n0\n0\n0\n");
        assertTrue(replay.contains("Завершена. Переможець — Гравець 1"));
        int finalStep = replay.indexOf("Крок 44/44");
        assertTrue(finalStep >= 0);
        String finalPosition = replay.substring(finalStep);
        assertTrue(finalPosition.contains("Рахунок — Гравець 1 11, Гравець 2 7"));
        assertTrue(finalPosition.contains("Крок 43/44"));
        assertEquals(1, archive.listGames().size());
    }

    @Test
    void emptyArchiveReturnsToMenuWithoutCreatingDatabase() throws Exception {
        String output = runMain(archiveMenuInput() + "0\n");
        assertTrue(output.contains("Архів партій порожній."));
        assertTrue(output.contains("Дякуємо за гру!"));
        assertFalse(Files.exists(databaseFile()));
    }

    @Test
    void endOfInputDoesNotArchiveAnUnfinishedGame() throws Exception {
        String output = runMain("1\n5 0 4 1\n");
        assertFalse(output.contains("Партію збережено."));
        assertFalse(Files.exists(databaseFile()));
    }

    private GameHistoryRepository repository() {
        return new GameHistoryRepository(new GameDatabase(databaseFile()));
    }

    private static String archiveMenuInput() {
        return (GameCatalog.createDefaultRegistry().getGames().size() + 1) + "\n";
    }

    private Path databaseFile() {
        return directory.resolve("games.sqlite");
    }

    private String runMain(String input) throws Exception {
        Path inputFile = Files.createTempFile(directory, "input-", ".txt");
        Path outputFile = Files.createTempFile(directory, "output-", ".txt");
        Files.writeString(inputFile, input, UTF_8);

        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Process process = new ProcessBuilder(
                java,
                "-Dfile.encoding=UTF-8",
                "-Dstdout.encoding=UTF-8",
                "-Dstdin.encoding=UTF-8",
                "-Dboardgames.history.path=" + databaseFile(),
                "-cp", classpath,
                "boardgames.Main")
                .redirectInput(inputFile.toFile())
                .redirectErrorStream(true)
                .redirectOutput(outputFile.toFile())
                .start();
        try {
            assertTrue(process.waitFor(10, TimeUnit.SECONDS), "Програма не завершилася після останньої команди.");
            String output = Files.readString(outputFile, UTF_8);
            assertEquals(0, process.exitValue(), output);
            return output;
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            }
        }
    }
}