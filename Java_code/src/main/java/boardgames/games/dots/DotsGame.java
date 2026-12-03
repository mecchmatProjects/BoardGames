package boardgames.games.dots;

import boardgames.core.Coordinate;
import boardgames.core.FixedBoard;
import boardgames.core.Game;
import boardgames.core.GameResult;
import boardgames.core.Move;
import boardgames.core.PlayerRole;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Queue;

/**
 * Реалізація гри "Точки" (захоплення вузлів у полон шляхом оточення).
 */
public class DotsGame implements Game<Move.Place> {
    public static final int RULES_VERSION = 1;
    public static final int DEFAULT_SIZE = 15;
    public static final Move.Place FINISH_MOVE = new Move.Place(new Coordinate(-1, -1));

    private final FixedBoard<PlayerRole> board;
    private final int boardSize;
    private final List<Move.Place> moveHistory;
    private final Instant deadline;
    private PlayerRole currTurn;
    private GameResult result;

    private int firstPlayerCaptures;
    private int secondPlayerCaptures;

    public DotsGame() {
        this(DEFAULT_SIZE, null);
    }

    public DotsGame(int boardSize) {
        this(boardSize, null);
    }

    public DotsGame(int boardSize, Duration timeLimit) {
        if (boardSize < 3) {
            throw new IllegalArgumentException("Розмір дошки для точок має бути не менше 3");
        }
        if (timeLimit != null && (timeLimit.isNegative() || timeLimit.isZero())) {
            throw new IllegalArgumentException("Ліміт часу має бути додатним");
        }
        this.boardSize = boardSize;
        this.board = new FixedBoard<>(boardSize, boardSize);
        this.moveHistory = new ArrayList<>();
        this.deadline = timeLimit != null ? Instant.now().plus(timeLimit) : null;
        this.currTurn = PlayerRole.FIRST;
        this.result = GameResult.inProgress();
        this.firstPlayerCaptures = 0;
        this.secondPlayerCaptures = 0;
    }

    @Override
    public String getName() {
        return "Точки";
    }

    @Override
    public String getRules() {
        return "Гравці по черзі ставлять точки у вузли сітки " + boardSize + "x" + boardSize + ". " +
               "Якщо гравець оточує безперервним контуром точки суперника, вони беруться в полон " +
               "і фарбуються в колір загарбника. Введіть 'finish' для дострокового завершення або грайте до вичерпання часу. " +
               "Перемагає той, хто захопив більше точок.";
    }

    @Override
    public PlayerRole getCurrTurn() {
        return currTurn;
    }

    @Override
    public GameResult getResult() {
        checkTimeLimit();
        return result;
    }

    @Override
    public boolean makeMove(Move.Place move) {
        checkTimeLimit();
        if (result.isFinished() || move == null) {
            return false;
        }

        if (FINISH_MOVE.equals(move)) {
            finishGame();
            return true;
        }

        Coordinate coord = move.getTo();
        if (coord == null || !board.contains(coord) || !board.isEmpty(coord)) {
            return false;
        }

        board.set(coord, currTurn);
        moveHistory.add(move);

        processCaptures(currTurn);
        processCaptures(currTurn.opponent());

        if (moveHistory.size() == boardSize * boardSize) {
            finishGame();
            return true;
        }

        currTurn = currTurn.opponent();
        return true;
    }

    @Override
    public List<Move.Place> getLegalMoves() {
        checkTimeLimit();
        if (result.isFinished()) {
            return Collections.emptyList();
        }

        List<Move.Place> legal = new ArrayList<>();
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                Coordinate coord = new Coordinate(r, c);
                if (board.isEmpty(coord)) {
                    legal.add(new Move.Place(coord));
                }
            }
        }
        return legal;
    }

    @Override
    public int getScore(PlayerRole player) {
        return player == PlayerRole.FIRST ? firstPlayerCaptures : secondPlayerCaptures;
    }

    public void finishGame() {
        if (firstPlayerCaptures > secondPlayerCaptures) {
            result = GameResult.win(PlayerRole.FIRST);
        } else if (secondPlayerCaptures > firstPlayerCaptures) {
            result = GameResult.win(PlayerRole.SECOND);
        } else {
            result = GameResult.draw();
        }
    }

    public boolean isTimeExpired() {
        return deadline != null && !Instant.now().isBefore(deadline);
    }

    public Optional<Duration> getRemainingTime() {
        if (deadline == null) {
            return Optional.empty();
        }
        Duration remaining = Duration.between(Instant.now(), deadline);
        return Optional.of(remaining.isNegative() ? Duration.ZERO : remaining);
    }

    private void checkTimeLimit() {
        if (!result.isFinished() && isTimeExpired()) {
            finishGame();
        }
    }

    public int getBoardSize() {
        return boardSize;
    }

    public FixedBoard<PlayerRole> getBoard() {
        return board;
    }

    public List<Move.Place> getMoveHistory() {
        return Collections.unmodifiableList(moveHistory);
    }

    /** Копія поточної позиції та рахунку для оцінки ходів без таймера. */
    DotsGame copyForSimulation() {
        DotsGame copy = new DotsGame(boardSize);
        copy.currTurn = currTurn;
        copy.result = result;
        copy.firstPlayerCaptures = firstPlayerCaptures;
        copy.secondPlayerCaptures = secondPlayerCaptures;
        copy.moveHistory.addAll(moveHistory);
        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                Coordinate point = new Coordinate(row, col);
                board.get(point).ifPresent(owner -> copy.board.set(point, owner));
            }
        }
        return copy;
    }

    private void processCaptures(PlayerRole capturer) {
        PlayerRole victim = capturer.opponent();
        boolean[][] visited = new boolean[boardSize][boardSize];

        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                Coordinate start = new Coordinate(r, c);
                if (!visited[r][c] && board.get(start).filter(p -> p == victim).isPresent()) {
                    List<Coordinate> component = new ArrayList<>();
                    boolean escaped = floodFillCheck(start, capturer, visited, component);

                    if (!escaped) {
                        for (Coordinate captured : component) {
                            if (board.get(captured).filter(p -> p == victim).isPresent()) {
                                board.set(captured, capturer);
                                if (capturer == PlayerRole.FIRST) {
                                    firstPlayerCaptures++;
                                } else {
                                    secondPlayerCaptures++;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean floodFillCheck(Coordinate start, PlayerRole barrierPlayer, boolean[][] visited, List<Coordinate> component) {
        Queue<Coordinate> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start.row()][start.col()] = true;

        boolean escaped = false;
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        while (!queue.isEmpty()) {
            Coordinate curr = queue.poll();
            component.add(curr);

            for (int[] d : dirs) {
                int nr = curr.row() + d[0];
                int nc = curr.col() + d[1];

                if (nr < 0 || nr >= boardSize || nc < 0 || nc >= boardSize) {
                    escaped = true;
                    continue;
                }

                Coordinate next = new Coordinate(nr, nc);
                if (board.get(next).filter(p -> p == barrierPlayer).isPresent()) {
                    continue;
                }

                if (!visited[nr][nc]) {
                    visited[nr][nc] = true;
                    queue.add(next);
                }
            }
        }

        return escaped;
    }
}
