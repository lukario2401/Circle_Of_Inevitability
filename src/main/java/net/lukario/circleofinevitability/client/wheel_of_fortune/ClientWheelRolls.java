package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Client side of WheelRollPacket: remembers the local player's last roll for the HUD popup and tells listeners about
 * every roll it hears of (any player's die), so the die's renderer (part 7) can play its roll animation.
 *
 * Shared helper:
 *   ClientWheelRolls.addListener((entityId, face, forced) -> startTumble(entityId, face));
 */
public final class ClientWheelRolls {

    /** Told of every roll this client hears of. Runs on the client main thread. */
    @FunctionalInterface
    public interface RollListener {
        void rolled(int entityId, int face, boolean forced);
    }

    private static final List<RollListener> LISTENERS = new CopyOnWriteArrayList<>();

    /** The local player's last roll: its face (0 none yet), whether it was forced, and its tick on WheelOfFortuneHud's clock. */
    private static int lastFace;
    private static boolean lastForced;
    private static long lastTick = Long.MIN_VALUE / 2;
    private static long seed;

    private ClientWheelRolls() {}

    public static void addListener(RollListener listener) {
        LISTENERS.add(listener);
    }

    /** From WheelRollPacket. */
    public static void rolled(int entityId, int face, boolean forced) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getId() == entityId) {
            lastFace = face;
            lastForced = forced;
            lastTick = WheelOfFortuneHud.ticks();
            seed = minecraft.player.getRandom().nextLong();
        }
        for (RollListener listener : LISTENERS) listener.rolled(entityId, face, forced);
    }

    /** The local player's last face, 0 if none since joining. */
    public static int lastFace() {
        return lastFace;
    }

    public static boolean lastForced() {
        return lastForced;
    }

    /** Ticks since the local player's last roll (huge if none). */
    public static int age() {
        long age = WheelOfFortuneHud.ticks() - lastTick;
        return age > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) age;
    }

    /** Fixed per roll, so the tumbling faces before the result don't jitter between frames. */
    static long seed() {
        return seed;
    }

    /** Left the world. */
    static void clear() {
        lastFace = 0;
        lastTick = Long.MIN_VALUE / 2;
    }
}
