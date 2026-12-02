package boardgames.session;

import boardgames.ai.CheckersBot;
import boardgames.ai.LineGameBot;
import boardgames.games.checkers.*;
import boardgames.games.dots.*;
import boardgames.games.go.*;
import boardgames.games.renju.*;
import boardgames.games.tictactoe.GameMode;
import boardgames.games.tictactoe.TicTacToeConsoleParser;
import boardgames.games.tictactoe.TicTacToeGame;
import boardgames.games.tictactoe.TicTacToeRenderer;

import java.util.Locale;
import java.util.Optional;

public final class GameCatalog {
    private GameCatalog() {}

    public static GameRegistry createDefaultRegistry() {
        GameRegistry registry = new GameRegistry();
        registerCheckers(registry);
        registerDots(registry);
        registerGo(registry);
        registerRenju(registry);
        registerTicTacToe(registry);
        return registry;
    }

    public static void registerDots(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "dots",
                "Точки (15x15)",
                "Дошка 15x15. Оточуйте точки суперника замкненим контуром, щоб захопити їх у полон.",
                DotsGame::new,
                DotsConsoleRenderer::new,
                DotsConsoleParser::new,
                Optional.of(DotsBot::new)
        ));
    }

    public static void registerRenju(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "renju",
                "Рендзю (Гомоку 5 в ряд)",
                "Дошка 15x15. Перемагає той, хто першим збудує лінію з 5 фішок по горизонталі, вертикалі або діагоналі.",
                RenjuGame::new,
                RenjuConsoleRenderer::new,
                RenjuConsoleParser::new,
                Optional.of(() -> new LineGameBot<>(RenjuGame.class,
                        (game, point) -> game.getBoard().get(point),
                        game -> RenjuGame.WIN_STREAK, RenjuGame::getBoardSize))
        ));
    }

    public static void registerTicTacToe(GameRegistry registry) {
        for (GameMode mode : GameMode.values()) {
            String field = mode.isInfinite()
                    ? "нескінченне поле"
                    : mode.getSize() + "x" + mode.getSize();
            registry.register(new GameDescriptor<>(
                    "tictactoe-" + mode.name().toLowerCase(Locale.ROOT),
                    "Хрестики-нулики (" + field + ")",
                    "Перемагає той, хто першим збере " + mode.getWinLength() + " своїх знаків у ряд.",
                    () -> new TicTacToeGame(mode),
                    TicTacToeRenderer::new,
                    () -> new TicTacToeConsoleParser(mode),
                    Optional.of(() -> new LineGameBot<>(TicTacToeGame.class, TicTacToeGame::getCellOwner,
                            TicTacToeGame::getWinLength, TicTacToeGame::getSize))
            ));
        }
    }

    public static void registerGo(GameRegistry registry) {
        registry.register(new GameDescriptor<>(
                "go",
                "Го (9x9)",
                "Дошка 9x9. Оточуйте камені та вільну територію, комі 7,5 очка для білих, завершення після двох пасів.",
                GoGame::new,
                GoConsoleRenderer::new,
                GoConsoleParser::new,
                Optional.of(GoBot::new)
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
