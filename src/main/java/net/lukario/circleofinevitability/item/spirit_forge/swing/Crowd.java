package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/** How many forged weapons swing near a place: the more, the fewer particles each of them gets. Server thread only. */
final class Crowd {
    private Crowd() {}

    private static final int TICKS = 20, FULL = 4;
    private static final double NEAR = 24;
    private static final float LEAST = .25f;

    private record Swing(int level, long time, Vec3 at) {}
    private static final ArrayDeque<Swing> SWINGS = new ArrayDeque<>();

    /** A swing begins here. */
    static void add(ServerLevel sl, Vec3 at) {
        int level = System.identityHashCode(sl);
        long now = sl.getGameTime();
        SWINGS.removeIf(s -> s.level == level && (now - s.time > TICKS || now < s.time) || SWINGS.size() > 256 && s.level != level);
        SWINGS.add(new Swing(level, now, at));
    }

    /** 1 up to FULL swings in the last second within NEAR blocks, then less for each more. */
    static float share(ServerLevel sl, Vec3 at) {
        int level = System.identityHashCode(sl), count = 0;
        long now = sl.getGameTime();
        for (Swing s : SWINGS) if (s.level == level && now - s.time <= TICKS && s.at.distanceToSqr(at) < NEAR * NEAR) count++;
        return count <= FULL ? 1f : Math.max(LEAST, (float) FULL / count);
    }
}
