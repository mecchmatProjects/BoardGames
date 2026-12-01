package boardgames.games.renju;

import boardgames.core.Coordinate;
import boardgames.core.Move;

import java.util.Optional;
import java.util.Scanner;

/**
 * Консольний парсер ходів для гри Рендзю (Гомоку).
 * Формат вводу: "row col" (0-based) або "-1" для виходу з партії.
 */
public class RenjuConsoleParser {

    public Optional<Move.Place> parse(Scanner scanner) {
        if (scanner == null) {
            return Optional.empty();
        }
        System.out.print("Введіть координати [row col] (або -1 для виходу): ");
        if (!scanner.hasNextInt()) {
            if (scanner.hasNextLine()) {
                scanner.nextLine();
            }
            return Optional.empty();
        }
        int row = scanner.nextInt();
        if (row == -1) {
            return Optional.empty();
        }
        if (!scanner.hasNextInt()) {
            if (scanner.hasNextLine()) {
                scanner.nextLine();
            }
            return Optional.empty();
        }
        int col = scanner.nextInt();
        return Optional.of(new Move.Place(new Coordinate(row, col)));
    }
}
