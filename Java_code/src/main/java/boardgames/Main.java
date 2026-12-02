package boardgames;

import boardgames.ai.BotStrategy;
import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.session.*;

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
            System.out.println("[b] Грати проти бота");
            System.out.println("[0] Вихід");
            System.out.print("\nВаш вибір: ");

            if (scanner.hasNext("(?i)b")) {
                scanner.next();
                chooseBotGame(registry, scanner);
                continue;
            }
            if (!scanner.hasNextInt()) break;
            int choice = scanner.nextInt();
            if (choice == 0) {
                System.out.println("Дякуємо за гру!");
                break;
            }

            if (choice < 1 || choice > games.size()) {
                System.out.println("Невірний номер, спробуйте ще раз.\n");
                continue;
            }

            GameDescriptor<?> selected = games.get(choice - 1);
            launchDescriptor(selected, scanner);
        }
    }

    private static void chooseBotGame(GameRegistry registry, Scanner scanner) {
        var games = registry.getGames().stream().filter(game -> game.botFactory().isPresent()).toList();
        if (games.isEmpty()) {
            System.out.println("Поки немає ігор із ботом.");
            return;
        }

        System.out.println("\nОберіть гру проти бота");
        for (int i = 0; i < games.size(); i++) {
            System.out.printf("[%d] %s%n", i + 1, games.get(i).title());
        }
        System.out.println("[0] Головне меню");
        while (true) {
            System.out.print("Ваш вибір: ");
            if (!scanner.hasNext()) {
                return;
            }
            if (scanner.hasNextInt()) {
                int choice = scanner.nextInt();
                if (choice == 0) {
                    return;
                }
                if (choice > 0 && choice <= games.size()) {
                    scanner.skip("(?:\\h*\\R)?");
                    launchBotGame(games.get(choice - 1), scanner);
                    return;
                }
            } else {
                scanner.next();
            }
            System.out.println("Невірний номер, спробуйте ще раз.");
        }
    }

    private static <M extends Move> void launchBotGame(GameDescriptor<M> descriptor, Scanner scanner) {
        var bot = descriptor.botFactory().orElseThrow().get();
        runGame(descriptor, scanner, Optional.of(bot));
    }

    private static <M extends Move> void launchDescriptor(GameDescriptor<M> descriptor, Scanner scanner) {
        runGame(descriptor, scanner, Optional.empty());
    }

    private static <M extends Move> void runGame(
            GameDescriptor<M> descriptor, Scanner scanner, Optional<BotStrategy<M>> bot
    ) {
        Game<M> game = descriptor.gameFactory().get();
        BoardRenderer<M> renderer = descriptor.rendererFactory().get();
        MoveParser<M> parser = descriptor.parserFactory().get();
        var first = GameSession.SessionPlayer.human(PlayerRole.FIRST);
        var second = bot.isPresent()
                ? new GameSession.SessionPlayer(PlayerRole.SECOND, "Бот", true)
                : GameSession.SessionPlayer.human(PlayerRole.SECOND);
        GameSession<M> session = new GameSession<>(game, first, second);

        System.out.println("\n-----------------------------------------");
        System.out.println("Гра: " + game.getName());
        System.out.println("Правила: " + game.getRules());
        bot.ifPresent(strategy -> System.out.println("Стратегія бота — " + strategy.getDescription()));
        System.out.println("-----------------------------------------");

        while (!session.isFinished()) {
            renderer.render(game);
            System.out.printf("Хід: %s | Рахунок — %s: %d, %s: %d%n",
                    session.getCurrentPlayer().name(),
                    first.name(), game.getScore(PlayerRole.FIRST),
                    second.name(), game.getScore(PlayerRole.SECOND));

            if (session.getCurrentPlayer().isBot()) {
                Optional<M> move = bot.orElseThrow().chooseMove(game);
                if (move.isEmpty() || !session.executeMove(move.get())) {
                    System.out.println("Бот не зміг виконати легальний хід.");
                    return;
                }
                System.out.println("Хід бота — " + move.get());
                continue;
            }

            Optional<M> moveOpt = parser.parse(scanner);
            if (moveOpt.isEmpty()) {
                System.out.println("Партію завершено або некоректний ввід.\n");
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
            System.out.println("Переміг: " + session.getPlayer(result.winner().orElseThrow()).name());
        }
    }
}
