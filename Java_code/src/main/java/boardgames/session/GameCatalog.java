package boardgames.session;

import boardgames.games.checkers.*;
import boardgames.games.go.GoConsoleParser;
import boardgames.games.go.GoConsoleRenderer;
import boardgames.games.go.GoGame;

public final class GameCatalog {
    private GameCatalog() {}

    public static GameRegistry createDefaultRegistry() {
        GameRegistry registry = new GameRegistry();
        registerCheckers(registry);
        registerGo(registry);
        // Інші учасники команди можуть додати виклик свого методу:
        // registerTicTacToe(registry);
        // registerRenju(registry);
        // registerDots(registry);
        return registry;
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

    public static void registerGo(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "go",
                "Го (9×9)",
                "Два паси поспіль завершують партію. Білі отримують 7,5 очка комі.",
                GoGame::new,
                GoConsoleRenderer::new,
                GoConsoleParser::new
        ));
    }
}
