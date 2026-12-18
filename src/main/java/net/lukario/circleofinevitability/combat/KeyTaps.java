package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;

/**
 * One key that does two things: a single tap does one, a quick second tap does the other (the Hanged Man's R: a tap
 * uses the selected slot, a double tap moves to the next slot). Server side, fed by whatever packet the key sends.
 *
 *   KeyTaps.tap(player, "hanged_man_r", KeyTaps.WINDOW, () -> castSelected(player), () -> nextSlot(player));
 *
 *   - the first tap waits 'window' ticks: if no second tap comes, 'single' runs then
 *   - a second tap of the same key within the window runs 'twice' at once, and the waiting single never runs
 *   - a third tap starts over (it is a first tap again)
 *   - KeyTaps.tapNow(...) runs 'single' at once on every tap and 'twice' too on the second one: for keys whose single
 *     action is harmless to repeat (no waiting, but the double tap also did the single)
 *   - KeyTaps.waiting(player, key): a first tap is waiting; KeyTaps.cancel(player): drop it (the single never runs)
 *
 * A waiting tap is forgotten when the player logs out, dies or changes worlds (PlayerMap), so 'single' never runs on a
 * player who left. Different keys never pair: a tap of "a" then "b" is two first taps.
 *
 * Its tests: combat/KeyTapsGameTests. The guide: docs/SPELL_KIT.md ("KeyTaps").
 */
public final class KeyTaps {

    /** The usual double-tap window: 8 ticks (0.4 s), the same as the pathway key combos. */
    public static final int WINDOW = 8;

    private KeyTaps() {}

    /** A first tap waiting for a second one. */
    private static final class Pending {
        final String key;
        final long at;
        final int window;

        Pending(String key, long at, int window) {
            this.key = key;
            this.at = at;
            this.window = window;
        }
    }

    private static final Map<UUID, Pending> PENDING =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    /**
     * A tap of 'key'. A second tap within 'window' ticks runs 'twice'; otherwise 'single' runs once the window has passed.
     * Returns true if this tap was the second one.
     */
    public static boolean tap(ServerPlayer player, String key, int window, Runnable single, Runnable twice) {
        return tap(player, key, window, single, twice, false);
    }

    /** As tap, but 'single' runs at once on every first tap (no waiting); a second tap within the window runs 'twice'. */
    public static boolean tapNow(ServerPlayer player, String key, int window, Runnable single, Runnable twice) {
        return tap(player, key, window, single, twice, true);
    }

    /** A first tap of 'key' is waiting for its second. */
    public static boolean waiting(ServerPlayer player, String key) {
        Pending pending = PENDING.get(player.getUUID());
        return pending != null && pending.key.equals(key) && player.level().getGameTime() - pending.at <= pending.window;
    }

    /** Drops a waiting first tap: its single action never runs. */
    public static void cancel(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    // =========================
    // Internals
    // =========================

    private static boolean tap(ServerPlayer player, String key, int window, Runnable single, Runnable twice, boolean now) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        UUID id = player.getUUID();
        long time = level.getGameTime();
        Pending pending = PENDING.get(id);
        if (pending != null && pending.key.equals(key) && time - pending.at <= window) {
            PENDING.remove(id);                                   // the pair is used up: a third tap starts over
            twice.run();
            return true;
        }
        Pending mine = new Pending(key, time, window);
        PENDING.put(id, mine);
        if (now) {
            single.run();
            Later.run(level, window + 1, () -> PENDING.remove(id, mine));
            return false;
        }
        Later.run(level, window + 1, () -> {
            if (!PENDING.remove(id, mine)) return;                // a second tap came, or they left, or it was cancelled
            if (player.isAlive() && !player.isRemoved()) single.run();
        });
        return false;
    }
}
