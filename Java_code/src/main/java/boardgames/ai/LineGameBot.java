package boardgames.ai;

import boardgames.core.Coordinate;
import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Тактика для ігор, у яких перемагає безперервна лінія фішок. */
public final class LineGameBot<G extends Game<Move.Place>> implements BotStrategy<Move.Place> {
    private static final int[][] DIRECTIONS = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};

    private final Class<G> gameType;
    private final BiFunction<G, Coordinate, Optional<PlayerRole>> ownerAt;
    private final ToIntFunction<G> winLength;
    private final ToIntFunction<G> size;

    public LineGameBot(Class<G> gameType, BiFunction<G, Coordinate, Optional<PlayerRole>> ownerAt,
            ToIntFunction<G> winLength, ToIntFunction<G> size) {
        this.gameType = gameType;
        this.ownerAt = ownerAt;
        this.winLength = winLength;
        this.size = size;
    }

    @Override
    public String getDescription() {
        return "Шукає переможний хід, блокує перемогу суперника й розвиває власні лінії.";
    }

    @Override
    public Optional<Move.Place> chooseMove(Game<Move.Place> game) {
        if (!gameType.isInstance(game)) {
            return Optional.empty();
        }
        G position = gameType.cast(game);
        return chooseMove(position, point -> ownerAt.apply(position, point),
                winLength.applyAsInt(position), size.applyAsInt(position));
    }

    private Optional<Move.Place> chooseMove(Game<Move.Place> game,
            Function<Coordinate, Optional<PlayerRole>> ownerAt, int winLength, int size) {
        PlayerRole player = game.getCurrTurn();
        double center = size == 0 ? 0 : (size - 1) / 2.0;
        Move.Place best = null;
        long bestScore = Long.MIN_VALUE;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Move.Place move : game.getLegalMoves()) {
            Coordinate point = move.to();
            int attack = lineLength(point, player, ownerAt, winLength);
            if (attack == winLength) {
                return Optional.of(move);
            }
            int defense = lineLength(point, player.opponent(), ownerAt, winLength);
            long score = defense == winLength ? Long.MAX_VALUE : 2L * attack + defense;
            double distance = Math.abs(point.row() - center) + Math.abs(point.col() - center);
            if (score > bestScore || (score == bestScore && distance < bestDistance)) {
                best = move;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    private int lineLength(Coordinate point, PlayerRole player,
            Function<Coordinate, Optional<PlayerRole>> ownerAt, int limit) {
        int longest = 1;
        for (int[] direction : DIRECTIONS) {
            int row = direction[0];
            int col = direction[1];
            int length = 1 + count(point, row, col, player, ownerAt, limit - 1);
            length += count(point, -row, -col, player, ownerAt, limit - length);
            longest = Math.max(longest, length);
        }
        return longest;
    }

    private int count(Coordinate point, int row, int col, PlayerRole player,
            Function<Coordinate, Optional<PlayerRole>> ownerAt, int limit) {
        int count = 0;
        Coordinate next = point.add(row, col);
        while (count < limit && ownerAt.apply(next).orElse(null) == player) {
            count++;
            next = next.add(row, col);
        }
        return count;
    }
}
