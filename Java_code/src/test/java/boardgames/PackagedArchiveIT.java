package boardgames;

import boardgames.session.GameCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackagedArchiveIT {
    @TempDir
    Path directory;

    @Test
    void savesAndReplaysCheckersWithJavaJar() throws Exception {
        String saved = runJar("1\n5 0 4 1\n-1\n0\n");
        assertTrue(saved.contains("Партію збережено."), saved);

        int archiveChoice = GameCatalog.createDefaultRegistry().getGames().size() + 1;
        String replay = runJar(archiveChoice + "\n1\n+\n0\n0\n0\n");
        assertTrue(replay.contains("Перервана"), replay);
        assertTrue(replay.contains("Крок 1/1"), replay);
    }

    @Test
    void savesCompletedGoAndReplaysBothPasses() throws Exception {
        int goChoice = menuChoice("go");
        String saved = runJar(goChoice + "\n0 0\n8 8\nпас\nпас\n0\n");
        assertTrue(saved.contains("Партію збережено."), saved);

        int archiveChoice = GameCatalog.createDefaultRegistry().getGames().size() + 1;
        String replay = runJar(archiveChoice + "\n1\n+\n+\n+\n+\n-\n0\n0\n0\n");
        assertTrue(replay.contains("Го (9×9)"), replay);
        assertTrue(replay.contains("Крок 4/4"), replay);
        assertTrue(replay.contains("Фінальний рахунок з комі — чорні 1,0, білі 8,5"), replay);
        assertEquals(2, replay.split("Крок 3/4", -1).length - 1, replay);
    }

    @Test
    void savesInterruptedGoAgainstBot() throws Exception {
        var botGames = GameCatalog.createDefaultRegistry().getGames().stream()
                .filter(game -> game.botFactory().isPresent())
                .map(game -> game.id())
                .toList();
        int goChoice = botGames.indexOf("go") + 1;
        String saved = runJar("b\n" + goChoice + "\n0 0\n-1\n0\n");
        assertTrue(saved.contains("Хід бота"), saved);
        assertTrue(saved.contains("Партію збережено."), saved);

        int archiveChoice = GameCatalog.createDefaultRegistry().getGames().size() + 1;
        String replay = runJar(archiveChoice + "\n1\n+\n+\n0\n0\n0\n");
        assertTrue(replay.contains("Гравець 1 — Бот"), replay);
        assertTrue(replay.contains("Перервана"), replay);
        assertTrue(replay.contains("Крок 2/2"), replay);
    }

    @Test
    void savesAllTenModesInOneArchiveAndReplaysTheirMoves() throws Exception {
        String sessions = menuChoice("checkers-classic") + "\n5 0 4 1\n-1\n"
                + menuChoice("checkers-english") + "\n5 0 4 1\n-1\n"
                + menuChoice("checkers-international") + "\n6 1 5 0\n-1\n"
                + menuChoice("go") + "\n0 0\n-1\n"
                + menuChoice("dots") + "\n7 7\nfinish\n"
                + menuChoice("renju") + "\n7 7\n-1\n"
                + menuChoice("tictactoe-classic") + "\n1 1\n2 1\n1 2\n2 2\n1 3\n"
                + menuChoice("tictactoe-medium") + "\n8 8\n-1\n"
                + menuChoice("tictactoe-large") + "\n10 10\nq\n"
                + menuChoice("tictactoe-infinite") + "\n-1 -1\nq\n0\n";
        String saved = runJar(sessions);
        assertEquals(10, saved.split("Партію збережено\\.", -1).length - 1, saved);

        int gameCount = GameCatalog.createDefaultRegistry().getGames().size();
        var choices = new StringBuilder().append(gameCount + 1).append('\n');
        for (int index = 1; index <= gameCount; index++) {
            choices.append(index).append("\n+\n+\n+\n+\n+\n0\n");
        }
        String replay = runJar(choices.append("0\n0\n").toString());
        assertEquals(10, replay.split("Крок 0/", -1).length - 1, replay);
        assertEquals(8, replay.split("Крок 1/1", -1).length - 1, replay);
        assertTrue(replay.contains("Крок 2/2"), replay);
        assertTrue(replay.contains("Крок 5/5"), replay);
        assertTrue(replay.contains("  -1   .  .  X"), replay);
        assertTrue(replay.contains("Хрестики-нулики (нескінченне поле)"), replay);
    }

    private int menuChoice(String id) {
        var gameIds = GameCatalog.createDefaultRegistry().getGames().stream()
                .map(game -> game.id())
                .toList();
        return gameIds.indexOf(id) + 1;
    }

    private String runJar(String input) throws Exception {
        Path inputFile = Files.createTempFile(directory, "input-", ".txt");
        Path outputFile = Files.createTempFile(directory, "output-", ".txt");
        Files.writeString(inputFile, input, UTF_8);

        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(
                java,
                "-Dfile.encoding=UTF-8",
                "-Dstdout.encoding=UTF-8",
                "-Dstdin.encoding=UTF-8",
                "-Dboardgames.history.path=" + directory.resolve("games.sqlite"),
                "-jar", System.getProperty("boardgames.jar"))
                .redirectInput(inputFile.toFile())
                .redirectOutput(outputFile.toFile())
                .redirectErrorStream(true)
                .start();
        try {
            assertTrue(process.waitFor(10, TimeUnit.SECONDS), "Запуск JAR не завершився за 10 секунд.");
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