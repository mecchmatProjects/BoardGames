package boardgames.session;

import boardgames.ai.CheckersBot;
import boardgames.games.checkers.*;
import boardgames.games.go.*;

import java.util.Optional;

public final class GameCatalog {
    private GameCatalog() {}

    public static GameRegistry createDefaultRegistry() {
        GameRegistry registry = new GameRegistry();
        registerCheckers(registry);
        registerGo(registry);
        return registry;
    }

    public static void registerGo(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "go",
                "Го (9x9)",
                "Дошка 9x9. Оточуйте камені та вільну територію, комі 7,5 очка для білих, завершення після двох пасів.",
                GoGame::new,
                GoConsoleRenderer::new,
                GoConsoleParser::new
        ));
    }

    public static void registerCheckers(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "checkers-classic",
                "Класичні шашки (8x8)",
                "Дошка 8x8. Прості шашки б'ють як вперед, так і назад. Обов'язкове взяття.",
                ClassicCheckersGame::new,
                CheckersConsoleRenderer::new,
                CheckersConsoleParser::new,
                Optional.of(CheckersBot::new)
        ));

        registry.register(new GameDescriptor<>(
                "checkers-english",
                "Англійські шашки (8x8)",
                "Дошка 8x8. Прості шашки ходять і б'ють тільки вперед.",
                EnglishCheckersGame::new,
                CheckersConsoleRenderer::new,
                CheckersConsoleParser::new,
                Optional.of(CheckersBot::new)
        ));

        registry.register(new GameDescriptor<>(
                "checkers-international",
                "Міжнародні шашки (10x10)",
                "Дошка 10x10, по 20 шашок у кожного гравця. Бій назад дозволено.",
                InternationalCheckersGame::new,
                CheckersConsoleRenderer::new,
                CheckersConsoleParser::new,
                Optional.of(CheckersBot::new)
        ));
    }
}