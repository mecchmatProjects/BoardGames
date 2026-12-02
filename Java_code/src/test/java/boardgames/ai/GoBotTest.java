package boardgames.ai;

import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.games.go.GoBot;
import boardgames.games.go.GoGame;
import boardgames.games.go.GoPass;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoBotTest {
    @Test
    void goBotCapturesGroupWithoutChangingOriginalPosition() {
        GoGame game = new GoGame();
        for (Move move : new Move[]{new Move.Place(1, 0), new Move.Place(0, 0),
                new Move.Place(1, 1), new Move.Place(0, 1)}) {
            assertTrue(game.makeMove(move));
        }

        Move move = new GoBot().chooseMove(game).orElseThrow();

        assertEquals(new Move.Place(0, 2), move);
        assertEquals(PlayerRole.SECOND, game.getStoneAt(new Move.Place(0, 0).to()).orElseThrow());
        assertTrue(game.makeMove(move));
        assertTrue(game.getStoneAt(new Move.Place(0, 0).to()).isEmpty());
    }

    @Test
    void passesWhenTheOnlyEmptyPointWouldBeSelfCapture() {
        GoGame game = new GoGame();
        int size = game.getBoardSize();
        int placements = size * size - 1;
        for (int index = 0; index < placements; index++) {
            assertTrue(game.makeMove(new Move.Place(index / size, index % size)));
            assertTrue(game.makeMove(GoPass.INSTANCE));
        }

        GoBot bot = new GoBot();
        Move move = bot.chooseMove(game).orElseThrow();

        assertEquals(GoPass.INSTANCE, move);
        assertTrue(game.makeMove(move));
        assertTrue(game.getResult().isFinished());
        assertTrue(bot.chooseMove(game).isEmpty());
    }
}
