package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Told each time the hourglass kept its holder from dying. STUB from part 1: part 6 owns this file. */
public final class SavedByTheGlass {
    /** What saved them. */
    public enum By { SAND_SELF, ONE_VIRUS }

    @FunctionalInterface
    public interface SavedListener {
        void saved(ServerPlayer player, By by);
    }

    private static final List<SavedListener> LISTENERS = new CopyOnWriteArrayList<>();

    private SavedByTheGlass() {}

    /** Add it once, in HourglassWiring. */
    public static void onSaved(SavedListener listener) { LISTENERS.add(listener); }

    /** Part 6 calls it after each save. */
    static void tell(ServerPlayer player, By by) {
        for (SavedListener listener : LISTENERS) listener.saved(player, by);
    }
}
