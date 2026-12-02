package boardgames.ai;

import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.games.renju.RenjuGame;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenjuBotTest {
    private final RenjuGame game = new RenjuGame();
    private final LineGameBot<RenjuGame> bot = new LineGameBot<>(RenjuGame.class,
            (position, point) -> position.getBoard().get(point),
            position -> RenjuGame.WIN_STREAK, RenjuGame::getBoardSize);

    @Test
    void blocksImmediateWinWithoutChangingTheBoard() {
        play(0, 0, 2, 0, 0, 1, 2, 2, 0, 2, 2, 4, 0, 3);

        Move.Place move = bot.chooseMove(game).orElseThrow();

        assertEquals(new Move.Place(0, 4), move);
        assertEquals(PlayerRole.SECOND, game.getCurrTurn());
        assertTrue(game.getBoard().isEmpty(move.to()));
        assertTrue(game.makeMove(move));
    }

    @Test
    void winsInsteadOfBlockingOpponent() {
        play(0, 0, 2, 0, 0, 1, 2, 1, 0, 2, 2, 2, 0, 3, 2, 3);

        Move.Place move = bot.chooseMove(game).orElseThrow();

        assertEquals(new Move.Place(0, 4), move);
        assertTrue(game.makeMove(move));
        assertEquals(PlayerRole.FIRST, game.getResult().winner().orElseThrow());
        assertTrue(bot.chooseMove(game).isEmpty());
    }

    private void play(int... coordinates) {
        for (int i = 0; i < coordinates.length; i += 2) {
            assertTrue(game.makeMove(new Move.Place(coordinates[i], coordinates[i + 1])));
        }
    }
}
