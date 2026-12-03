package boardgames.games.tictactoe;

import boardgames.core.Move;
import boardgames.session.MoveParser;

import java.io.PrintStream;
import java.util.Optional;
import java.util.Scanner;

public class TicTacToeConsoleParser implements MoveParser<Move.Place> {
    private final MoveInputParser parser;
    private final String example;
    private final PrintStream out;
    private boolean exitRequested;

    public TicTacToeConsoleParser(GameMode mode) {
        parser = new MoveInputParser(mode.getSize());
        example = mode.isInfinite() ? "2 -3" : "2 3";
        out = System.out;
    }

    @Override
    public boolean isExitRequested() {
        return exitRequested;
    }

    @Override
    public Optional<Move.Place> parse(Scanner scanner) {
        exitRequested = false;
        printPrompt();
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (line.equals("-1") || ConsoleCommands.isQuit(line)) {
                exitRequested = true;
                return Optional.empty();
            }
            if (line.isEmpty()) {
                continue;
            }
            try {
                return Optional.of(parser.parse(line));
            } catch (IllegalArgumentException exception) {
                out.println("Помилка: " + exception.getMessage());
                printPrompt();
            }
        }
        return Optional.empty();
    }

    private void printPrompt() {
        out.printf("Введіть рядок і стовпець (наприклад, %s). Для виходу введіть -1 або %s: ",
                example, ConsoleCommands.QUIT);
    }
}
