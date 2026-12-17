package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.History;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the Fool's Mask keeps per player, shared by its parts: the Uniqueness's own saved state (Fool.UNIQUENESS.state,
 * which survives relogging and death), keys prefixed "fool_". Each counter has one owner part that changes it; any
 * part may read it.
 *
 *  wishes        part 9 (Miracle): hostile kills near villagers add them, a Miracle spends them.
 *  worn streak   part 1 (FoolCore): seconds worn without a long break; part 10 (Losing Yourself) reads it.
 *  health ago    not kept here: combat/History records every player's health for the last 10 s (healthAgo reads it).
 *
 * Kept by their parts, not here (see /mnt/project-files/fool/CONTRACT.md): Paper Figurine charges (part 5,
 * FoolFigurine with the shared Charges), Resurrections (part 9, Charges "fool_resurrection"), marionettes (part 7,
 * FoolMarionettes on the shared MarionetteGroup).
 */
public final class FoolState {
    static final String WISHES = "fool_wishes";
    static final String WORN_SECONDS = "fool_worn_seconds", WORN_LAST = "fool_worn_last";

    /**
     * Whether Paper Daggers and Paper Figurine use paper from the inventory. luka 2026-12-17: they no longer need it
     * (the mask makes its own). Set true to bring the paper back.
     */
    public static final boolean NEEDS_PAPER = false;

    /** The most Wishes one can hold. */
    public static final int MAX_WISHES = 20;
    /** A worn streak survives taking the mask off for this long (ticks); after that it starts again from 0. */
    public static final int WORN_BREAK_TICKS = 20 * 60;

    private FoolState() {}

    /** The mask's saved state for this player (never null). */
    public static CompoundTag of(ServerPlayer player) {
        return Fool.UNIQUENESS.state(player);
    }

    // ---------- Wishes (part 9)

    public static int wishes(ServerPlayer player) {
        return of(player).getIntOr(WISHES, 0);
    }

    /** Adds Wishes (up to MAX_WISHES); returns how many there are now. */
    public static int addWishes(ServerPlayer player, int amount) {
        int now = Math.clamp((long) wishes(player) + amount, 0, MAX_WISHES);
        of(player).putInt(WISHES, now);
        return now;
    }

    /** Spends 'amount' Wishes if there are that many; false (and nothing spent) if not. */
    public static boolean spendWishes(ServerPlayer player, int amount) {
        int have = wishes(player);
        if (have < amount) return false;
        of(player).putInt(WISHES, have - amount);
        return true;
    }

    // ---------- worn streak (part 1 counts, part 10 reads)

    /** Seconds the mask has been worn without a break longer than WORN_BREAK_TICKS. */
    public static int wornSeconds(ServerPlayer player) {
        CompoundTag state = of(player);
        long last = state.getLongOr(WORN_LAST, Long.MIN_VALUE);
        if (last == Long.MIN_VALUE || player.level().getGameTime() - last > WORN_BREAK_TICKS) return 0;
        return state.getIntOr(WORN_SECONDS, 0);
    }

    /** One more second worn (FoolCore calls it once a second while worn). */
    static void countWornSecond(ServerPlayer player) {
        int streak = wornSeconds(player) + 1;
        CompoundTag state = of(player);
        state.putInt(WORN_SECONDS, streak);
        state.putLong(WORN_LAST, player.level().getGameTime());
    }

    /** Starts the worn streak over (death by the countdown, tests). */
    public static void resetWorn(ServerPlayer player) {
        of(player).remove(WORN_SECONDS);
        of(player).remove(WORN_LAST);
    }

    // ---------- health a few seconds ago (part 8, Historical Borrowing)

    /**
     * The player's health 'seconds' ago (at most 10: combat/History keeps 200 ticks), or as far back as History goes;
     * their health now if History has nothing yet.
     */
    public static float healthAgo(ServerPlayer player, int seconds) {
        History.Moment moment = History.asFarAs(player, Math.clamp(seconds, 0, History.KEEP_TICKS / 20) * 20);
        return moment == null ? player.getHealth() : moment.health();
    }
}
