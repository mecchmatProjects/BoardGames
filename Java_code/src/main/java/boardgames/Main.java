package boardgames;

import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckersConsoleParser;
import boardgames.session.*;
import boardgames.storage.GameDatabase;
import boardgames.storage.GameHistoryRepository;
import boardgames.storage.GameHistoryRepository.Status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        GameRegistry registry = GameCatalog.createDefaultRegistry();

        while (true) {
            System.out.println("=========================================");
            System.out.println("    ПЛАТФОРМА НАСТІЛЬНИХ ІГОР   ");
            System.out.println("=========================================");
            System.out.println("Оберіть гру зі списку:");

            var games = registry.getGames();
            for (int i = 0; i < games.size(); i++) {
                var desc = games.get(i);
                System.out.printf("[%d] %s%n", i + 1, desc.title());
                System.out.printf("    Правила: %s%n", desc.description());
            }
            int archiveChoice = games.size() + 1;
            System.out.printf("[%d] Архів партій%n", archiveChoice);
            System.out.println("[0] Вихід");
            System.out.print("\nВаш вибір: ");

            if (!scanner.hasNextInt()) break;
            int choice = scanner.nextInt();
            if (choice == 0) {
                System.out.println("Дякуємо за гру!");
                break;
            }
            if (choice == archiveChoice) {
                openArchive(registry, scanner);
                continue;
            }

            if (choice < 1 || choice > games.size()) {
                System.out.println("Невірний номер, спробуйте ще раз.\n");
                continue;
            }

            GameDescriptor<?> selected = games.get(choice - 1);
            launchDescriptor(selected, scanner);
        }
    }

    private static void openArchive(GameRegistry registry, Scanner scanner) {
        Path file = historyFile();
        if (Files.notExists(file)) {
            System.out.println("Архів партій порожній.");
            return;
        }
        try {
            GameDatabase database = new GameDatabase(file);
            database.initialize();
            new GameArchiveConsole(new GameHistoryRepository(database), registry).run(scanner);
        } catch (SQLException exception) {
            System.out.println("Не вдалося відкрити архів. " + exception.getMessage());
        }
    }

    private static <M extends Move> void launchDescriptor(GameDescriptor<M> descriptor, Scanner scanner) {
        runGame(descriptor, scanner);
    }

    private static <M extends Move> void runGame(GameDescriptor<M> descriptor, Scanner scanner) {
        Instant startedAt = Instant.now();
        Game<M> game = descriptor.gameFactory().get();
        BoardRenderer<M> renderer = descriptor.rendererFactory().get();
        MoveParser<M> parser = descriptor.parserFactory().get();
        GameSession<M> session = new GameSession<>(game);

        System.out.println("\n-----------------------------------------");
        System.out.println("Гра: " + game.getName());
        System.out.println("Правила: " + game.getRules());
        System.out.println("-----------------------------------------");

        while (!session.isFinished()) {
            renderer.render(game);
            System.out.printf("Хід: %s | Рахунок — %s: %d, %s: %d%n",
                    session.getCurrentTurn().getDefaultName(),
                    PlayerRole.FIRST.getDefaultName(), game.getScore(PlayerRole.FIRST),
                    PlayerRole.SECOND.getDefaultName(), game.getScore(PlayerRole.SECOND));

            Optional<M> moveOpt = parser.parse(scanner);
            if (moveOpt.isEmpty()) {
                if (game instanceof AbstractCheckersGame
                        && parser instanceof CheckersConsoleParser checkersParser
                        && checkersParser.isExitRequested()) {
                    System.out.println("Партію перервано.");
                    saveCheckersGame(descriptor.id(), session, startedAt, Instant.now(), Status.INTERRUPTED);
                } else {
                    System.out.println("Партію завершено або некоректний ввід.\n");
                }
                return;
            }

            if (!session.executeMove(moveOpt.get())) {
                System.out.println("Некоректний хід! Спробуйте ще раз.");
            }
        }

        renderer.render(game);
        System.out.println("=== ГРУ ЗАВЕРШЕНО ===");
        var result = session.getResult();
        if (result.isDraw()) {
            System.out.println("Нічия!");
        } else {
            System.out.println("Переміг: " + result.winner().orElseThrow().getDefaultName());
        }
        if (game instanceof AbstractCheckersGame) {
            saveCheckersGame(descriptor.id(), session, startedAt, Instant.now(), Status.COMPLETED);
        }
    }

    private static void saveCheckersGame(
            String gameType, GameSession<?> session, Instant startedAt, Instant finishedAt, Status status
    ) {
        Path file = historyFile();
        try {
            Files.createDirectories(file.getParent());
            GameDatabase database = new GameDatabase(file);
            database.initialize();
            var repository = new GameHistoryRepository(database);
            var id = repository.saveCheckersGame(gameType, session, startedAt, finishedAt, status);
            System.out.println("Партію збережено. ID " + id);
        } catch (IOException | SQLException exception) {
            System.out.println("Не вдалося зберегти партію. " + exception.getMessage());
        }
    }

    private static Path historyFile() {
        Path defaultFile = Path.of(System.getProperty("user.home"), ".boardgames", "games.sqlite");
        return Path.of(System.getProperty("boardgames.history.path", defaultFile.toString()))
                .toAbsolutePath().normalize();
    }
}
