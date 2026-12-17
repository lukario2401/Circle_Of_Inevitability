package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.minecraft.nbt.CompoundTag;

/**
 * A pool of uses that comes back by itself: three paper figurines, four resurrections a day, two dodges a minute.
 * Kept in a tag (a uniqueness's saved per-player state, usually), so it survives a relog and a restart.
 *
 *   Charges figurines = Charges.of(w, "fool_figurine", 3, 20 * 45);    // 3 at most, one back 45 s after the last use
 *   if (figurines.left() > 0 && figurines.take()) ...                  // spend one (false when none is left)
 *   figurines.ticksToNext()                                           // until the next one is back (0 when full)
 *   if (figurines.catchUp() > 0) tell(...)                            // in second(): how many just came back
 *
 *   Charges lives = Charges.of(w, "fool_resurrection", 4, 24000).allAtOnce();   // all four back a day after the last
 *
 * A new player (nothing saved) starts full. One back: each take() starts the wait over, and after it the uses come
 * back one at a time, one every 'rechargeTicks' (allAtOnce: every use at once). The keys are 'key' + "_used" (how many
 * are spent) and 'key' + "_next" (the game time the next comes back); prefix 'key' with your uniqueness.
 *
 * Read and changed at one game time: make a fresh one each time (Charges.of is cheap). Every read catches up first,
 * so left() is right whenever it is asked, with or without a second() hook.
 */
public final class Charges {
    private final CompoundTag tag;
    private final long now;
    private final String used, next;
    private final int max, rechargeTicks;
    private boolean allAtOnce;

    private Charges(CompoundTag tag, long now, String key, int max, int rechargeTicks) {
        this.tag = tag;
        this.now = now;
        this.used = key + "_used";
        this.next = key + "_next";
        this.max = Math.max(0, max);
        this.rechargeTicks = Math.max(1, rechargeTicks);
    }

    /** The pool under 'key' in a wielder's saved state, read by its level's clock. */
    public static Charges of(Wielder w, String key, int max, int rechargeTicks) {
        return of(w.state(), w.level().getGameTime(), key, max, rechargeTicks);
    }

    /** The pool under 'key' in any tag, read at game time 'now'. */
    public static Charges of(CompoundTag tag, long now, String key, int max, int rechargeTicks) {
        return new Charges(tag, now, key, max, rechargeTicks);
    }

    /** Every use comes back at once when the wait runs out (a daily reset), not one at a time. */
    public Charges allAtOnce() {
        this.allAtOnce = true;
        return this;
    }

    /** The most it holds. */
    public int max() {
        return max;
    }

    /** Uses left now. */
    public int left() {
        catchUp();
        return max - spent();
    }

    /** True when every use is there. */
    public boolean full() {
        return left() >= max;
    }

    /** Spends one: true if one was left (the wait for the next starts over), false if none was. */
    public boolean take() {
        catchUp();
        int spent = spent();
        if (spent >= max) return false;
        tag.putInt(used, spent + 1);
        tag.putLong(next, now + rechargeTicks);
        return true;
    }

    /** Gives back 'n' uses at once (never more than max). */
    public void give(int n) {
        catchUp();
        int spent = Math.max(0, spent() - Math.max(0, n));
        tag.putInt(used, spent);
        if (spent == 0) tag.remove(next);
    }

    /** Every use back. */
    public void refill() {
        tag.remove(used);
        tag.remove(next);
    }

    /** None left: all spent, and the wait for the next starts now. */
    public void empty() {
        tag.putInt(used, max);
        tag.putLong(next, now + rechargeTicks);
    }

    /** Ticks until the next use comes back (0 when full). */
    public int ticksToNext() {
        catchUp();
        if (spent() == 0) return 0;
        return (int) Math.clamp(tag.getLongOr(next, now) - now, 0L, Integer.MAX_VALUE);
    }

    /** Brings back what the time passed has earned. Returns how many came back now (for a "ready again" note). */
    public int catchUp() {
        int spent = spent();
        if (spent == 0) return 0;
        long at = tag.getLongOr(next, 0L);
        if (now < at) return 0;
        int back;
        if (allAtOnce) {
            back = spent;
        } else {
            back = (int) Math.min(spent, 1 + (now - at) / rechargeTicks);
            at += (long) back * rechargeTicks;
        }
        spent -= back;
        if (spent == 0) {
            tag.remove(used);
            tag.remove(next);
        } else {
            tag.putInt(used, spent);
            tag.putLong(next, at);
        }
        return back;
    }

    private int spent() {
        return Math.clamp(tag.getIntOr(used, 0), 0, max);
    }
}
