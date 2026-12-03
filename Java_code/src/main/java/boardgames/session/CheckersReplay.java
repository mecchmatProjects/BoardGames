package boardgames.session;

import boardgames.core.Coordinate;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckersMove;
import boardgames.storage.GameHistoryRepository;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.ArchivedMove;
import boardgames.storage.GameHistoryRepository.GameSummary;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public class CheckersReplay extends GameReplay<AbstractCheckersGame> {
    private static final Pattern MOVE_PAYLOAD = Pattern.compile(
            "\\{\"from\":\\[([0-9]+),([0-9]+)\\],\"to\":\\[([0-9]+),([0-9]+)\\]\\}");

    public CheckersReplay(ArchivedGame archive, GameRegistry registry) {
        super(archive, registry, descriptor -> createInitialGame(archive.summary(), descriptor));
    }

    private static AbstractCheckersGame createInitialGame(GameSummary summary, GameDescriptor<?> descriptor) {
        if (summary.rulesVersion() != AbstractCheckersGame.RULES_VERSION) {
            throw new IllegalArgumentException("Ця версія правил шашок не підтримується.");
        }
        if (!(descriptor.gameFactory().get() instanceof AbstractCheckersGame checkers)
                || !Objects.equals(summary.boardRows(), checkers.getBoard().rows())
                || !Objects.equals(summary.boardCols(), checkers.getBoard().cols())) {
            throw new IllegalArgumentException("Початкова дошка не відповідає збереженій партії шашок.");
        }
        return checkers;
    }

    @Override
    protected void applyMove(AbstractCheckersGame target, ArchivedMove recorded) {
        int stepNumber = recorded.stepNumber();
        if (!GameHistoryRepository.CHECKERS_MOVE_TYPE.equals(recorded.moveType())) {
            throw invalidStep(stepNumber);
        }
        var coordinates = MOVE_PAYLOAD.matcher(recorded.payload());
        if (!coordinates.matches()) {
            throw invalidStep(stepNumber);
        }

        CheckersMove move;
        try {
            move = new CheckersMove(
                    new Coordinate(Integer.parseInt(coordinates.group(1)), Integer.parseInt(coordinates.group(2))),
                    new Coordinate(Integer.parseInt(coordinates.group(3)), Integer.parseInt(coordinates.group(4))),
                    Optional.empty());
        } catch (NumberFormatException exception) {
            throw invalidStep(stepNumber);
        }
        if (!target.makeMove(move)) {
            throw invalidStep(stepNumber);
        }
    }
}
