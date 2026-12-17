package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * "Until" windows: something lasts until a game time (a grace, a mark on a mob, a key that is turning). Each one is a
 * single long under its own key, exactly as the code wrote it by hand before, so saved worlds and tests that set the
 * key themselves still work.
 *
 *   Timers.start(mob, MARKED_UNTIL, 100);        // on an entity's persistent data, 100 ticks from now
 *   Timers.active(mob, MARKED_UNTIL)             // true while it runs (until > now)
 *   Timers.left(mob, MARKED_UNTIL)               // ticks left (0 when over or never started)
 *   Timers.ranOut(mob, MARKED_UNTIL)             // it was started and is over now (a window that must be ended)
 *   Timers.clear(mob, MARKED_UNTIL)              // forget it
 *   Timers.extend(player, KEY, 60)               // at least 60 more ticks, never shorter than it already was
 *
 * Other places, same calls:
 *
 *   Timers.of(stack, level).start(SWAP_UNTIL, 20)   // an item's custom data (written back to the stack)
 *   Timers.of(wielder).active(UNTIL)                // a Uniqueness's saved per-player state (Wielder.state)
 *   Timers.of(tag, now).left(UNTIL)                 // any CompoundTag, with the game time to read it by
 *   Timers.kept(player).start(RETURNS_AT, 600)      // on the player, kept through death (and a relog, and a restart)
 *
 * A key holds one game time. Entities' persistent data is not copied to the body a player respawns in, so a timer on
 * a player started with Timers.start(...) ends when they die; Timers.kept(...) keeps it. Use the game time of the
 * level the thing is in (these do), so a timer never runs on another world's clock.
 */
public final class Timers {

    private Timers() {}

    // =========================
    // On an entity (its persistent data): the usual place
    // =========================

    /** The timers on this entity's persistent data, read by its level's clock. */
    public static Holder of(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        return new Holder(() -> data, change -> change.accept(data), entity.level().getGameTime());
    }

    /** Starts (or restarts) 'key' on this entity: it runs for 'ticks' from now. */
    public static void start(Entity entity, String key, int ticks) {
        of(entity).start(key, ticks);
    }

    /** Sets 'key' on this entity to end at game time 'until'. */
    public static void startUntil(Entity entity, String key, long until) {
        of(entity).startUntil(key, until);
    }

    /** At least 'ticks' from now: a running timer that ends later is left as it is. */
    public static void extend(Entity entity, String key, int ticks) {
        of(entity).extend(key, ticks);
    }

    /** True while 'key' runs on this entity (it ends after game time now). */
    public static boolean active(Entity entity, String key) {
        return of(entity).active(key);
    }

    /** Ticks left on 'key' on this entity (0 when it is over or was never started). */
    public static int left(Entity entity, String key) {
        return of(entity).left(key);
    }

    /** True when 'key' was started on this entity and is over now (and has not been cleared). */
    public static boolean ranOut(Entity entity, String key) {
        return of(entity).ranOut(key);
    }

    /** The game time 'key' ends at on this entity (0 when there is none). */
    public static long until(Entity entity, String key) {
        return of(entity).until(key);
    }

    /** Forgets 'key' on this entity. */
    public static void clear(Entity entity, String key) {
        of(entity).clear(key);
    }

    // =========================
    // Other places
    // =========================

    /**
     * The timers on an item's custom data, read by 'level''s clock. Reads see the stack as it is now; every change is
     * written back to the stack (CustomData.update).
     */
    public static Holder of(ItemStack stack, Level level) {
        return new Holder(() -> stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(),
                change -> CustomData.update(DataComponents.CUSTOM_DATA, stack, change::accept), level.getGameTime());
    }

    /** The timers in a Uniqueness's saved per-player state (Wielder.state), read by the wielder's level clock. */
    public static Holder of(Wielder wielder) {
        return of(wielder.state(), wielder.level().getGameTime());
    }

    /** The timers in any tag (changes go straight into it), read at game time 'now'. */
    public static Holder of(CompoundTag tag, long now) {
        return new Holder(() -> tag, change -> change.accept(tag), now);
    }

    /**
     * The timers on a player that are kept through death (in the part of their persistent data Forge copies to the
     * body they respawn in), as well as through a relog and a restart.
     */
    public static Holder kept(Player player) {
        CompoundTag data = player.getPersistentData();
        return new Holder(() -> data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG), change -> {
            CompoundTag kept = data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
            change.accept(kept);
            data.put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        }, player.level().getGameTime());
    }

    // =========================
    // One place's timers
    // =========================

    /** Timers in one place, read at one game time (make a fresh one each tick: Timers.of(...) is cheap). */
    public static final class Holder {
        private final Supplier<CompoundTag> read;
        private final Consumer<Consumer<CompoundTag>> write;
        private final long now;

        private Holder(Supplier<CompoundTag> read, Consumer<Consumer<CompoundTag>> write, long now) {
            this.read = read;
            this.write = write;
            this.now = now;
        }

        /** The game time this holder reads by. */
        public long now() {
            return now;
        }

        /** Starts (or restarts) 'key': it runs for 'ticks' from now (0 or less: it is over at once). */
        public Holder start(String key, int ticks) {
            return startUntil(key, now + ticks);
        }

        /** Sets 'key' to end at game time 'until'. */
        public Holder startUntil(String key, long until) {
            write.accept(tag -> tag.putLong(key, until));
            return this;
        }

        /** At least 'ticks' from now: a running timer that ends later is left as it is. */
        public Holder extend(String key, int ticks) {
            long until = now + ticks;
            write.accept(tag -> tag.putLong(key, Math.max(until, tag.getLongOr(key, 0L))));
            return this;
        }

        /** True while 'key' runs (it ends after now). */
        public boolean active(String key) {
            return until(key) > now;
        }

        /** Ticks left on 'key' (0 when it is over or was never started). */
        public int left(String key) {
            return (int) Math.clamp(until(key) - now, 0L, Integer.MAX_VALUE);
        }

        /** Whole seconds left on 'key', rounded up (for messages: "ready in 3 s"). */
        public int secondsLeft(String key) {
            return (left(key) + 19) / 20;
        }

        /** True when 'key' was started and is over now (and has not been cleared). */
        public boolean ranOut(String key) {
            long until = until(key);
            return until != 0L && until <= now;
        }

        /** True when 'key' is set at all, running or over. */
        public boolean has(String key) {
            return read.get().contains(key);
        }

        /** The game time 'key' ends at (0 when there is none). */
        public long until(String key) {
            return read.get().getLongOr(key, 0L);
        }

        /** Forgets 'key'. */
        public Holder clear(String key) {
            if (has(key)) write.accept(tag -> tag.remove(key));
            return this;
        }
    }
}
