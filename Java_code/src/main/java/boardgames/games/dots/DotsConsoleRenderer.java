package boardgames.games.dots;

import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.session.BoardRenderer;

import java.io.PrintStream;
import java.util.Objects;

public class DotsConsoleRenderer implements BoardRenderer<Move.Place> {

    private final PrintStream out;

    public DotsConsoleRenderer() {
        this(System.out);
    }

    public DotsConsoleRenderer(PrintStream out) {
        this.out = Objects.requireNonNull(out, "PrintStream cannot be null");
    }

    @Override
    public void render(Game<Move.Place> game) {
        if (game == null) {
            throw new IllegalArgumentException("Гра не може бути null");
        }
        if (!(game instanceof DotsGame dots)) {
            throw new IllegalArgumentException("Очікувалась гра DotsGame, отримано: " + game.getClass().getSimpleName());
        }

        var board = dots.getBoard();
        int size = dots.getBoardSize();
        if (board == null || size <= 0 || board.rows() != size || board.cols() != size) {
            throw new IllegalStateException("Некоректний стан або розмір дошки DotsGame");
        }

        out.println();
        out.printf("Рахунок: Червоні (FIRST): %d | Сині (SECOND): %d%n",
                dots.getScore(PlayerRole.FIRST), dots.getScore(PlayerRole.SECOND));
        dots.getRemainingTime().ifPresent(remaining ->
                out.printf("Залишилось часу: %d с%n", remaining.toSeconds()));

        out.print("    ");
        for (int c = 0; c < size; c++) {
            out.printf("%2d ", c);
        }
        out.println();

        for (int r = 0; r < size; r++) {
            out.printf("%2d |", r);
            for (int c = 0; c < size; c++) {
                var point = board.get(new Coordinate(r, c));
                String symbol = " + ";
                if (point.isPresent()) {
                    symbol = point.get() == PlayerRole.FIRST ? " R " : " B ";
                }
                out.print(symbol);
            }
            out.printf("| %d%n", r);
        }

        out.print("    ");
        for (int c = 0; c < size; c++) {
            out.printf("%2d ", c);
        }
        out.println("\n");
    }
}
