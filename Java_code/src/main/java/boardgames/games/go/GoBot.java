package boardgames.games.go;

import boardgames.ai.BotStrategy;
import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.Move;

import java.util.Optional;

public final class GoBot implements BotStrategy<Move> {
    private static final int[][] NEIGHBORS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int CAPTURE_WEIGHT = NEIGHBORS.length + 1;

    @Override
    public String getDescription() {
        return "Шукає захоплення, віддає перевагу вільним сусіднім перетинам і пасує, "
                + "коли немає дозволеного місця для каменя.";
    }

    @Override
    public Optional<Move> chooseMove(Game<Move> game) {
        if (!(game instanceof GoGame go)) {
            return Optional.empty();
        }

        int size = go.getBoardSize();
        int center = size / 2;
        Move best = null;
        int bestScore = -1;
        int bestDistance = Integer.MAX_VALUE;
        for (Move move : go.getLegalMoves()) {
            if (!(move instanceof Move.Place place)) {
                if (best == null) {
                    best = move;
                }
                continue;
            }
            Coordinate point = place.to();
            int score = CAPTURE_WEIGHT * go.captureCount(place) + emptyNeighbors(go, point, size);
            int distance = Math.abs(point.row() - center) + Math.abs(point.col() - center);
            if (score > bestScore || (score == bestScore && distance < bestDistance)) {
                best = place;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    private int emptyNeighbors(GoGame game, Coordinate point, int size) {
        int count = 0;
        for (int[] offset : NEIGHBORS) {
            Coordinate next = point.add(offset[0], offset[1]);
            if (next.row() >= 0 && next.row() < size && next.col() >= 0 && next.col() < size
                    && game.getStoneAt(next).isEmpty()) {
                count++;
            }
        }
        return count;
    }
}
