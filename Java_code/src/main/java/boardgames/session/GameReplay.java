package boardgames.session;

import boardgames.core.Game;
import boardgames.core.Move;
import boardgames.storage.GameHistoryRepository.ArchivedGame;
import boardgames.storage.GameHistoryRepository.ArchivedMove;

import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

abstract class GameReplay<G extends Game<?>> {
    private static final Pattern PLACEMENT = Pattern.compile("\\{\"to\":\\[(-?[0-9]+),(-?[0-9]+)\\]\\}");
    private final ArchivedGame archive;
    private final Supplier<G> gameFactory;
    private G game;
    private int step;

    protected GameReplay(ArchivedGame archive, GameRegistry registry,
            Function<GameDescriptor<?>, G> createInitialGame) {
        this.archive = archive;
        GameDescriptor<?> descriptor = registry.getGames().stream()
                .filter(entry -> entry.id().equals(archive.summary().gameType()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Режим збереженої партії відсутній у каталозі."));
        gameFactory = () -> createInitialGame.apply(descriptor);
        game = gameFactory.get();
    }

    public G getGame() {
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
        G previousGame = gameFactory.get();
        for (int moveIndex = 0; moveIndex < step - 1; moveIndex++) {
            applyStep(previousGame, moveIndex);
        }
        game = previousGame;
        step--;
        return true;
    }

    private void applyStep(G target, int moveIndex) {
        ArchivedMove recorded = archive.moves().get(moveIndex);
        int stepNumber = moveIndex + 1;
        if (recorded.stepNumber() != stepNumber || recorded.player() != target.getCurrTurn()) {
            throw invalidStep(stepNumber);
        }
        applyMove(target, recorded);
    }

    protected abstract void applyMove(G target, ArchivedMove recorded);

    protected static Move.Place parsePlacement(ArchivedMove recorded) {
        var coordinates = PLACEMENT.matcher(recorded.payload());
        if (!coordinates.matches()) {
            throw invalidStep(recorded.stepNumber());
        }
        try {
            return new Move.Place(Integer.parseInt(coordinates.group(1)), Integer.parseInt(coordinates.group(2)));
        } catch (NumberFormatException exception) {
            throw invalidStep(recorded.stepNumber());
        }
    }

    protected static IllegalArgumentException invalidStep(int stepNumber) {
        return new IllegalArgumentException("Не вдалося відтворити крок " + stepNumber + ".");
    }
}
