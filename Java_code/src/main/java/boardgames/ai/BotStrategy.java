package boardgames.ai;

import boardgames.core.Game;
import boardgames.core.Move;

import java.util.Optional;

/** Спосіб вибору ходу ботом для конкретної гри. */
public interface BotStrategy<M extends Move> {
    /** Опис пріоритетів вибору ходу та обмежень пошуку, якщо він використовується. */
    String getDescription();

    /**
     * Вибирає легальний хід для гравця, чия зараз черга.
     * Повертає порожній результат, якщо партія завершена або легальних ходів немає.
     * Стан переданої гри має залишатися незмінним. Хід виконує ігрова сесія.
     */
    Optional<M> chooseMove(Game<M> game);
}
