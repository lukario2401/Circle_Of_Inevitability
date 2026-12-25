package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What answers a killing blow, in this order: The Fork, Prepared Death, Eternal Life. One blow spends one save.
 * STUB by part 1, so the other parts can build: part 6 owns this file.
 */
public final class SpindleSaves {
    private SpindleSaves() {}

    public enum Save { THE_FORK, PREPARED_DEATH, ETERNAL_LIFE }

    @FunctionalInterface
    public interface SavedListener {
        void saved(ServerPlayer player, Save how, DamageSource from);
    }

    static final List<SavedListener> SAVED = new CopyOnWriteArrayList<>();

    /** Told each time the spindle kept its bearer from dying. Add it once, in SpindleWiring. */
    public static void onSaved(SavedListener listener) {
        SAVED.add(listener);
    }
}
