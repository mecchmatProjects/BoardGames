package boardgames.session;

import boardgames.core.Move;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameRegistry {
    private final List<GameDescriptor<?>> registeredGames = new ArrayList<>();

    public <M extends Move> void register(GameDescriptor<M> descriptor) {
        registeredGames.add(descriptor);
    }

    public List<GameDescriptor<?>> getGames() {
        return Collections.unmodifiableList(registeredGames);
    }
}