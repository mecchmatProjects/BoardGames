package boardgames.session;

import boardgames.core.Move;
import boardgames.games.go.GoGame;
import boardgames.games.go.GoPass;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.ArchivedMove;
import boardgames.storage.GameHistoryRepository.GameSummary;

import java.util.Objects;

import static boardgames.storage.GameHistoryRepository.GO_PASS_TYPE;
import static boardgames.storage.GameHistoryRepository.GO_PLACE_TYPE;

final class GoReplay extends GameReplay<GoGame> {
    GoReplay(ArchivedGame archive, GameRegistry registry) {
        super(archive, registry, descriptor -> createInitialGame(archive.summary(), descriptor));
    }

    private static GoGame createInitialGame(GameSummary summary, GameDescriptor<?> descriptor) {
        if (summary.rulesVersion() != GoGame.RULES_VERSION) {
            throw new IllegalArgumentException("Ця версія правил Го не підтримується.");
        }
        if (!(descriptor.gameFactory().get() instanceof GoGame go)
                || !Objects.equals(summary.boardRows(), go.getBoardSize())
                || !Objects.equals(summary.boardCols(), go.getBoardSize())) {
            throw new IllegalArgumentException("Початкова дошка не відповідає збереженій партії Го.");
        }
        return go;
    }

    @Override
    protected void applyMove(GoGame target, ArchivedMove recorded) {
        int step = recorded.stepNumber();
        Move move = switch (recorded.moveType()) {
            case GO_PASS_TYPE -> {
                if (!"{}".equals(recorded.payload())) {
                    throw invalidStep(step);
                }
                yield GoPass.INSTANCE;
            }
            case GO_PLACE_TYPE -> parsePlacement(recorded);
            default -> throw invalidStep(step);
        };
        if (!target.makeMove(move)) {
            throw invalidStep(step);
        }
    }

}
