package boardgames.games.renju;

import boardgames.core.Coordinate;
import boardgames.core.Move;
import boardgames.session.MoveParser;

import java.util.Optional;
import java.util.Scanner;

/**
 * Консольний парсер ходів для гри Рендзю (Гомоку).
 * Читає по одному рядку на хід ("row col") або "-1" для виходу з партії.
 */
public class RenjuConsoleParser implements MoveParser<Move.Place> {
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
            System.out.print("Введіть координати [row col] (або -1 для виходу): ");
            if (!scanner.hasNextLine()) {
                return Optional.empty();
            }

            String line = scanner.nextLine().trim();
            if (line.equals("-1")) {
                exitRequested = true;
                return Optional.empty();
            }
            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                System.out.println("Помилка вводу: введіть два цілих числа через пробіл (наприклад: 7 7) або -1.");
                continue;
            }

            try {
                int row = Integer.parseInt(parts[0]);
                int col = Integer.parseInt(parts[1]);
                return Optional.of(new Move.Place(new Coordinate(row, col)));
            } catch (NumberFormatException e) {
                System.out.println("Помилка вводу: координати мають бути цілими числами (наприклад: 7 7) або -1.");
            }
        }
    }
}
