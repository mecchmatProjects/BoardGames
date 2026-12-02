package boardgames.session;

import boardgames.games.checkers.*;
import boardgames.games.renju.*;

public final class GameCatalog {
    private GameCatalog() {}

    public static GameRegistry createDefaultRegistry() {
        GameRegistry registry = new GameRegistry();
        registerCheckers(registry);
        registerRenju(registry);
        // Інші учасники команди можуть додати виклик свого методу:
        // registerTicTacToe(registry);
        // registerDots(registry);
        return registry;
    }

    public static void registerRenju(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "renju",
                "Рендзю (Гомоку 5 в ряд)",
                "Дошка 15x15. Перемагає той, хто першим збудує лінію з 5 фішок по горизонталі, вертикалі або діагоналі.",
                RenjuGame::new,
                RenjuConsoleRenderer::new,
                RenjuConsoleParser::new
        ));
    }

    public static void registerCheckers(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "checkers-classic",
                "Класичні шашки (8x8)",
                "Дошка 8x8. Прості шашки б'ють як вперед, так і назад. Обов'язкове взяття.",
                ClassicCheckersGame::new,
                CheckersConsoleRenderer::new,
                CheckersConsoleParser::new
        ));

        registry.register(new GameDescriptor<>(
                "checkers-english",
                "Англійські шашки (8x8)",
                "Дошка 8x8. Прості шашки ходять і б'ють тільки вперед.",
                EnglishCheckersGame::new,
                CheckersConsoleRenderer::new,
                CheckersConsoleParser::new
        ));

        registry.register(new GameDescriptor<>(
                "checkers-international",
                "Міжнародні шашки (10x10)",
                "Дошка 10x10, по 20 шашок у кожного гравця. Бій назад дозволено.",
                InternationalCheckersGame::new,
                CheckersConsoleRenderer::new,
                CheckersConsoleParser::new
        ));
    }
}
