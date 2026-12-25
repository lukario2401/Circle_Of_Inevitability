package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Run something a few ticks from now, on the server. Handy for attacks with steps:
 *
 *   Later.run(serverLevel, 5, () -> ParticleShapes.burst(serverLevel, SPLINTER, where, 20, 0.1, 0.3));
 *
 * Capture positions (Vec3) rather than entities when you can — the entity may be dead by then.
 * Tasks for a level are dropped when it unloads.
 *
 * Things that happen again and again:
 *
 *   Later.repeat(sl, 20, ticks, tick -> {                  // once a second for 'ticks', starting now
 *       if (!servant.isAlive()) return false;              // false stops it
 *       ...
 *       return true;
 *   }, () -> DeathPathwayFx.gazeEnd(sl, servant, tag));    // runs once when it stops, either way
 *
 *   Later.times(sl, 0, 6, 3, i -> lash(sl, who));         // three lashes, 6 ticks apart, the first now
 *   Later.each(sl, guilty, 10, 3, one -> strike(one));     // one after another, 3 ticks apart, from tick 10
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Later {

    private record Task(ServerLevel level, long due, Runnable action) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> ADDED_WHILE_RUNNING = new ArrayList<>();
    private static boolean running;

    private Later() {}

    /** Runs action after 'ticks' ticks (0 or less = right now). */
    public static void run(ServerLevel level, int ticks, Runnable action) {
        if (ticks <= 0) {
            action.run();
            return;
        }
        Task task = new Task(level, level.getGameTime() + ticks, Deeds.carry(WhatHit.carry(Echo.carry(action))));   // an echo's hits stay weaker, a cast's its own, what is nobody's deed stays nobody's
        if (running) ADDED_WHILE_RUNNING.add(task);
        else TASKS.add(task);
    }

    /** One beat of repeat(...): 'tick' is how long since the first beat (0, every, 2 * every, ...). False stops it. */
    @FunctionalInterface
    public interface Beat {
        boolean beat(int tick);
    }

    /** Like the one below, with nothing to run at the end. */
    public static void repeat(ServerLevel level, int every, int ticks, Beat beat) {
        repeat(level, every, ticks, beat, null);
    }

    /**
     * A repeating beat: beat(0) right now, then beat(every), beat(2 * every) and so on, each scheduled once the one
     * before it has run, until 'ticks' have gone by (a beat at 'ticks' or later never runs) or a beat returns false.
     * Then 'end' (if any) runs once, whichever way it stopped. Use this in place of a method that calls itself again
     * through Later.run.
     */
    public static void repeat(ServerLevel level, int every, int ticks, Beat beat, @Nullable Runnable end) {
        beatAt(level, Math.max(1, every), ticks, beat, end, 0);
    }

    private static void beatAt(ServerLevel level, int every, int ticks, Beat beat, @Nullable Runnable end, int tick) {
        if (tick >= ticks || !beat.beat(tick)) {
            if (end != null) end.run();
            return;
        }
        run(level, every, () -> beatAt(level, every, ticks, beat, end, tick + every));
    }

    /**
     * 'count' steps: step(0) after 'first' ticks (0 = right now), step(1) 'every' ticks after that, and so on. All are
     * scheduled at once, as a loop of Later.run calls would be, so they keep their place among other tasks for the
     * same tick. Check in the step that what it acts on is still there.
     */
    public static void times(ServerLevel level, int first, int every, int count, IntConsumer step) {
        for (int i = 0; i < count; i++) {
            int n = i;
            run(level, first + i * every, () -> step.accept(n));
        }
    }

    /** One step for each of 'items', in order: the first after 'first' ticks, each next one 'gap' ticks later. */
    public static <T> void each(ServerLevel level, Iterable<T> items, int first, int gap, Consumer<? super T> step) {
        int delay = first;
        for (T item : items) {
            run(level, delay, () -> step.accept(item));
            delay += gap;
        }
    }

    @SubscribeEvent
    public static void onLaterLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel level)) return;
        if (TASKS.isEmpty()) return;

        long now = level.getGameTime();
        running = true;
        try {
            Iterator<Task> iterator = TASKS.iterator();
            while (iterator.hasNext()) {
                Task task = iterator.next();
                if (task.level() != level || task.due() > now) continue;
                iterator.remove();
                try {
                    task.action().run();
                } catch (Exception e) {
                    CircleOfInevitability.LOGGER.error("A delayed task failed", e);
                }
            }
        } finally {
            running = false;
            TASKS.addAll(ADDED_WHILE_RUNNING);
            ADDED_WHILE_RUNNING.clear();
        }
    }

    @SubscribeEvent
    public static void onLaterLevelUnload(LevelEvent.Unload event) {
        TASKS.removeIf(task -> task.level() == event.getLevel());
    }
}
