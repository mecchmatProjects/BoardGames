package boardgames.games.go;

import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.session.BoardRenderer;

import java.io.PrintStream;
import java.util.Locale;

public class GoConsoleRenderer implements BoardRenderer<Move> {
    private static final Locale UKRAINIAN = Locale.forLanguageTag("uk-UA");

    private final PrintStream out;

    public GoConsoleRenderer() {
        this(System.out);
    }

    public GoConsoleRenderer(PrintStream out) {
        this.out = out;
    }

    @Override
    public void render(Game<Move> game) {
        GoGame go = (GoGame) game;
        int size = go.getBoardSize();

        out.println();
        out.print("  ");
        for (int col = 0; col < size; col++) {
            out.print(" " + col);
        }
        out.println();

        for (int row = 0; row < size; row++) {
            out.print(row + " ");
            for (int col = 0; col < size; col++) {
                char symbol = go.getStoneAt(new Coordinate(row, col))
                        .map(owner -> owner == PlayerRole.FIRST ? 'B' : 'W')
                        .orElse('·');
                out.print(" " + symbol);
            }
            out.println();
        }
        out.println("B — чорні, W — білі, · — вільний перетин");

        if (go.getResult().isFinished()) {
            out.printf(UKRAINIAN, "Фінальний рахунок з комі — чорні %.1f, білі %.1f%n",
                    go.getScoreWithKomi(PlayerRole.FIRST), go.getScoreWithKomi(PlayerRole.SECOND));
        }
    }
}
