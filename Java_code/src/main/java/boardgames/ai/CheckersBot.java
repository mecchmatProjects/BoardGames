package boardgames.ai;

import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.PlayerRole;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckerPiece;
import boardgames.games.checkers.CheckersMove;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

public class CheckersBot implements BotStrategy<CheckersMove> {
    private static final int MAN_VALUE = 100;
    private static final int KING_VALUE = 175;
    private static final int WIN_VALUE = 100_000;
    private static final int NEAR_EQUAL = 6;
    private static final int MAX_POSITIONS_PER_MOVE = 384;

    private final RandomGenerator random;

    public CheckersBot() {
        this(RandomGenerator.getDefault());
    }

    public CheckersBot(RandomGenerator random) {
        this.random = Objects.requireNonNull(random);
    }

    @Override
    public String getDescription() {
        return "Бот оцінює свій хід і найсильнішу відповідь суперника. "
                + "Серія взяттів однією шашкою рахується як один хід. "
                + "Бот зважує кількість шашок, цінність дамок і наближення до перетворення. "
                + "Для кожного початкового ходу переглядає до " + MAX_POSITIONS_PER_MOVE
                + " позицій та вибирає випадково серед ходів із близькими оцінками.";
    }

    @Override
    public Optional<CheckersMove> chooseMove(Game<CheckersMove> game) {
        if (!(game instanceof AbstractCheckersGame checkers)) {
            throw new IllegalArgumentException("Ця стратегія підтримує лише шашки.");
        }
        AbstractCheckersGame start = checkers.copyForSimulation();
        List<CheckersMove> moves = start.getLegalMoves();
        if (moves.isEmpty()) {
            return Optional.empty();
        }

        PlayerRole bot = start.getCurrTurn();
        List<RatedMove> ratedMoves = new ArrayList<>();
        int bestScore = Integer.MIN_VALUE;
        for (CheckersMove move : moves) {
            AbstractCheckersGame after = simulate(start, move);
            int turnsLeft = after.getCurrTurn() == bot ? 2 : 1;
            int score = search(after, bot, turnsLeft, new SearchBudget());
            ratedMoves.add(new RatedMove(move, score));
            bestScore = Math.max(bestScore, score);
        }

        int threshold = bestScore - NEAR_EQUAL;
        List<RatedMove> candidates = ratedMoves.stream().filter(move -> move.score() >= threshold).toList();
        return Optional.of(candidates.get(random.nextInt(candidates.size())).move());
    }

    private int search(AbstractCheckersGame game, PlayerRole bot, int turnsLeft, SearchBudget budget) {
        if (turnsLeft == 0 || game.getResult().isFinished() || budget.remaining == 0) {
            return evaluate(game, bot);
        }

        List<CheckersMove> moves = game.getLegalMoves();
        if (moves.isEmpty()) {
            return evaluate(game, bot);
        }
        PlayerRole turn = game.getCurrTurn();
        boolean ownTurn = turn == bot;
        int best = ownTurn ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (CheckersMove move : moves) {
            if (budget.remaining == 0) {
                break;
            }
            budget.remaining--;
            AbstractCheckersGame after = simulate(game, move);
            int remainingTurns = after.getCurrTurn() == turn ? turnsLeft : turnsLeft - 1;
            int score = search(after, bot, remainingTurns, budget);
            best = ownTurn ? Math.max(best, score) : Math.min(best, score);
        }
        return best;
    }

    private AbstractCheckersGame simulate(AbstractCheckersGame game, CheckersMove move) {
        AbstractCheckersGame copy = game.copyForSimulation();
        if (!copy.makeMove(move)) {
            throw new IllegalStateException("Не вдалося застосувати легальний хід на копії дошки.");
        }
        return copy;
    }

    private int evaluate(AbstractCheckersGame game, PlayerRole bot) {
        if (game.getResult().isFinished()) {
            return game.getResult().winner().map(winner -> winner == bot ? WIN_VALUE : -WIN_VALUE).orElse(0);
        }

        var board = game.getBoard();
        int score = 0;
        for (int row = 0; row < board.rows(); row++) {
            for (int col = 0; col < board.cols(); col++) {
                CheckerPiece piece = board.get(new Coordinate(row, col)).orElse(null);
                if (piece != null) {
                    int advance = piece.owner() == PlayerRole.FIRST ? board.rows() - 1 - row : row;
                    int value = piece.isKing() ? KING_VALUE : MAN_VALUE + 2 * advance;
                    score += piece.owner() == bot ? value : -value;
                }
            }
        }
        return score;
    }

    private record RatedMove(CheckersMove move, int score) {}

    private static final class SearchBudget {
        private int remaining = MAX_POSITIONS_PER_MOVE - 1;
    }
}
