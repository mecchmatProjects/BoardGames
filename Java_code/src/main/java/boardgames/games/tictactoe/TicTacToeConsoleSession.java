package boardgames.games.tictactoe;

import boardgames.core.GameResult;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.session.GameSession;

import java.io.PrintStream;
import java.util.Scanner;

/**
 * Консольний ігровий цикл для двох гравців.
 */
public class TicTacToeConsoleSession {

    private final TicTacToeGame game;
    private final GameSession<Move.Place> session;
    private final TicTacToeRenderer renderer;
    private final MoveInputParser parser;
    private final Scanner scanner;
    private final PrintStream out;

    public TicTacToeConsoleSession(TicTacToeGame game, Scanner scanner, PrintStream out) {
        this.game = game;
        this.session = new GameSession<>(game);
        this.renderer = new TicTacToeRenderer(out);
        this.parser = new MoveInputParser(game);
        this.scanner = scanner;
        this.out = out;
    }

    /**
     * @return {@code true}, якщо гру завершено (перемога чи нічия);
     *         {@code false}, якщо користувач вийшов або ввід закінчився
     */
    public boolean run() {
        printWelcome();
        while (!session.isFinished()) {
            out.println();
            renderer.render(game);
            if (!playTurn()) {
                out.println("Гру перервано.");
                return false;
            }
        }
        out.println();
        renderer.render(game);
        printResult(session.getResult());
        return true;
    }

    private void printWelcome() {
        out.println("=== " + game.getName() + " ===");
        out.println(game.getRules());
        out.println("Вводьте хід як \"рядок стовпець\" (наприклад: "
                + (game.isInfinite() ? "2 -3" : "2 3")
                + "). Для виходу — \"" + ConsoleCommands.QUIT + "\".");
    }

    /**
     * Запитує хід, доки не буде введено коректний.
     * @return {@code false}, якщо користувач вирішив вийти або ввід закінчився
     */
    private boolean playTurn() {
        PlayerRole player = session.getCurrentTurn();
        while (true) {
            out.printf("%s (%c), ваш хід: ", player.getDefaultName(), TicTacToeRenderer.symbolOf(player));
            if (!scanner.hasNextLine()) {
                return false;
            }
            String line = scanner.nextLine();
            if (ConsoleCommands.isQuit(line)) {
                return false;
            }
            if (tryMakeMove(line)) {
                return true;
            }
        }
    }

    private boolean tryMakeMove(String line) {
        try {
            Move.Place move = parser.parse(line);
            if (session.executeMove(move)) {
                return true;
            }
            out.println("Помилка: ця клітинка вже зайнята.");
        } catch (IllegalArgumentException e) {
            out.println("Помилка: " + e.getMessage());
        }
        return false;
    }

    private void printResult(GameResult result) {
        result.winner().ifPresentOrElse(
                winner -> out.printf("Перемога: %s (%c)!%n",
                        winner.getDefaultName(), TicTacToeRenderer.symbolOf(winner)),
                () -> out.println("Нічия!"));
    }
}
