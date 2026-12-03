package boardgames.games.checkers;

import boardgames.core.Coordinate;
import boardgames.core.PlayerRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CheckersEdgeCasesTest {

    private ClassicCheckersGame classicGame;
    private InternationalCheckersGame internationalGame;

    @BeforeEach
    void setUp() {
        classicGame = new ClassicCheckersGame();
        internationalGame = new InternationalCheckersGame();
    }

    private void clearBoard(AbstractCheckersGame game) {
        var board = game.getBoard();
        int size = board.rows();
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                board.clear(new Coordinate(r, c));
            }
        }
    }

    @Test
    @DisplayName("Обов'язкове взяття приховує прості ходи, навіть якщо вони доступні іншим фігурам")
    void testMandatoryCaptureBlocksSimpleMoves() {
        clearBoard(classicGame);
        var board = classicGame.getBoard();

        // Фігура 1 може бити: біла на (4, 4), чорна на (3, 3), вільна (2, 2)
        board.set(new Coordinate(4, 4), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(3, 3), new CheckerPiece(PlayerRole.SECOND, false));

        // Фігура 2 має лише простий хід: біла на (6, 0), вільна (5, 1)
        board.set(new Coordinate(6, 0), new CheckerPiece(PlayerRole.FIRST, false));

        List<CheckersMove> legalMoves = classicGame.getLegalMoves();
        assertEquals(1, legalMoves.size(), "Доступний має бути лише хід зі взяттям");
        assertTrue(legalMoves.get(0).isCapture());

        CheckersMove simpleMove = new CheckersMove(new Coordinate(6, 0), new Coordinate(5, 1), Optional.empty());
        assertFalse(classicGame.isValidMove(simpleMove));
        assertFalse(classicGame.makeMove(simpleMove));
    }

    @Test
    @DisplayName("Літаюча дамка не перестрибує через власну фігуру і не б'є, якщо за ціллю одразу стоїть інша фігура")
    void testFlyingKingObstacles() {
        clearBoard(classicGame);
        var board = classicGame.getBoard();

        Coordinate kingPos = new Coordinate(7, 0);

        // 1. Власна фігура на (5, 2) блокує діагональ (7, 0) -> (0, 7) для дамки
        board.set(kingPos, new CheckerPiece(PlayerRole.FIRST, true));
        board.set(new Coordinate(5, 2), new CheckerPiece(PlayerRole.FIRST, false));

        List<CheckersMove> moves = classicGame.getLegalMoves();
        assertTrue(moves.contains(new CheckersMove(kingPos, new Coordinate(6, 1), Optional.empty())));

        var forbiddenKingMoves = moves.stream()
                .filter(m -> m.from().equals(kingPos))
                .filter(m -> m.to().row() + m.to().col() == 7 && m.to().col() >= 2)
                .toList();
        assertTrue(forbiddenKingMoves.isEmpty(),
                "Недозволені ходи дамки за власною фігурою: " + forbiddenKingMoves);

        // 2. Дві фігури суперника підряд: (4, 3) та одразу за нею (3, 4) — місця для приземлення немає
        clearBoard(classicGame);
        board.set(kingPos, new CheckerPiece(PlayerRole.FIRST, true));
        board.set(new Coordinate(4, 3), new CheckerPiece(PlayerRole.SECOND, false));
        board.set(new Coordinate(3, 4), new CheckerPiece(PlayerRole.SECOND, false));

        List<CheckersMove> captureMoves = classicGame.getLegalMoves().stream()
                .filter(m -> m.from().equals(kingPos) && m.isCapture())
                .toList();
        assertTrue(captureMoves.isEmpty(),
                "Якщо одразу за фігурою суперника стоїть інша фігура, приземлення неможливе");
    }

    @Test
    @DisplayName("Перетворення простої шашки в дамку через взяття на останньому рядку")
    void testPromotionViaCaptureOnLastRow() {
        clearBoard(classicGame);
        var board = classicGame.getBoard();

        // Біла на (2, 1), чорна на (1, 2), вільна клітинка коронування (0, 3)
        board.set(new Coordinate(2, 1), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(1, 2), new CheckerPiece(PlayerRole.SECOND, false));

        CheckersMove captureToKing = new CheckersMove(
                new Coordinate(2, 1),
                new Coordinate(0, 3),
                Optional.of(new Coordinate(1, 2))
        );

        assertTrue(classicGame.makeMove(captureToKing));
        var pieceAtKingRow = board.get(new Coordinate(0, 3));
        assertTrue(pieceAtKingRow.isPresent());
        assertTrue(pieceAtKingRow.get().isKing(), "Шашка має стати дамкою після взяття на 0-му рядку");
        assertEquals(1, classicGame.getScore(PlayerRole.FIRST));
    }

    @Test
    @DisplayName("Гра завершується перемогою, коли у суперника не залишається легальних ходів")
    void testWinWhenOpponentHasNoMoves() {
        clearBoard(classicGame);
        var board = classicGame.getBoard();

        // Чорна шашка на (0, 1): клітинки (1, 0) і (1, 2) зайняті білими, а (2, 3) заблокована
        board.set(new Coordinate(0, 1), new CheckerPiece(PlayerRole.SECOND, false));
        board.set(new Coordinate(1, 0), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(1, 2), new CheckerPiece(PlayerRole.FIRST, false));
        board.set(new Coordinate(2, 3), new CheckerPiece(PlayerRole.FIRST, false));

        // Біла шашка на (5, 4) робить простий хід на (4, 5)
        board.set(new Coordinate(5, 4), new CheckerPiece(PlayerRole.FIRST, false));
        CheckersMove move = new CheckersMove(new Coordinate(5, 4), new Coordinate(4, 5), Optional.empty());

        assertTrue(classicGame.makeMove(move));
        assertTrue(classicGame.getResult().isFinished());
        assertEquals(Optional.of(PlayerRole.FIRST), classicGame.getResult().winner());
        assertTrue(classicGame.getLegalMoves().isEmpty());
        assertFalse(classicGame.makeMove(move), "Після завершення гри нові ходи не приймаються");
    }

    @Test
    @DisplayName("Міжнародні шашки: літаюча дамка на дошці 10x10")
    void testInternationalFlyingKing() {
        clearBoard(internationalGame);
        var board = internationalGame.getBoard();

        board.set(new Coordinate(8, 1), new CheckerPiece(PlayerRole.FIRST, true));
        CheckersMove longMove = new CheckersMove(new Coordinate(8, 1), new Coordinate(2, 7), Optional.empty());

        assertTrue(internationalGame.isValidMove(longMove));
        assertTrue(internationalGame.makeMove(longMove));
        assertTrue(board.get(new Coordinate(2, 7)).orElseThrow().isKing());
    }
}