package boardgames.session;

import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.games.dots.DotsGame;
import boardgames.games.renju.RenjuGame;
import boardgames.games.tictactoe.TicTacToeGame;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.ArchivedMove;
import boardgames.storage.GameHistoryRepository.GameSummary;

import java.util.Objects;

import static boardgames.storage.GameHistoryRepository.PLACE_TYPE;

final class PlacementReplay extends GameReplay<Game<Move.Place>> {
    PlacementReplay(ArchivedGame archive, GameRegistry registry) {
        super(archive, registry, descriptor -> createInitialGame(archive.summary(), descriptor));
    }

    private static Game<Move.Place> createInitialGame(GameSummary summary, GameDescriptor<?> descriptor) {
        Game<?> game = descriptor.gameFactory().get();
        if (game instanceof DotsGame dots) {
            validateFormat(summary, DotsGame.RULES_VERSION, dots.getBoardSize());
            return dots;
        }
        if (game instanceof RenjuGame renju) {
            validateFormat(summary, RenjuGame.RULES_VERSION, renju.getBoardSize());
            return renju;
        }
        if (game instanceof TicTacToeGame ticTacToe) {
            validateFormat(summary, TicTacToeGame.RULES_VERSION, ticTacToe.isInfinite() ? null : ticTacToe.getSize());
            return ticTacToe;
        }
        throw new IllegalArgumentException("Ця гра не підтримує відтворення ходів.");
    }

    private static void validateFormat(GameSummary summary, int rulesVersion, Integer size) {
        if (summary.rulesVersion() != rulesVersion) {
            throw new IllegalArgumentException("Ця версія правил не підтримується.");
        }
        if (!Objects.equals(summary.boardRows(), size) || !Objects.equals(summary.boardCols(), size)) {
            throw new IllegalArgumentException("Початкова дошка не відповідає збереженій партії.");
        }
    }

    @Override
    protected void applyMove(Game<Move.Place> target, ArchivedMove recorded) {
        if (!PLACE_TYPE.equals(recorded.moveType()) || !target.makeMove(parsePlacement(recorded))) {
            throw invalidStep(recorded.stepNumber());
        }
    }
}
