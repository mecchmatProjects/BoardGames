package boardgames.games.checkers;

import boardgames.core.Coordinate;
import boardgames.session.MoveParser;

import java.util.Optional;
import java.util.Scanner;

public class CheckersConsoleParser implements MoveParser<CheckersMove> {
    private boolean exitRequested;

    @Override
    public boolean isExitRequested() {
        return exitRequested;
    }

    @Override
    public Optional<CheckersMove> parse(Scanner scanner) {
        exitRequested = false;
        System.out.print("Введіть координати [fromRow fromCol toRow toCol] (або -1 для виходу): ");
        if (!scanner.hasNextInt()) {
            return Optional.empty();
        }
        int fromR = scanner.nextInt();
        if (fromR == -1) {
            exitRequested = true;
            return Optional.empty();
        }
        if (!scanner.hasNextInt()) return Optional.empty();
        int fromC = scanner.nextInt();
        if (!scanner.hasNextInt()) return Optional.empty();
        int toR = scanner.nextInt();
        if (!scanner.hasNextInt()) return Optional.empty();
        int toC = scanner.nextInt();

        Coordinate from = new Coordinate(fromR, fromC);
        Coordinate to = new Coordinate(toR, toC);

        Optional<Coordinate> captured = Optional.empty();
        if (Math.abs(fromR - toR) == 2 && Math.abs(fromC - toC) == 2) {
            captured = Optional.of(new Coordinate((fromR + toR) / 2, (fromC + toC) / 2));
        }

        return Optional.of(new CheckersMove(from, to, captured));
    }
}
