package boardgames.ai;

import boardgames.core.Coordinate;
import boardgames.core.PlayerRole;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckerPiece;
import boardgames.games.checkers.CheckersMove;
import boardgames.games.checkers.ClassicCheckersGame;
import boardgames.games.checkers.EnglishCheckersGame;
import boardgames.games.checkers.InternationalCheckersGame;
import boardgames.session.GameSession;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CheckersBotTest {
    private final CheckersBot bot = new CheckersBot(new Random(7));

    @Test
    void choosesCaptureWithASecondJumpAndRespectsForcedContinuation() {
        var game = new EnglishCheckersGame();
        clearBoard(game);
        place(game, PlayerRole.FIRST, 5, 0);
        place(game, PlayerRole.FIRST, 5, 2);
        place(game, PlayerRole.SECOND, 4, 1);
        place(game, PlayerRole.SECOND, 4, 3);
        place(game, PlayerRole.SECOND, 2, 5);

        var first = bot.chooseMove(game).orElseThrow();
        assertEquals(new Coordinate(5, 2), first.from());
        assertEquals(new Coordinate(3, 4), first.to());
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
        assertEquals(0, game.getScore(PlayerRole.FIRST));
        assertTrue(game.getBoard().get(new Coordinate(4, 3)).isPresent());
        assertTrue(game.getBoard().isEmpty(first.to()));

        assertTrue(game.makeMove(first));
        assertEquals(PlayerRole.FIRST, game.getCurrTurn());
        var second = bot.chooseMove(game).orElseThrow();
        assertEquals(new Coordinate(3, 4), second.from());
        assertEquals(new Coordinate(1, 6), second.to());
        assertEquals(1, game.getScore(PlayerRole.FIRST));
        assertTrue(game.getBoard().get(new Coordinate(2, 5)).isPresent());
        assertTrue(game.makeMove(second));
        assertEquals(2, game.getScore(PlayerRole.FIRST));
    }

    @Test
    void avoidsAnImmediateOpponentCapture() {
        var game = new EnglishCheckersGame();
        clearBoard(game);
        place(game, PlayerRole.FIRST, 5, 2);
        place(game, PlayerRole.SECOND, 3, 0);

        assertEquals(2, game.getLegalMoves().size());
        var move = bot.chooseMove(game).orElseThrow();
        assertEquals(new Coordinate(4, 3), move.to());
    }

    @Test
    void prefersPromotionWhenItIsSafe() {
        var game = new ClassicCheckersGame();
        clearBoard(game);
        place(game, PlayerRole.FIRST, 1, 0);
        place(game, PlayerRole.FIRST, 5, 2);
        place(game, PlayerRole.SECOND, 2, 7);

        var move = bot.chooseMove(game).orElseThrow();
        assertEquals(new Coordinate(0, 1), move.to());
        assertTrue(game.makeMove(move));
        assertTrue(game.getBoard().get(move.to()).orElseThrow().isKing());
    }

    @Test
    void gameContinuesWhenBotPromotesWithoutACapture() {
        for (var game : variants()) {
            clearBoard(game);
            int lastRow = game.getBoard().rows() - 1;
            place(game, PlayerRole.FIRST, 3, 0);
            place(game, PlayerRole.SECOND, lastRow - 1, 1);
            var session = sessionAgainstBot(game);
            assertTrue(session.executeMove(game.findLegalMove(new Coordinate(3, 0), new Coordinate(2, 1))
                    .orElseThrow()));
            assertTrue(session.getCurrentPlayer().isBot());

            var promotion = bot.chooseMove(game).orElseThrow();
            assertEquals(lastRow, promotion.to().row());
            assertFalse(promotion.isCapture());
            assertTrue(session.executeMove(promotion));
            assertTrue(game.getBoard().get(promotion.to()).orElseThrow().isKing());
            assertFalse(session.isFinished());
            assertEquals(PlayerRole.FIRST, session.getCurrentTurn());
            assertTrue(session.executeMove(game.findLegalMove(new Coordinate(2, 1), new Coordinate(1, 0))
                    .orElseThrow()));
        }
    }

    @Test
    void gameContinuesWhenBotPromotesByCapturingAndHumanCanStillMove() {
        for (var game : variants()) {
            clearBoard(game);
            int lastRow = game.getBoard().rows() - 1;
            place(game, PlayerRole.FIRST, 3, 0);
            place(game, PlayerRole.FIRST, lastRow, 0);
            place(game, PlayerRole.SECOND, lastRow - 2, 0);
            var session = sessionAgainstBot(game);
            var sacrificed = new Coordinate(lastRow - 1, 1);
            assertTrue(session.executeMove(game.findLegalMove(new Coordinate(lastRow, 0), sacrificed)
                    .orElseThrow()));

            var promotion = bot.chooseMove(game).orElseThrow();
            assertEquals(new Coordinate(lastRow, 2), promotion.to());
            assertEquals(sacrificed, promotion.capturedCoord().orElseThrow());
            assertTrue(session.executeMove(promotion));
            assertTrue(game.getBoard().get(promotion.to()).orElseThrow().isKing());
            assertTrue(game.getBoard().isEmpty(sacrificed));
            assertFalse(session.isFinished());
            assertEquals(PlayerRole.FIRST, session.getCurrentTurn());
            assertTrue(session.executeMove(game.findLegalMove(new Coordinate(3, 0), new Coordinate(2, 1))
                    .orElseThrow()));
        }
    }

    @Test
    void choosesLegalMovesInAllVariantsAndVariesBetweenEqualOpenings() {
        for (var game : variants()) {
            var legal = game.getLegalMoves();
            var choices = new HashSet<>();
            for (int attempt = 0; attempt < 8; attempt++) {
                var move = bot.chooseMove(game).orElseThrow();
                assertTrue(legal.contains(move));
                choices.add(move);
            }
            assertTrue(choices.size() > 1);
            assertEquals(PlayerRole.FIRST, game.getCurrTurn());
            assertEquals(legal, game.getLegalMoves());
        }
    }

    @Test
    void returnsNoMoveWhenGameIsOverOrNoMoveIsAvailable() {
        var game = new EnglishCheckersGame();
        clearBoard(game);
        assertTrue(bot.chooseMove(game).isEmpty());
        place(game, PlayerRole.FIRST, 5, 2);
        place(game, PlayerRole.SECOND, 4, 3);
        assertTrue(game.makeMove(bot.chooseMove(game).orElseThrow()));
        assertTrue(game.getResult().isFinished());
        assertTrue(bot.chooseMove(game).isEmpty());
    }

    private void place(AbstractCheckersGame game, PlayerRole owner, int row, int col) {
        game.getBoard().set(new Coordinate(row, col), new CheckerPiece(owner, false));
    }

    private List<AbstractCheckersGame> variants() {
        return List.of(new ClassicCheckersGame(), new EnglishCheckersGame(), new InternationalCheckersGame());
    }

    private GameSession<CheckersMove> sessionAgainstBot(AbstractCheckersGame game) {
        return new GameSession<>(game, GameSession.SessionPlayer.human(PlayerRole.FIRST),
                new GameSession.SessionPlayer(PlayerRole.SECOND, "Бот", true));
    }

    private void clearBoard(AbstractCheckersGame game) {
        var board = game.getBoard();
        for (int row = 0; row < board.rows(); row++) {
            for (int col = 0; col < board.cols(); col++) {
                board.clear(new Coordinate(row, col));
            }
        }
    }
}
