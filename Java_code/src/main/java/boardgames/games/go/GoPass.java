package boardgames.games.go;

import boardgames.core.Coordinate;
import boardgames.core.Move;

public enum GoPass implements Move {
    INSTANCE;

    /** Пас не має цільового перетину. */
    @Override
    public Coordinate getTo() {
        return null;
    }

    @Override
    public String toString() {
        return "Пас";
    }
}
