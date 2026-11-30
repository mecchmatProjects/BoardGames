package boardgames.session;

import boardgames.core.Game;
import boardgames.core.Move;

import java.util.function.Supplier;

public record GameDescriptor<M extends Move>(
        String id,
        String title,
        String description,
        Supplier<Game<M>> gameFactory,
        Supplier<BoardRenderer<M>> rendererFactory,
        Supplier<MoveParser<M>> parserFactory
) {}