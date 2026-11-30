package boardgames.games.checkers;

import boardgames.core.Coordinate;
import boardgames.core.PlayerRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ClassicCheckersGameTest {

    private ClassicCheckersGame game;

    @BeforeEach
    void setUp() {
        game = new ClassicCheckersGame();
    }

    private void clearBoard() {
        var board = game.getBoard();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                board.clear(new Coordinate(r, c));
            }
        }
    }

    @Test
    @DisplayName("CheckersMove.toString() коректно форматує тихий хід і хід зі взяттям без винятків")
    void testCheckersMoveToString() {
        CheckersMove simple = new CheckersMove(new Coordinate(5, 0), new Coordinate(4, 1), Optional.empty());
        CheckersMove capture = new CheckersMove(
                new Coordinate(4, 4),
                new Coordinate(2, 2),
                Optional.of(new Coordinate(3, 3))
        );

        assertDoesNotThrow(simple::toString);
        assertDoesNotThrow(capture::toString);
        assertTrue(capture.toString().contains("x"));
    }

    @Test
    @DisplayName("Літаюча дамка може ходити на кілька порожніх клітинок по діагоналі")
    void testFlyingKingLongSimpleMove() {
        clearBoard();
        var board = game.getBoard();

        // Біла дамка на (5, 0)
        board.set(new Coordinate(5, 0), new CheckerPiece(PlayerRole.FIRST, true));

        List<CheckersMove> moves = game.getLegalMoves();

        // Перевіряємо далекобійний тихий хід через кілька клітинок на (1, 4)
        CheckersMove longMove = new CheckersMove(new Coordinate(5, 0), new Coordinate(1, 4), Optional.empty());
        assertTrue(moves.contains(longMove), "Літаюча дамка має ходити на далекі вільні діагональні клітинки");
        assertTrue(game.makeMove(longMove));
        assertTrue(board.get(new Coordinate(1, 4)).isPresent());
    }

    @Test
    @DisplayName("Літаюча дамка б'є через порожні клітинки і може приземлитися на будь-яку клітинку за збитою")
    void testFlyingKingLongCapture() {
        clearBoard();
        var board = game.getBoard();

        // Біла дамка на (6, 1), чорна шашка на (3, 4), далі вільні (2, 5) та (1, 6)
        board.set(new Coordinate(6, 1), new CheckerPiece(PlayerRole.FIRST, true));
        board.set(new Coordinate(3, 4), new CheckerPiece(PlayerRole.SECOND, false));

        List<CheckersMove> moves = game.getLegalMoves();

        // Усі легальні ходи мають бути взяттям (3, 4) з посадкою на (2, 5) або (1, 6)
        assertEquals(3, moves.size());
        CheckersMove farLanding = new CheckersMove(
                new Coordinate(6, 1),
                new Coordinate(0, 7),
                Optional.of(new Coordinate(3, 4))
        );
        assertTrue(moves.contains(farLanding));

        assertTrue(game.makeMove(farLanding));
        assertTrue(board.isEmpty(new Coordinate(3, 4)), "Збита шашка має зникнути з дошки");
        assertEquals(1, game.getScore(PlayerRole.FIRST));
    }

    @Test
    @DisplayName("Серія взяттів (комбо): черга ходу НЕ передається, поки шашка може бити далі")
    void testMultiCaptureCombo() {
        clearBoard();
        var board = game.getBoard();

        // Біла проста шашка на (5, 0) б'є чорну на (4, 1) -> приземляється на (3, 2),
        // звідки одразу має бити другу чорну на (2, 3) -> приземляється на (1, 4)
        board.set(new Coordinate(5, 0), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(4, 1), new CheckerPiece(PlayerRole.SECOND, false));
        board.set(new Coordinate(2, 3), new CheckerPiece(PlayerRole.SECOND, false));

        CheckersMove firstJump = new CheckersMove(
                new Coordinate(5, 0),
                new Coordinate(3, 2),
                Optional.of(new Coordinate(4, 1))
        );
        assertTrue(game.makeMove(firstJump));

        // Після першого стрибка хід МАЄ залишитися у FIRST
        assertEquals(PlayerRole.FIRST, game.getCurrTurn(), "Під час серії взяттів хід не повинен переходити супернику");
        assertEquals(1, game.getScore(PlayerRole.FIRST));

        // Доступний лише другий стрибок цієї ж шашки
        List<CheckersMove> continuationMoves = game.getLegalMoves();
        assertEquals(1, continuationMoves.size());
        CheckersMove secondJump = continuationMoves.get(0);
        assertEquals(new Coordinate(1, 4), secondJump.to());

        assertTrue(game.makeMove(secondJump));
        assertEquals(2, game.getScore(PlayerRole.FIRST));
        assertTrue(board.isEmpty(new Coordinate(4, 1)));
        assertTrue(board.isEmpty(new Coordinate(2, 3)));
        assertTrue(game.getResult().isFinished(), "У чорних не залишилося шашок — білі перемогли");
    }

    @Test
    @DisplayName("findLegalMove знаходить хід зі взяттям лише за координатами from та to")
    void testFindLegalMove() {
        clearBoard();
        var board = game.getBoard();

        board.set(new Coordinate(4, 4), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(3, 3), new CheckerPiece(PlayerRole.SECOND, false));

        Optional<CheckersMove> found = game.findLegalMove(new Coordinate(4, 4), new Coordinate(2, 2));
        assertTrue(found.isPresent());
        assertTrue(found.get().isCapture());
        assertEquals(new Coordinate(3, 3), found.get().capturedCoord().orElseThrow());
    }


}