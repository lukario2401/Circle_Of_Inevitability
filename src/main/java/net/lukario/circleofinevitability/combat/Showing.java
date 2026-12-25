package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * What a class of looks shows for as long as something lasts, and how often it may show the small things. One for each such class
 * (server thread only):
 *
 *   private static final Showing SHOWN = new Showing();
 *
 *   SHOWN.going(sl, "web" + one.getUUID(), one, 10, ticks, t -> strands(sl, one), () -> webGone(one));   // every 10 ticks for 'ticks'
 *   SHOWN.stop("web" + one.getUUID());                             // over early: false if it was not going
 *   if (!SHOWN.rarely(sl, "hit" + foe.getUUID(), 4)) return;       // at most once in 4 ticks for this key
 *   if (!SHOWN.few(sl, "hit", 6)) return;                          // at most 6 of this kind in one tick, whoever they are on
 *   SHOWN.forget(player.getUUID());                                // logout: every key that ends with this id
 *   SHOWN.clear();                                                 // the server stops
 *
 * Give each key the id of whom it is about at its END: that is how forget and isGoingOn find it. A key that is begun again
 * takes the place of the one that is going. What goes on stops by itself when its time is up or 'on' is dead, gone or in
 * another world; only then does 'end' run, not after stop, forget or when it was begun again (whoever does that knows).
 */
public final class Showing {

    private final Map<String, Integer> going = new HashMap<>();
    private final Map<String, Long> lately = new HashMap<>();
    private final Map<String, long[]> inTick = new HashMap<>();
    private int runs;

    /** True at most once in 'ticks' for this key. */
    public boolean rarely(ServerLevel sl, String key, int ticks) {
        long now = sl.getGameTime(), last = lately.getOrDefault(key, Long.MIN_VALUE / 2);
        if (now >= last && now - last < ticks) return false;
        if (lately.size() > 500) lately.clear();                                                   // (keys of creatures long gone)
        lately.put(key, now);
        return true;
    }

    /** True for the first 'most' of this kind in a tick. */
    public boolean few(ServerLevel sl, String kind, int most) {
        long now = sl.getGameTime();
        long[] seen = inTick.computeIfAbsent(kind, k -> new long[]{Long.MIN_VALUE, 0});
        if (seen[0] != now) {
            seen[0] = now;
            seen[1] = 0;
        }
        return seen[1]++ < most;
    }

    /** Runs 'draw' (with the ticks since the first time) now and then every 'every' ticks, until 'ticks' have gone by, stop(key), or 'on' is gone. */
    public void going(ServerLevel sl, String key, Entity on, int every, int ticks, IntConsumer draw, @Nullable Runnable end) {
        int run = ++runs;
        going.put(key, run);
        Later.repeat(sl, every, Math.max(1, ticks), t -> {
            if (going.getOrDefault(key, 0) != run || !here(sl, on)) return false;
            draw.accept(t);
            return true;
        }, () -> {
            if (going.remove(key, run) && end != null) end.run();
        });
    }

    public void going(ServerLevel sl, String key, Entity on, int every, int ticks, IntConsumer draw) {
        going(sl, key, on, every, ticks, draw, null);
    }

    public boolean isGoing(String key) {
        return going.containsKey(key);
    }

    /** Is anything going whose key ends with this one's id? */
    public boolean isGoingOn(Entity one) {
        String id = one.getUUID().toString();
        for (String key : going.keySet()) if (key.endsWith(id)) return true;
        return false;
    }

    /** Ends it at its next turn. True if it was going. */
    public boolean stop(String key) {
        return going.remove(key) != null;
    }

    /** Ends everything whose key ends with this id and forgets how lately it was shown. */
    public void forget(UUID who) {
        String id = who.toString();
        going.keySet().removeIf(key -> key.endsWith(id));
        lately.keySet().removeIf(key -> key.endsWith(id));
    }

    /** Everything ends (ServerStoppingEvent). */
    public void clear() {
        going.clear();
        lately.clear();
        inTick.clear();
    }

    /** Alive and in this world. */
    public static boolean here(ServerLevel sl, @Nullable Entity one) {
        return one != null && one.isAlive() && !one.isRemoved() && one.level() == sl;
    }
}
