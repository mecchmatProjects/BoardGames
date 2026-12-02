package boardgames.games.renju;

import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.session.BoardRenderer;

import java.io.PrintStream;
import java.util.Objects;

public class RenjuConsoleRenderer implements BoardRenderer<Move.Place> {

    private final PrintStream out;

    public RenjuConsoleRenderer() {
        this(System.out);
    }

    public RenjuConsoleRenderer(PrintStream out) {
        this.out = Objects.requireNonNull(out, "PrintStream cannot be null");
    }

    @Override
    public void render(Game<Move.Place> game) {
        if (game == null) {
            throw new IllegalArgumentException("Гра не може бути null");
        }
        if (!(game instanceof RenjuGame renju)) {
            throw new IllegalArgumentException("Очікувалась гра RenjuGame, отримано: " + game.getClass().getSimpleName());
        }

        var board = renju.getBoard();
        int size = renju.getBoardSize();
        if (board == null || size <= 0 || board.rows() != size || board.cols() != size) {
            throw new IllegalStateException("Некоректний стан або розмір дошки RenjuGame");
        }

        out.println();
        out.print("    ");
        for (int c = 0; c < size; c++) {
            out.printf("%2d ", c);
        }
        out.println();

        for (int r = 0; r < size; r++) {
            out.printf("%2d |", r);
            for (int c = 0; c < size; c++) {
                var piece = board.get(new Coordinate(r, c));
                String symbol = " . ";
                if (piece.isPresent()) {
                    symbol = piece.get() == PlayerRole.FIRST ? " X " : " O ";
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
