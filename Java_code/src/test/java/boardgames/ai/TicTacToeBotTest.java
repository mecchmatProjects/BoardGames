package boardgames.ai;

import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.games.tictactoe.GameMode;
import boardgames.games.tictactoe.TicTacToeGame;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicTacToeBotTest {
    @Test
    void classicBotWinsInsteadOfBlocking() {
        TicTacToeGame game = new TicTacToeGame();
        var bot = createBot();
        play(game, 0, 0, 1, 0, 0, 1, 1, 1);
        Move.Place move = bot.chooseMove(game).orElseThrow();
        assertEquals(new Move.Place(0, 2), move);
        assertTrue(game.makeMove(move));
        assertTrue(bot.chooseMove(game).isEmpty());
    }

    @Test
    void infiniteBotBlocksFiveInARowAtNegativeCoordinates() {
        TicTacToeGame game = new TicTacToeGame(GameMode.INFINITE);
        play(game, -2, -4, -2, -5, -2, -3, 0, 0, -2, -2, 0, 2, -2, -1);

        Move.Place move = createBot().chooseMove(game).orElseThrow();

        assertEquals(new Move.Place(-2, 0), move);
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
        assertTrue(game.getCellOwner(move.to()).isEmpty());
        assertTrue(game.makeMove(move));
    }

    private static LineGameBot<TicTacToeGame> createBot() {
        return new LineGameBot<>(TicTacToeGame.class, TicTacToeGame::getCellOwner,
                TicTacToeGame::getWinLength, TicTacToeGame::getSize);
    }

    private static void play(Game<Move.Place> game, int... coordinates) {
        for (int i = 0; i < coordinates.length; i += 2) {
            assertTrue(game.makeMove(new Move.Place(coordinates[i], coordinates[i + 1])));
        }
    }
}
