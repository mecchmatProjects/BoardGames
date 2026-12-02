package boardgames.session;

import boardgames.core.PlayerRole;
import boardgames.games.checkers.CheckersConsoleRenderer;
import boardgames.storage.GameHistoryRepository;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.GameSummary;
import boardgames.storage.GameHistoryRepository.Status;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class GameArchiveConsole {
    private final GameHistoryRepository repository;
    private final GameRegistry registry;
    private final CheckersConsoleRenderer renderer = new CheckersConsoleRenderer();

    public GameArchiveConsole(GameHistoryRepository repository, GameRegistry registry) {
        this.repository = repository;
        this.registry = registry;
    }

    public void run(Scanner scanner) throws SQLException {
        List<GameSummary> games = repository.listGames();
        if (games.isEmpty()) {
            System.out.println("Архів партій порожній.");
            return;
        }

        while (true) {
            System.out.println("\n=== АРХІВ ПАРТІЙ ===");
            for (int i = 0; i < games.size(); i++) {
                GameSummary game = games.get(i);
                System.out.printf("[%d] %s | %s — %s | %s | %s%n",
                        i + 1, game.title(), game.firstPlayer().name(), game.secondPlayer().name(),
                        game.finishedAt(), describeResult(game));
            }
            System.out.println("[0] Головне меню");
            System.out.print("Оберіть партію. ");
            if (!scanner.hasNext()) {
                return;
            }

            int choice;
            try {
                choice = Integer.parseInt(scanner.next());
            } catch (NumberFormatException ignored) {
                System.out.println("Введіть номер партії або 0.");
                continue;
            }
            if (choice == 0) {
                return;
            }
            if (choice < 1 || choice > games.size()) {
                System.out.println("Такого номера партії немає.");
                continue;
            }

            var archive = repository.loadGame(games.get(choice - 1).id());
            if (archive.isPresent()) {
                try {
                    playReplay(archive.get(), scanner);
                } catch (IllegalArgumentException exception) {
                    System.out.println(exception.getMessage());
                }
            } else {
                System.out.println("Збережену партію не знайдено.");
            }
        }
    }

    private void playReplay(ArchivedGame archive, Scanner scanner) {
        CheckersReplay replay = new CheckersReplay(archive, registry);
        GameSummary summary = archive.summary();
        System.out.printf("%n%s | %s%n", summary.title(), describeResult(summary));
        renderStep(replay, summary);

        while (true) {
            System.out.print("[+] Далі  [-] Назад  [0] До архіву. ");
            if (!scanner.hasNext()) {
                return;
            }
            switch (scanner.next()) {
                case "+" -> {
                    if (!replay.next()) {
                        System.out.println("Це останній збережений крок.");
                        continue;
                    }
                }
                case "-" -> {
                    if (!replay.previous()) {
                        System.out.println("Це початкова позиція.");
                        continue;
                    }
                }
                case "0" -> {
                    return;
                }
                default -> {
                    System.out.println("Введіть +, - або 0.");
                    continue;
                }
            }
            renderStep(replay, summary);
        }
    }

    private void renderStep(CheckersReplay replay, GameSummary summary) {
        var game = replay.getGame();
        System.out.printf("%nКрок %d/%d%n", replay.getStep(), replay.getTotalSteps());
        renderer.render(game);
        System.out.printf("Рахунок — %s %d, %s %d%n",
                summary.firstPlayer().name(), game.getScore(PlayerRole.FIRST),
                summary.secondPlayer().name(), game.getScore(PlayerRole.SECOND));
    }

    private String describeResult(GameSummary summary) {
        if (summary.status() == Status.INTERRUPTED) {
            return "Перервана";
        }
        return summary.winner()
                .map(winner -> winner == PlayerRole.FIRST ? summary.firstPlayer() : summary.secondPlayer())
                .map(player -> "Завершена. Переможець — " + player.name())
                .orElse("Завершена. Нічия");
    }
}
