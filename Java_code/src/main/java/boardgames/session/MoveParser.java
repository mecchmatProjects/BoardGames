package boardgames.session;

import java.util.Optional;
import java.util.Scanner;

@FunctionalInterface
public interface MoveParser<M> {
    Optional<M> parse(Scanner scanner);

    /** Чи завершився останній виклик parse явною командою виходу. */
    default boolean isExitRequested() {
        return false;
    }
}
