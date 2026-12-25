package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The Edicts: laws that hold round the bearer.
 * STUB by part 1, so the other parts can build: part 5 owns this file (addWhen, addThen, the laws, the screen, packets).
 */
public final class Edicts {
    private Edicts() {}

    /** times: how often this breaker has broken this edict now (the third brings SpindleBlade.judge). */
    @FunctionalInterface
    public interface BrokenListener {
        void broken(ServerPlayer writer, Edict edict, LivingEntity breaker, int times);
    }

    static final List<BrokenListener> BROKEN = new CopyOnWriteArrayList<>();

    /** Speaks it: from now on it is law. False when it can't be (a half that is not known, too many standing). */
    public static boolean write(ServerPlayer player, Edict edict) {
        return false;
    }

    /** The edicts of theirs that stand now, oldest first. */
    public static List<Edict> standing(ServerPlayer player) {
        return List.of();
    }

    /** Told each time someone breaks one. Add it once, in SpindleWiring. */
    public static void onBroken(BrokenListener listener) {
        BROKEN.add(listener);
    }
}
