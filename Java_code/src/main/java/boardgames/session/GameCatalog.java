package boardgames.session;

import boardgames.games.checkers.*;
import boardgames.games.dots.*;

public final class GameCatalog {
    private GameCatalog() {}

    public static GameRegistry createDefaultRegistry() {
        GameRegistry registry = new GameRegistry();
        registerCheckers(registry);
        registerDots(registry);
        // Інші учасники команди можуть додати виклик свого методу:
        // registerTicTacToe(registry);
        // registerRenju(registry);
        return registry;
    }

    public static void registerDots(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "dots",
                "Точки (15x15)",
                "Дошка 15x15. Оточуйте точки суперника замкненим контуром, щоб захопити їх у полон.",
                DotsGame::new,
                DotsConsoleRenderer::new,
                DotsConsoleParser::new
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
