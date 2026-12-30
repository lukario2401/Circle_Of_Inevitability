package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Stroke: a line somebody draws with their eyes. Wherever they look for a moment after the cast, the line goes, and at the end you ask what it has
 * crossed. For a pencil that crosses things out, a cut as long as a glance, a sign written in the air. For players and mobs:
 *
 *   Stroke.draws(player, sl, 20, 24)                            // for one second, 24 blocks far
 *           .each((last, now) -> MyFx.pencil(last, now))        // every tick: from where to where the end of the line has just gone
 *           .done(line -> {                                     // once, unless they have died or left
 *               for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 24)) if (line.crosses(one)) ...;
 *           });
 *
 *   line.crosses(entity)     line.crosses(box)     line.crossesPart(entity, .8, 1)      // only that part of its height
 *   line.blocks()            // the first block behind each point of it
 *   line.rays()              // where it ran: from the eyes to the end, one for every degree or so
 *   Stroke.still(entity, look, range)                           // a short level line across that point, without drawing: for a mob
 *
 * Eyes that do not move draw nothing: a line shorter than SHORT degrees becomes a level one that long.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Stroke {

    public static final double SHORT = 12;
    private static final double STEP = 1.2;

    private final LivingEntity who;
    private final ServerLevel sl;
    private final int ticks;
    private final double range;
    private BiConsumer<Vec3, Vec3> each = (last, now) -> {};

    private Stroke(LivingEntity who, ServerLevel sl, int ticks, double range) {
        this.who = who;
        this.sl = sl;
        this.ticks = Math.max(1, ticks);
        this.range = range;
    }

    public static Stroke draws(LivingEntity who, ServerLevel sl, int ticks, double range) { return new Stroke(who, sl, ticks, range); }

    public Stroke each(BiConsumer<Vec3, Vec3> look) { this.each = look; return this; }

    public void done(Consumer<Line> then) {
        List<Vec3> looks = new ArrayList<>(List.of(who.getLookAngle()));
        Vec3[] last = {end(who.getEyePosition(), who.getLookAngle())};
        Later.repeat(sl, 1, ticks, tick -> {
            if (!who.isAlive() || who.level() != sl) return false;
            Vec3 look = who.getLookAngle(), now = end(who.getEyePosition(), look);
            if (looks.getLast().dot(look) < .99999) looks.add(look);
            each.accept(last[0], now);
            last[0] = now;
            return true;
        }, () -> { if (who.isAlive() && who.level() == sl) then.accept(new Line(who, sl, looks, range)); });
    }

    private Vec3 end(Vec3 eye, Vec3 look) {
        HitResult hit = sl.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, who));
        return hit.getLocation().subtract(look.scale(.1));
    }

    /** A short level line across what they look at. */
    public static Line still(LivingEntity who, ServerLevel sl, Vec3 look, double range) { return new Line(who, sl, List.of(look.normalize()), range); }

    /** A finished line. */
    public static final class Line {
        private final LivingEntity who;
        private final ServerLevel sl;
        private final Vec3 eye;
        private final double range;
        private final List<Vec3> rays = new ArrayList<>();

        private Line(LivingEntity who, ServerLevel sl, List<Vec3> looks, double range) {
            this.who = who;
            this.sl = sl;
            this.eye = who.getEyePosition();
            this.range = range;
            List<Vec3> way = new ArrayList<>(looks);
            if (degrees(way) < SHORT) {
                Vec3 middle = way.get(way.size() / 2);
                way.clear();
                for (int side = -1; side <= 1; side++) way.add(middle.yRot((float) Math.toRadians(side * SHORT / 2)));
            }
            for (int i = 0; i < way.size(); i++) {
                if (i == 0) {
                    rays.add(way.getFirst());
                    continue;
                }
                Vec3 from = way.get(i - 1), to = way.get(i);
                int steps = Math.max(1, (int) Math.ceil(angle(from, to) / STEP));
                for (int s = 1; s <= steps; s++) rays.add(from.lerp(to, s / (double) steps).normalize());
            }
        }

        private static double angle(Vec3 a, Vec3 b) { return Math.toDegrees(Math.acos(Math.clamp(a.dot(b), -1, 1))); }

        private static double degrees(List<Vec3> way) {
            double all = 0;
            for (int i = 1; i < way.size(); i++) all += angle(way.get(i - 1), way.get(i));
            return all;
        }

        public Vec3 eye() { return eye; }
        public double range() { return range; }
        /** Directions from the eyes. */
        public List<Vec3> rays() { return List.copyOf(rays); }

        public boolean crosses(LivingEntity one) { return one.level() == sl && crosses(one.getBoundingBox().inflate(.15)); }

        public boolean crosses(AABB box) { return at(box) != null; }

        /** Between these two shares of its height: 0 at the feet, 1 at the crown. */
        public boolean crossesPart(LivingEntity one, double from, double to) {
            AABB box = one.getBoundingBox().inflate(.15);
            double high = box.getYsize();
            return one.level() == sl && crosses(new AABB(box.minX, box.minY + high * from, box.minZ, box.maxX, box.minY + high * to, box.maxZ));
        }

        /** Where it first touches this box, or null. */
        public @Nullable Vec3 at(AABB box) {
            if (box.contains(eye)) return eye;
            for (Vec3 ray : rays) {
                Vec3 hit = box.clip(eye, eye.add(ray.scale(range))).orElse(null);
                if (hit != null) return hit;
            }
            return null;
        }

        /** The first block that stands in the way of each point of it. */
        public Set<BlockPos> blocks() {
            Set<BlockPos> all = new LinkedHashSet<>();
            for (Vec3 ray : rays) {
                BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(ray.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
                if (hit.getType() == HitResult.Type.BLOCK) all.add(hit.getBlockPos().immutable());
            }
            return all;
        }
    }
}
