package boardgames.ai;

import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.core.PlayerRole;
import boardgames.games.dots.DotsBot;
import boardgames.games.dots.DotsGame;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DotsBotTest {
    @Test
    void dotsBotClosesContourWithoutChangingOriginalPosition() {
        DotsGame game = new DotsGame(10);
        play(game, 1, 2, 2, 2, 3, 2, 8, 8, 2, 1, 8, 9);

        Move.Place move = new DotsBot().chooseMove(game).orElseThrow();

        assertEquals(new Move.Place(2, 3), move);
        assertEquals(6, game.getMoveHistory().size());
        assertEquals(0, game.getScore(PlayerRole.FIRST));
        assertTrue(game.makeMove(move));
        assertEquals(1, game.getScore(PlayerRole.FIRST));
    }

    private static void play(Game<Move.Place> game, int... coordinates) {
        for (int i = 0; i < coordinates.length; i += 2) {
            assertTrue(game.makeMove(new Move.Place(coordinates[i], coordinates[i + 1])));
        }
    }
}
