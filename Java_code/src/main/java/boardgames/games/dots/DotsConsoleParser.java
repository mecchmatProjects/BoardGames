package boardgames.games.dots;

import boardgames.core.Coordinate;
import boardgames.core.Move;
import boardgames.session.MoveParser;

import java.util.Optional;
import java.util.Scanner;

/**
 * Консольний парсер ходів для гри "Точки" (0-based координати: 0..size-1).
 * Читає по одному рядку на хід ("row col"), "finish" для завершення за рахунком або "-1" для виходу.
 */
public class DotsConsoleParser implements MoveParser<Move.Place> {
    private boolean exitRequested;

    @Override
    public boolean isExitRequested() {
        return exitRequested;
    }

    @Override
    public Optional<Move.Place> parse(Scanner scanner) {
        exitRequested = false;
        if (scanner == null) {
            return Optional.empty();
        }

        while (true) {
            System.out.print("Введіть координати вузла [row col, 0..14] ('finish' для завершення, -1 для виходу): ");
            if (!scanner.hasNextLine()) {
                return Optional.empty();
            }

            String line = scanner.nextLine().trim();
            if (line.equals("-1")) {
                exitRequested = true;
                return Optional.empty();
            }
            if (line.equalsIgnoreCase("finish")) {
                return Optional.of(DotsGame.FINISH_MOVE);
            }
            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                System.out.println("Помилка вводу: введіть два цілих числа через пробіл (наприклад: 2 5), 'finish' або -1.");
                continue;
            }

            try {
                int row = Integer.parseInt(parts[0]);
                int col = Integer.parseInt(parts[1]);
                return Optional.of(new Move.Place(new Coordinate(row, col)));
            } catch (NumberFormatException e) {
                System.out.println("Помилка вводу: координати мають бути цілими числами (наприклад: 2 5), 'finish' або -1.");
            }
        }
    }
}
