package boardgames.session;

import boardgames.core.Coordinate;
import boardgames.games.checkers.AbstractCheckersGame;
import boardgames.games.checkers.CheckersMove;
import boardgames.storage.GameHistoryRepository;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.ArchivedMove;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public class CheckersReplay {
    private static final Pattern MOVE_PAYLOAD = Pattern.compile(
            "\\{\"from\":\\[([0-9]+),([0-9]+)\\],\"to\":\\[([0-9]+),([0-9]+)\\]\\}");

    private final ArchivedGame archive;
    private final GameDescriptor<?> descriptor;
    private AbstractCheckersGame game;
    private int step;

    public CheckersReplay(ArchivedGame archive, GameRegistry registry) {
        this.archive = archive;
        if (archive.summary().rulesVersion() != AbstractCheckersGame.RULES_VERSION) {
            throw new IllegalArgumentException("Ця версія правил шашок не підтримується.");
        }
        descriptor = registry.getGames().stream()
                .filter(entry -> entry.id().equals(archive.summary().gameType()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Режим збереженої партії відсутній у каталозі."));
        game = createInitialGame();
    }

    public AbstractCheckersGame getGame() {
        return game;
    }

    public int getStep() {
        return step;
    }

    public int getTotalSteps() {
        return archive.moves().size();
    }

    public boolean next() {
        if (step == getTotalSteps()) {
            return false;
        }
        applyStep(game, step);
        step++;
        return true;
    }

    public boolean previous() {
        if (step == 0) {
            return false;
        }
        AbstractCheckersGame previousGame = createInitialGame();
        for (int moveIndex = 0; moveIndex < step - 1; moveIndex++) {
            applyStep(previousGame, moveIndex);
        }
        game = previousGame;
        step--;
        return true;
    }

    private AbstractCheckersGame createInitialGame() {
        if (!(descriptor.gameFactory().get() instanceof AbstractCheckersGame checkers)
                || !Objects.equals(archive.summary().boardRows(), checkers.getBoard().rows())
                || !Objects.equals(archive.summary().boardCols(), checkers.getBoard().cols())) {
            throw new IllegalArgumentException("Початкова дошка не відповідає збереженій партії шашок.");
        }
        return checkers;
    }

    private void applyStep(AbstractCheckersGame target, int moveIndex) {
        ArchivedMove recorded = archive.moves().get(moveIndex);
        int stepNumber = moveIndex + 1;
        if (recorded.stepNumber() != stepNumber || recorded.player() != target.getCurrTurn()
                || !GameHistoryRepository.CHECKERS_MOVE_TYPE.equals(recorded.moveType())) {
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

    private IllegalArgumentException invalidStep(int stepNumber) {
        return new IllegalArgumentException("Не вдалося відтворити крок " + stepNumber + ".");
    }
}
