package boardgames.session;

import boardgames.core.Game;
import boardgames.core.GameResult;
import boardgames.core.Move;
import boardgames.core.PlayerRole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class GameSession<M extends Move> {

    public record PlayedMove<M extends Move>(PlayerRole player, M move) {}

    public record SessionPlayer(PlayerRole role, String name, boolean isBot) {
        public SessionPlayer {
            Objects.requireNonNull(role, "role must not be null");
            Objects.requireNonNull(name, "name must not be null");
        }

        public static SessionPlayer human(PlayerRole role) {
            return new SessionPlayer(role, role.getDefaultName(), false);
        }
    }

    private final Game<M> game;
    private final Map<PlayerRole, SessionPlayer> players = new EnumMap<>(PlayerRole.class);
    private final List<M> moveHistory = new ArrayList<>();
    private final List<PlayedMove<M>> playedMoves = new ArrayList<>();

    public GameSession(Game<M> game) {
        this(game, SessionPlayer.human(PlayerRole.FIRST), SessionPlayer.human(PlayerRole.SECOND));
    }

    public GameSession(Game<M> game, SessionPlayer firstPlayer, SessionPlayer secondPlayer) {
        this.game = Objects.requireNonNull(game, "game must not be null");
        this.players.put(PlayerRole.FIRST, Objects.requireNonNull(firstPlayer, "firstPlayer must not be null"));
        this.players.put(PlayerRole.SECOND, Objects.requireNonNull(secondPlayer, "secondPlayer must not be null"));
    }

    public Game<M> getGame() {
        return game;
    }

    public SessionPlayer getPlayer(PlayerRole role) {
        return players.get(role);
    }

    public SessionPlayer getCurrentPlayer() {
        return players.get(getCurrentTurn());
    }

    public boolean executeMove(M move) {
        PlayerRole player = game.getCurrTurn();
        boolean success = game.makeMove(move);
        if (success) {
            moveHistory.add(move);
            playedMoves.add(new PlayedMove<>(player, move));
        }
        return success;
    }

    public List<M> getMoveHistory() {
        return Collections.unmodifiableList(moveHistory);
    }

    public List<PlayedMove<M>> getPlayedMoves() {
        return Collections.unmodifiableList(playedMoves);
    }

    public boolean isFinished() {
        return game.getResult().isFinished();
    }

    public GameResult getResult() {
        return game.getResult();
    }

    public PlayerRole getCurrentTurn() {
        return game.getCurrTurn();
    }
}
