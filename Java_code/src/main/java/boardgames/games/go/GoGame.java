package boardgames.games.go;

import boardgames.core.Coordinate;
import boardgames.core.FixedBoard;
import boardgames.core.Game;
import boardgames.core.GameResult;
import boardgames.core.Move;
import boardgames.core.PlayerRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GoGame implements Game<Move> {
    private static final int BOARD_SIZE = 9;

    private final FixedBoard<PlayerRole> board = new FixedBoard<>(BOARD_SIZE, BOARD_SIZE);
    private PlayerRole currentTurn = PlayerRole.FIRST;

    @Override
    public String getName() {
        return "Го (9×9)";
    }

    @Override
    public String getRules() {
        return "Чорні ходять першими. Гравці по черзі ставлять камені на вільні перетини дошки.";
    }

    @Override
    public PlayerRole getCurrTurn() {
        return currentTurn;
    }

    @Override
    public GameResult getResult() {
        return GameResult.inProgress();
    }

    @Override
    public boolean isValidMove(Move move) {
        return move instanceof Move.Place place
                && place.to() != null
                && board.isEmpty(place.to());
    }

    @Override
    public boolean makeMove(Move move) {
        if (!isValidMove(move)) {
            return false;
        }

        board.set(move.getTo(), currentTurn);
        currentTurn = currentTurn.opponent();
        return true;
    }

    @Override
    public List<Move> getLegalMoves() {
        List<Move> moves = new ArrayList<>();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                Move.Place move = new Move.Place(row, col);
                if (isValidMove(move)) {
                    moves.add(move);
                }
            }
        }
        return moves;
    }

    @Override
    public int getScore(PlayerRole player) {
        return 0;
    }

    public int getBoardSize() {
        return BOARD_SIZE;
    }

    public Optional<PlayerRole> getStoneAt(Coordinate coordinate) {
        return coordinate == null ? Optional.empty() : board.get(coordinate);
    }
}
