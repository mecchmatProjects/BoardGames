package boardgames.games.go;

import boardgames.core.Move;
import boardgames.session.MoveParser;

import java.io.PrintStream;
import java.util.Optional;
import java.util.Scanner;

public class GoConsoleParser implements MoveParser<Move> {
    private final PrintStream out;
    private boolean exitRequested;

    public GoConsoleParser() {
        this(System.out);
    }

    public GoConsoleParser(PrintStream out) {
        this.out = out;
    }

    @Override
    public boolean isExitRequested() {
        return exitRequested;
    }

    @Override
    public Optional<Move> parse(Scanner scanner) {
        exitRequested = false;
        int maxCoordinate = GoGame.BOARD_SIZE - 1;
        while (true) {
            out.printf("Введіть рядок і стовпець (0–%d), «пас» або -1 для виходу. ", maxCoordinate);
            if (!scanner.hasNextLine()) {
                return Optional.empty();
            }

            String input = scanner.nextLine().strip();
            if (input.equals("-1")) {
                exitRequested = true;
                return Optional.empty();
            }
            if (input.equalsIgnoreCase("пас") || input.equalsIgnoreCase("pass")) {
                return Optional.of(GoPass.INSTANCE);
            }

            Optional<Move> placement = parsePlacement(input);
            if (placement.isPresent()) {
                return placement;
            }
            out.printf("Некоректний ввід. Введіть два цілі числа від 0 до %d або «пас».%n", maxCoordinate);
        }
    }

    private Optional<Move> parsePlacement(String input) {
        String[] coordinates = input.split("\\s+");
        if (coordinates.length != 2) {
            return Optional.empty();
        }

        try {
            int row = Integer.parseInt(coordinates[0]);
            int col = Integer.parseInt(coordinates[1]);
            if (row >= 0 && row < GoGame.BOARD_SIZE && col >= 0 && col < GoGame.BOARD_SIZE) {
                return Optional.of(new Move.Place(row, col));
            }
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
        return Optional.empty();
    }
}
