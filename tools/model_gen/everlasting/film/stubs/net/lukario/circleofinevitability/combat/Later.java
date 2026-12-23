package net.lukario.circleofinevitability.combat;
import net.minecraft.server.level.ServerLevel;
import java.util.*;
import java.util.function.*;
/** Pretend: only what the looks ask of it (see ../../scenes.py). */
public final class Later {
    record Task(long due, Runnable action) {}
    static final List<Task> TASKS = new ArrayList<>();
    static long now;
    public interface Beat { boolean beat(int tick); }
    public static void run(ServerLevel l, int ticks, Runnable a) { if (ticks <= 0) a.run(); else TASKS.add(new Task(now + ticks, a)); }
    public static void repeat(ServerLevel l, int every, int ticks, Beat b) { repeat(l, every, ticks, b, null); }
    public static void repeat(ServerLevel l, int every, int ticks, Beat b, Runnable end) { at(l, Math.max(1, every), ticks, b, end, 0); }
    static void at(ServerLevel l, int every, int ticks, Beat b, Runnable end, int t) {
        if (t >= ticks || !b.beat(t)) { if (end != null) end.run(); return; }
        run(l, every, () -> at(l, every, ticks, b, end, t + every));
    }
    public static void times(ServerLevel l, int first, int every, int count, IntConsumer step) { for (int i = 0; i < count; i++) { int n = i; run(l, first + i * every, () -> step.accept(n)); } }
    public static <T> void each(ServerLevel l, Iterable<T> items, int first, int gap, Consumer<? super T> step) { int d = first; for (T i : items) { run(l, d, () -> step.accept(i)); d += gap; } }
    public static void tick(long t) {
        now = t;
        for (Task task : List.copyOf(TASKS)) if (task.due <= now) { TASKS.remove(task); task.action.run(); }
    }
    public static void clear(long t) { TASKS.clear(); now = t; }
}
