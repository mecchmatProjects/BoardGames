package boardgames.games.go;

import boardgames.core.Coordinate;
import boardgames.core.FixedBoard;
import boardgames.core.Game;
import boardgames.core.GameResult;
import boardgames.core.Move;
import boardgames.core.PlayerRole;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class GoGame implements Game<Move> {
    public static final int RULES_VERSION = 1;
    static final int BOARD_SIZE = 9;
    private static final double WHITE_KOMI = 7.5;

    private final FixedBoard<PlayerRole> board = new FixedBoard<>(BOARD_SIZE, BOARD_SIZE);
    private final Map<PlayerRole, Integer> areaScores = new EnumMap<>(PlayerRole.class);
    private PlayerRole currentTurn = PlayerRole.FIRST;
    private GameResult result = GameResult.inProgress();
    private int consecutivePasses;
    private String positionBeforeLastMove;

    @Override
    public String getName() {
        return "Го (9×9)";
    }

    @Override
    public String getRules() {
        return "Чорні ходять першими. Гравці по черзі ставлять камені на вільні перетини дошки. "
                + "Камені одного кольору з'єднуються по горизонталі й вертикалі. "
                + "Групу суперника без вільних сусідніх перетинів знімають із дошки. "
                + "Після зняття каменів власна група повинна мати хоча б один вільний сусідній перетин. "
                + "Правило ко забороняє хід, який відновлює позицію перед попереднім ходом. "
                + "Два паси поспіль завершують партію. За кожен камінь на дошці й кожен оточений "
                + "порожній перетин гравець отримує одне очко. Білі додатково отримують 7,5 очка комі.";
    }

    @Override
    public PlayerRole getCurrTurn() {
        return currentTurn;
    }

    @Override
    public GameResult getResult() {
        return result;
    }

    @Override
    public boolean isValidMove(Move move) {
        return !result.isFinished() && (move == GoPass.INSTANCE || tryPlacement(move, false) >= 0);
    }

    @Override
    public boolean makeMove(Move move) {
        if (result.isFinished()) {
            return false;
        }

        if (move == GoPass.INSTANCE) {
            positionBeforeLastMove = null;
            consecutivePasses++;
            if (consecutivePasses == 2) {
                finishGame();
            }
        } else {
            if (tryPlacement(move, true) < 0) {
                return false;
            }
            consecutivePasses = 0;
        }

        currentTurn = currentTurn.opponent();
        return true;
    }

    @Override
    public List<Move> getLegalMoves() {
        if (result.isFinished()) {
            return List.of();
        }

        List<Move> moves = new ArrayList<>();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                Move.Place move = new Move.Place(row, col);
                if (isValidMove(move)) {
                    moves.add(move);
                }
            }
        }
        moves.add(GoPass.INSTANCE);
        return moves;
    }

    /** Площа гравця після завершення партії в цілих очках. */
    @Override
    public int getScore(PlayerRole player) {
        return areaScores.getOrDefault(player, 0);
    }

    /** Точні очки за площею та комі. Площа підраховується після двох пасів. */
    public double getScoreWithKomi(PlayerRole player) {
        return getScore(player) + (player == PlayerRole.SECOND ? WHITE_KOMI : 0);
    }

    public int getBoardSize() {
        return BOARD_SIZE;
    }

    public Optional<PlayerRole> getStoneAt(Coordinate coordinate) {
        return coordinate == null ? Optional.empty() : board.get(coordinate);
    }

    /** Кількість захоплених каменів після пробного ходу або -1 для недозволеного ходу. */
    int captureCount(Move.Place move) {
        return result.isFinished() ? -1 : tryPlacement(move, false);
    }

    private void finishGame() {
        Set<Coordinate> visited = new HashSet<>();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                Coordinate point = new Coordinate(row, col);
                PlayerRole owner = board.get(point).orElse(null);
                if (owner != null) {
                    areaScores.merge(owner, 1, Integer::sum);
                } else if (visited.add(point)) {
                    countTerritory(point, visited);
                }
            }
        }

        PlayerRole winner = getScoreWithKomi(PlayerRole.FIRST) > getScoreWithKomi(PlayerRole.SECOND)
                ? PlayerRole.FIRST : PlayerRole.SECOND;
        result = GameResult.win(winner);
    }

    private void countTerritory(Coordinate start, Set<Coordinate> visited) {
        Set<PlayerRole> borders = EnumSet.noneOf(PlayerRole.class);
        ArrayDeque<Coordinate> pending = new ArrayDeque<>();
        pending.add(start);
        int size = 0;

        while (!pending.isEmpty()) {
            Coordinate point = pending.remove();
            size++;
            for (Coordinate neighbor : neighborsOf(point)) {
                if (!board.contains(neighbor)) {
                    continue;
                }

                PlayerRole owner = board.get(neighbor).orElse(null);
                if (owner != null) {
                    borders.add(owner);
                } else if (visited.add(neighbor)) {
                    pending.add(neighbor);
                }
            }
        }

        if (borders.size() == 1) {
            areaScores.merge(borders.iterator().next(), size, Integer::sum);
        }
    }

    private int tryPlacement(Move move, boolean apply) {
        if (!(move instanceof Move.Place place) || place.to() == null || !board.isEmpty(place.to())) {
            return -1;
        }

        Coordinate point = place.to();
        PlayerRole opponent = currentTurn.opponent();
        Set<Coordinate> captured = new HashSet<>();
        boolean keepPlacement = false;
        String positionBeforeMove = apply ? snapshotPosition() : null;
        board.set(point, currentTurn);
        try {
            for (Coordinate neighbor : neighborsOf(point)) {
                if (board.get(neighbor).orElse(null) == opponent) {
                    captured.addAll(findGroupWithoutLiberties(neighbor, opponent));
                }
            }
            captured.forEach(board::clear);

            if (!findGroupWithoutLiberties(point, currentTurn).isEmpty()) {
                return -1;
            }

            // Відновити попередню позицію можна лише зворотним взяттям одного каменя.
            if (captured.size() == 1 && snapshotPosition().equals(positionBeforeLastMove)) {
                return -1;
            }

            if (apply) {
                positionBeforeLastMove = positionBeforeMove;
            }
            keepPlacement = apply;
            return captured.size();
        } finally {
            if (!keepPlacement) {
                board.clear(point);
                captured.forEach(stone -> board.set(stone, opponent));
            }
        }
    }

    private String snapshotPosition() {
        StringBuilder position = new StringBuilder(BOARD_SIZE * BOARD_SIZE);
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                char stone = board.get(new Coordinate(row, col))
                        .map(owner -> owner == PlayerRole.FIRST ? 'B' : 'W')
                        .orElse('.');
                position.append(stone);
            }
        }
        return position.toString();
    }

    private Set<Coordinate> findGroupWithoutLiberties(Coordinate start, PlayerRole owner) {
        Set<Coordinate> group = new HashSet<>();
        ArrayDeque<Coordinate> pending = new ArrayDeque<>();
        group.add(start);
        pending.add(start);

        while (!pending.isEmpty()) {
            for (Coordinate neighbor : neighborsOf(pending.remove())) {
                if (!board.contains(neighbor)) {
                    continue;
                }

                PlayerRole neighborOwner = board.get(neighbor).orElse(null);
                if (neighborOwner == null) {
                    return Set.of();
                }
                if (neighborOwner == owner && group.add(neighbor)) {
                    pending.add(neighbor);
                }
            }
        }
        return group;
    }

    private List<Coordinate> neighborsOf(Coordinate point) {
        return List.of(point.add(-1, 0), point.add(1, 0), point.add(0, -1), point.add(0, 1));
    }
}
