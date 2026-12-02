package boardgames.games.checkers;

import boardgames.core.Coordinate;
import boardgames.core.FixedBoard;
import boardgames.core.Game;
import boardgames.core.GameResult;
import boardgames.core.PlayerRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class AbstractCheckersGame implements Game<CheckersMove> {
    public static final int RULES_VERSION = 1;

    protected final int size;
    protected final FixedBoard<CheckerPiece> board;
    protected PlayerRole currentTurn;
    protected GameResult result;
    protected int scoreFirst = 0;   // Скільки збив гравець 1
    protected int scoreSecond = 0;  // Скільки збив гравець 2

    private Coordinate mandatoryContinuationFrom = null;

    public AbstractCheckersGame(int size) {
        this.size = size;
        this.board = new FixedBoard<>(size, size);
        this.currentTurn = PlayerRole.FIRST; // Перший гравець (білі) ходять знизу вгору
        this.result = GameResult.inProgress();
        setupInitialBoard();
    }

    private AbstractCheckersGame(AbstractCheckersGame source) {
        size = source.size;
        board = new FixedBoard<>(size, size);
        currentTurn = source.currentTurn;
        result = source.result;
        scoreFirst = source.scoreFirst;
        scoreSecond = source.scoreSecond;
        mandatoryContinuationFrom = source.mandatoryContinuationFrom;
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                Coordinate point = new Coordinate(row, col);
                source.board.get(point).ifPresent(piece -> board.set(point, piece));
            }
        }
    }

    /** Незалежна копія дошки, черги й стану обов'язкової серії взяттів. */
    public final AbstractCheckersGame copyForSimulation() {
        return new Simulation(this);
    }

    protected abstract boolean canManCaptureBackwards(); // Чи може проста бити назад
    protected abstract boolean isFlyingKing();           // Чи є дамка "довгою" (літаючою)

    protected void setupInitialBoard() {
        int rowsOfPieces = (size == 10) ? 4 : 3;

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                // Шашки ставляться тільки на темні клітинки: (row + col) % 2 != 0
                if ((r + c) % 2 != 0) {
                    if (r < rowsOfPieces) {
                        board.set(new Coordinate(r, c), new CheckerPiece(PlayerRole.SECOND, false));
                    } else if (r >= size - rowsOfPieces) {
                        board.set(new Coordinate(r, c), new CheckerPiece(PlayerRole.FIRST, false));
                    }
                }
            }
        }
    }

    public PlayerRole getCurrTurn() {
        return currentTurn;
    }

    @Override
    public GameResult getResult() {
        return result;
    }

    @Override
    public int getScore(PlayerRole player) {
        return player == PlayerRole.FIRST ? scoreFirst : scoreSecond;
    }

    public FixedBoard<CheckerPiece> getBoard() {
        return board;
    }

    /**
     * Знаходить коректний CheckersMove (разом із координатою збитої шашки, якщо є)
     * серед легальних ходів за координатами from та to.
     */
    public Optional<CheckersMove> findLegalMove(Coordinate from, Coordinate to) {
        return getLegalMoves().stream()
                .filter(m -> m.from().equals(from) && m.to().equals(to))
                .findFirst();
    }

    private Optional<CheckersMove> resolveMove(CheckersMove move) {
        if (move == null) {
            return Optional.empty();
        }
        List<CheckersMove> legalMoves = getLegalMoves();
        if (legalMoves.contains(move)) {
            return Optional.of(move);
        }
        if (move.capturedCoord().isEmpty()) {
            return legalMoves.stream()
                    .filter(m -> m.from().equals(move.from()) && m.to().equals(move.to()))
                    .findFirst();
        }
        return Optional.empty();
    }

    @Override
    public boolean isValidMove(CheckersMove move) {
        if (result.isFinished()) {
            return false;
        }
        return resolveMove(move).isPresent();
    }

    @Override
    public boolean makeMove(CheckersMove move) {
        if (result.isFinished()) {
            return false;
        }

        Optional<CheckersMove> resolvedOpt = resolveMove(move);
        if (resolvedOpt.isEmpty()) {
            return false;
        }
        CheckersMove actualMove = resolvedOpt.get();

        CheckerPiece piece = board.get(actualMove.from()).orElseThrow();
        board.clear(actualMove.from());

        if (actualMove.isCapture()) {
            Coordinate captured = actualMove.capturedCoord().orElseThrow();
            board.clear(captured);
            if (currentTurn == PlayerRole.FIRST) {
                scoreFirst++;
            } else {
                scoreSecond++;
            }
        }

        boolean becameKing = piece.isKing();
        if (!becameKing) {
            if (currentTurn == PlayerRole.FIRST && actualMove.to().row() == 0) {
                becameKing = true;
            } else if (currentTurn == PlayerRole.SECOND && actualMove.to().row() == size - 1) {
                becameKing = true;
            }
        }

        CheckerPiece updatedPiece = becameKing ? piece.promoteToKing() : piece;
        board.set(actualMove.to(), updatedPiece);

        // Якщо хід був зі збиттям — перевіряємо, чи може та сама фігура бити далі
        if (actualMove.isCapture() && hasCaptureFrom(actualMove.to(), updatedPiece)) {
            mandatoryContinuationFrom = actualMove.to();
        } else {
            mandatoryContinuationFrom = null;
            currentTurn = currentTurn.opponent();
        }

        if (getLegalMoves().isEmpty()) {
            result = GameResult.win(currentTurn.opponent());
        }

        return true;
    }

    @Override
    public List<CheckersMove> getLegalMoves() {
        if (result.isFinished()) {
            return List.of();
        }

        if (mandatoryContinuationFrom != null) {
            var pieceOpt = board.get(mandatoryContinuationFrom);
            if (pieceOpt.isPresent() && pieceOpt.get().owner() == currentTurn) {
                List<CheckersMove> continuationCaptures = new ArrayList<>();
                collectMovesForPiece(mandatoryContinuationFrom, pieceOpt.get(), continuationCaptures, new ArrayList<>());
                if (!continuationCaptures.isEmpty()) {
                    return continuationCaptures;
                }
            }
            mandatoryContinuationFrom = null;
        }

        List<CheckersMove> captures = new ArrayList<>();
        List<CheckersMove> simpleMoves = new ArrayList<>();

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                Coordinate from = new Coordinate(r, c);
                var opt = board.get(from);
                if (opt.isPresent() && opt.get().owner() == currentTurn) {
                    collectMovesForPiece(from, opt.get(), captures, simpleMoves);
                }
            }
        }

        // Правило обов'язкового взяття: якщо є ходи зі збиттям, тихі ходи недоступні
        return !captures.isEmpty() ? captures : simpleMoves;
    }

    private boolean hasCaptureFrom(Coordinate from, CheckerPiece piece) {
        List<CheckersMove> captures = new ArrayList<>();
        collectMovesForPiece(from, piece, captures, new ArrayList<>());
        return !captures.isEmpty();
    }

    private void collectMovesForPiece(Coordinate from, CheckerPiece piece,
                                      List<CheckersMove> captures, List<CheckersMove> simpleMoves) {
        int[] dr = {-1, -1, 1, 1};
        int[] dc = {-1, 1, -1, 1};

        if (piece.isKing() && isFlyingKing()) {
            collectFlyingKingMoves(from, piece, dr, dc, captures, simpleMoves);
            return;
        }

        int forwardDir = (piece.owner() == PlayerRole.FIRST) ? -1 : 1;

        for (int i = 0; i < 4; i++) {
            int dRow = dr[i];
            int dCol = dc[i];

            Coordinate step = from.add(dRow, dCol);
            Coordinate jump = from.add(dRow * 2, dCol * 2);

            // Перевірка бою через одну клітинку
            if (board.contains(jump) && board.isEmpty(jump) && board.contains(step)) {
                var middlePiece = board.get(step);
                if (middlePiece.isPresent() && middlePiece.get().owner() != piece.owner()) {
                    boolean canCapture = piece.isKing() || canManCaptureBackwards() || (dRow == forwardDir);
                    if (canCapture) {
                        captures.add(new CheckersMove(from, jump, Optional.of(step)));
                    }
                }
            }

            // Простий хід (без бою)
            if (board.contains(step) && board.isEmpty(step)) {
                boolean canStep = piece.isKing() || (dRow == forwardDir);
                if (canStep) {
                    simpleMoves.add(new CheckersMove(from, step, Optional.empty()));
                }
            }
        }
    }

    private void collectFlyingKingMoves(Coordinate from, CheckerPiece piece,
                                        int[] dr, int[] dc,
                                        List<CheckersMove> captures, List<CheckersMove> simpleMoves) {
        for (int i = 0; i < 4; i++) {
            int dRow = dr[i];
            int dCol = dc[i];

            Coordinate enemyCoord = null;
            int dist = 1;

            while (true) {
                Coordinate current = from.add(dRow * dist, dCol * dist);
                if (!board.contains(current)) {
                    break;
                }

                var occupantOpt = board.get(current);
                if (enemyCoord == null) {
                    if (occupantOpt.isEmpty()) {
                        simpleMoves.add(new CheckersMove(from, current, Optional.empty()));
                    } else if (occupantOpt.get().owner() != piece.owner()) {
                        enemyCoord = current;
                    } else {
                        break;
                    }
                } else {
                    if (occupantOpt.isEmpty()) {
                        captures.add(new CheckersMove(from, current, Optional.of(enemyCoord)));
                    } else {
                        break;
                    }
                }
                dist++;
            }
        }
    }

    private static final class Simulation extends AbstractCheckersGame {
        private final boolean backwardCapture;
        private final boolean flyingKing;
        private final String name;
        private final String rules;

        private Simulation(AbstractCheckersGame source) {
            super(source);
            backwardCapture = source.canManCaptureBackwards();
            flyingKing = source.isFlyingKing();
            name = source.getName();
            rules = source.getRules();
        }

        @Override public String getName() { return name; }
        @Override public String getRules() { return rules; }
        @Override protected boolean canManCaptureBackwards() { return backwardCapture; }
        @Override protected boolean isFlyingKing() { return flyingKing; }
    }
}