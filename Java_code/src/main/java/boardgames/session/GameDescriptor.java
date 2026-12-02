package boardgames.session;

import boardgames.ai.BotStrategy;
import boardgames.core.Game;
import boardgames.core.Move;

import java.util.Optional;
import java.util.function.Supplier;

public record GameDescriptor<M extends Move>(
        String id,
        String title,
        String description,
        Supplier<Game<M>> gameFactory,
        Supplier<BoardRenderer<M>> rendererFactory,
        Supplier<MoveParser<M>> parserFactory,
        Optional<Supplier<BotStrategy<M>>> botFactory
) {
    public GameDescriptor(
            String id, String title, String description, Supplier<Game<M>> gameFactory,
            Supplier<BoardRenderer<M>> rendererFactory, Supplier<MoveParser<M>> parserFactory
    ) {
        this(id, title, description, gameFactory, rendererFactory, parserFactory, Optional.empty());
    }
}
