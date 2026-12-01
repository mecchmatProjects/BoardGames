package boardgames;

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
            System.out.println("[0] Вихід");
            System.out.print("\nВаш вибір: ");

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

            // Парсери, які читають цілий рядок, мають почати з першого ходу.
            scanner.skip("(?:\\h*\\R)?");
            GameDescriptor<?> selected = games.get(choice - 1);
            launchDescriptor(selected, scanner);
        }
    }

    private static <M extends Move> void launchDescriptor(GameDescriptor<M> descriptor, Scanner scanner) {
        runGame(descriptor, scanner);
    }

    private static <M extends Move> void runGame(GameDescriptor<M> descriptor, Scanner scanner) {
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
            System.out.println("Переміг: " + result.winner().orElseThrow().getDefaultName());
        }
    }
}
