package boardgames.games.checkers;

import boardgames.core.Coordinate;
import boardgames.core.Move;

import java.util.List;
import java.util.Optional;

public record CheckersMove(
        Coordinate from,
        Coordinate to,
        Optional<Coordinate> capturedCoord,
        List<Coordinate> path // зручно для мульти-бою; для звичайного ходу можна тримати [from, to]
) implements Move {

    public CheckersMove(Coordinate from, Coordinate to, Optional<Coordinate> capturedCoord) {
        this(from, to, capturedCoord, List.of(from, to));
    }

    public boolean isCapture() {
        return capturedCoord.isPresent();
    }

    @Override
    public String toString() {
        if (isCapture()) {
            return String.format("%s x %s (взято %s)", from, to, capturedCoord.get());
        }
        return String.format("%s -> %s", from, to);
    }

    @Override
    public Coordinate getTo() {
        return to;
    }
}