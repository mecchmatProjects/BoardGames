package boardgames.games.dots;

import boardgames.ai.BotStrategy;
import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;

import java.util.Optional;

public final class DotsBot implements BotStrategy<Move.Place> {
    // Кожна з восьми сусідніх клітинок додає щонайбільше два бали.
    private static final int CAPTURE_WEIGHT = 17;

    @Override
    public String getDescription() {
        return "Оцінює захоплення після ходу й будує контури поруч із власними точками та точками суперника.";
    }

    @Override
    public Optional<Move.Place> chooseMove(Game<Move.Place> game) {
        if (!(game instanceof DotsGame dots)) {
            return Optional.empty();
        }

        PlayerRole player = dots.getCurrTurn();
        PlayerRole opponent = player.opponent();
        double center = (dots.getBoardSize() - 1) / 2.0;
        Move.Place best = null;
        long bestScore = Long.MIN_VALUE;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Move.Place move : dots.getLegalMoves()) {
            DotsGame simulation = dots.copyForSimulation();
            simulation.makeMove(move);
            long captureBalance = (long) simulation.getScore(player) - simulation.getScore(opponent);
            Coordinate point = move.to();
            long score = CAPTURE_WEIGHT * captureBalance + nearbyPoints(dots, point, player);
            double distance = Math.abs(point.row() - center) + Math.abs(point.col() - center);
            if (score > bestScore || (score == bestScore && distance < bestDistance)) {
                best = move;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    private int nearbyPoints(DotsGame game, Coordinate point, PlayerRole player) {
        int neighbors = 0;
        for (int row = -1; row <= 1; row++) {
            for (int col = -1; col <= 1; col++) {
                PlayerRole owner = game.getBoard().get(point.add(row, col)).orElse(null);
                if (owner != null) {
                    neighbors += owner == player ? 1 : 2;
                }
            }
        }
        return neighbors;
    }
}
