package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;

/**
 * What the greatest looks of the Tail Devourer Pathway are made of: things that reach over 48, 64 or 96 blocks, sent to each player for
 * themselves. (Lines, rings and particles that go to everybody at once are only seen up to 32 blocks away; models reach 512.)
 *
 *   for (Sign sign : signs(sl, at, 12, 7)) sign.show(model)     a sign in the sky over a place, turned to whoever looks, never behind their back
 *   far(viewer, particle, at, speed)                            one particle; farArc, farLine, farRing: a line or a ring of any size
 *   front(sl, at, from, to, argb, high, delay, ticks)           a wave over the ground that grows or shrinks, one model however wide; teethFront: of teeth
 *   waves(sl, at, radius, argb, ticks, count, high)             several of them, out to there
 *   shaft(viewer, foot, high, argb, width, delay, ticks)        a pillar of light; bolt: lightning between two places
 *   around(viewer, sl, at, radius)                              a place on the ground near this player and inside the circle; beforeThem: where they look; ground, roof: how the land lies
 *   streakFor(viewer, from, way, rgb, size, ticks, side, bow)   a comet of colour, as TailDevourerFx.streak
 */
final class TailDevourerFxSky {
    private TailDevourerFxSky() {}

    // =========================
    // Numbers
    // =========================
    /** From so far one still sees a sign over a place. */
    static final double SEEN = 176;
    /** Who stands nearer to the middle than this has the sign before them instead, so far off and so high. */
    private static final double UNDER = 20, AHEAD = 22, AHEAD_UP = 6.5;
    /** From farther than this a sign grows, so that it still says what it says. */
    private static final double READABLE = 34;
    /** What happens over a wide field is shown to each player at most this far round them. */
    private static final double ROUND_THEM = 26;

    // =========================
    // Lines of light (additive) and of what is no light
    // =========================
    static final SlashFx BEAM = SlashFx.line("slash/smooth").core(0xFFFFFFFF).width(0.5f).taper(SlashFx.Taper.UNIFORM).lifetime(12).sweep(3);
    static final SlashFx ROUND_LIGHT = SlashFx.arc("slash/smooth").flat().core(0).width(1f).taper(SlashFx.Taper.UNIFORM).lifetime(14).sweep(2);
    static final SlashFx THREAD = SlashFx.line("slash/smooth").core(0).width(0.14f).taper(SlashFx.Taper.UNIFORM).lifetime(20).sweep(6);

    /** A feather and a petal, white: tint them. */
    static final ParticleFx FEATHER = leaf("feather_0"), PETAL = leaf("feather_1");

    private static ParticleFx leaf(String name) {
        return ParticleFx.of("fx/tail_devourer/" + name).fadeOut().size(0.18f).endSize(0.15f).sizeRandom(0.4f).lifetime(34, 14).gravity(0.06f).friction(0.92f).spin(7f).randomRotation();
    }

    /** A wave and a ring of teeth, 1 block all round, so high (feast.py). */
    private static final ModelFx FRONT = lying("highest/front"), FRONT_TEETH = solid("highest/front_teeth");
    private static final double FRONT_HIGH = 0.08, TEETH_HIGH = 0.17;

    // =========================
    // One player, any distance
    // =========================

    static void far(ServerPlayer viewer, ParticleOptions particle, Vec3 at, Vec3 speed) {
        if (viewer.level() instanceof ServerLevel sl) sl.sendParticles(viewer, particle, true, true, at.x, at.y, at.z, 0, speed.x, speed.y, speed.z, 1.0);
    }

    /** An arc whose plane is turned by these angles: pitch 0 lies on the ground, -90 stands. */
    static void farArc(ServerPlayer viewer, SlashFx arc, Vec3 at, float yaw, float pitch) {
        far(viewer, arc.rotated(yaw, pitch, 0), at, Vec3.ZERO);
    }

    static void farLine(ServerPlayer viewer, SlashFx line, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 0.01) return;
        Vec3 dir = way.scale(1 / length), forward = dir.cross(Math.abs(dir.y) < 0.99 ? Spells.UP : new Vec3(1, 0, 0)).normalize();
        float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(forward.y, -1, 1))), yaw = Spells.yawOf(forward);
        Vec3 right = new Vec3(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw))), up = right.cross(Vec3.directionFromRotation(pitch, yaw)).normalize();
        far(viewer, line.rotation(yaw, pitch, (float) Math.toDegrees(Math.atan2(dir.dot(up), dir.dot(right)))).radius((float) (length / 2)), from.add(to).scale(0.5), Vec3.ZERO);
    }

    /** A whole ring that lies on the ground. (To let one grow or shrink: front.) */
    static void farRing(ServerPlayer viewer, SlashFx arc, Vec3 at, double radius) {
        SlashFx half = arc.radius((float) radius).endRadius((float) radius).arc(212f).sweep(1);
        for (int i = 0; i < 2; i++) farArc(viewer, half, at.add(0, 0.14, 0), i * 180f, 0);
    }

    /** One of these particles flies off to every side, as ParticleShapes.burst, but for one player and from any distance. */
    static void farBurst(ServerPlayer viewer, ParticleFx particle, Vec3 at, int count, double wide, double speed) {
        for (int i = 0; i < count; i++) far(viewer, particle, at.add(SpellFx.jitter(wide)), SpellFx.jitter(speed).add(0, speed * 0.35, 0));
    }

    /** TailDevourerFx.streak for one player. */
    static void streakFor(ServerPlayer viewer, Vec3 from, Vec3 way, int rgb, float size, int ticks, int delay, float side, float bow) {
        float far = (float) way.length();
        Vec3 dir = way.normalize();
        ParticleShapes.modelFor(viewer, STREAK.color(tint(240, rgb)).scale(size, size * 1.6f, size).delay(delay).lifetime(ticks + 1).fade(1, 1)
                .key(0, ModelFx.pose().up(0).right(0).forward(0).scale(0.5f)).key(Math.max(1, ticks / 2), ModelFx.pose().up(far * 0.42f).right(side * 0.5f).forward(bow * 0.5f).scale(1f), ModelFx.Ease.IN_OUT)
                .key(ticks, ModelFx.pose().up(far).right(0).forward(0).scale(0.22f), ModelFx.Ease.IN), from, (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), 90f - (float) Math.toDegrees(Math.asin(Mth.clamp(dir.y, -1, 1))), 0);
    }

    // =========================
    // A wide field
    // =========================

    static List<ServerPlayer> watching(ServerLevel sl, Vec3 at, double within) {
        List<ServerPlayer> all = new ArrayList<>();
        for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(at) < within * within) all.add(viewer);
        return all;
    }

    /** A wave of light, 'high' blocks high at its widest, goes over the ground from one radius to another: one model, however wide. */
    static void front(ServerLevel sl, Vec3 at, double from, double to, int argb, double high, int delay, int ticks) {
        ParticleShapes.model(sl, rolls(FRONT.color(argb), high / FRONT_HIGH, from, to, ticks).delay(delay), at.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360, 0, 0);
    }

    /** The same, only one player sees it. */
    static void frontFor(ServerPlayer viewer, Vec3 at, double from, double to, int argb, double high, int delay, int ticks) {
        ParticleShapes.modelFor(viewer, rolls(FRONT.color(argb), high / FRONT_HIGH, from, to, ticks).delay(delay), at.add(0, 0.05, 0), 0, 0, 0);
    }

    /** Teeth, 'high' blocks high at their widest, run over the ground: they close on a place from all sides, or open away from it. */
    static void teethFront(ServerLevel sl, Vec3 at, double from, double to, double high, int delay, int ticks) {
        ParticleShapes.model(sl, rolls(FRONT_TEETH, high / TEETH_HIGH, from, to, ticks).delay(delay), at.add(0, -0.1, 0), sl.getRandom().nextFloat() * 360, 0, 0);
    }

    private static ModelFx rolls(ModelFx front, double high, double from, double to, int ticks) {
        float most = (float) Math.max(from, to);
        return front.scale(most, (float) high, most).lifetime(ticks).fade(1, to > from ? ticks * 2 / 3 : 3).key(0, ModelFx.pose().scale((float) from / most)).key(ticks, ModelFx.pose().scale((float) to / most), to > from ? ModelFx.Ease.OUT : ModelFx.Ease.IN);
    }

    /** Fronts run out over the ground to 'radius' one after another, each one a little fainter and lower. */
    static void waves(ServerLevel sl, Vec3 at, double radius, int argb, int ticks, int count, double high) {
        for (int i = 0; i < count; i++) front(sl, at, radius * 0.03, radius * (1 - 0.1 * i), tint((int) ((argb >>> 24) * (1 - 0.5 * i / count)), argb), high * (1 - 0.3 * i / count), i * 4, ticks);
    }

    static void shaft(ServerPlayer viewer, Vec3 foot, double high, int argb, float width, int delay, int ticks) {
        farLine(viewer, BEAM.color(argb).core(tint(200, 0xFFFFFF)).width(width).delay(delay).lifetime(ticks).sweep(Math.min(4, ticks / 3)), foot.add(0, high, 0), foot);
    }

    /** Lightning: a line that cannot decide. */
    static void bolt(ServerPlayer viewer, RandomSource random, Vec3 from, Vec3 to, int argb, float width, int delay, int ticks) {
        int parts = 6;
        double wide = from.distanceTo(to) * 0.09;
        Vec3 last = from;
        for (int i = 1; i <= parts; i++) {
            Vec3 next = from.lerp(to, (double) i / parts);
            if (i < parts) next = next.add((random.nextDouble() * 2 - 1) * wide, 0, (random.nextDouble() * 2 - 1) * wide);
            farLine(viewer, BEAM.color(argb).core(0xFFFFFFFF).width(width).delay(delay + i / 3).lifetime(ticks).sweep(1), last, next);
            last = next;
        }
    }

    /** A place on the ground that this player has before their eyes or close by, and that lies inside the circle. */
    static Vec3 around(ServerPlayer viewer, ServerLevel sl, Vec3 at, double radius) {
        RandomSource random = sl.getRandom();
        double a = random.nextDouble() * Math.TAU, far = Math.min(ROUND_THEM, radius) * Math.sqrt(0.04 + 0.96 * random.nextDouble());
        Vec3 middle = viewer.position().distanceTo(at) < radius ? viewer.position() : at.add(viewer.position().subtract(at).normalize().scale(radius * 0.7)), spot = middle.add(Math.cos(a) * far, 1, Math.sin(a) * far);
        Vec3 out = spot.subtract(at).multiply(1, 0, 1);
        if (out.length() > radius) spot = at.add(out.scale(radius * 0.96 / out.length())).add(0, middle.y - at.y + 1, 0);
        return Spells.groundAt(viewer, sl, spot);
    }

    /** The same where they look (mostly), no nearer and no farther than this: small things that are meant to be seen. */
    static Vec3 beforeThem(ServerPlayer viewer, ServerLevel sl, Vec3 at, double radius, double near, double far) {
        RandomSource random = sl.getRandom();
        float yaw = viewer.getYRot() + (random.nextInt(4) == 0 ? random.nextInt(360) : (random.nextFloat() * 2 - 1) * 48);
        Vec3 spot = viewer.position().add(Vec3.directionFromRotation(0, yaw).scale(near + (far - near) * random.nextDouble())).add(0, 1, 0), out = spot.subtract(at).multiply(1, 0, 1);
        return out.length() > radius ? around(viewer, sl, at, radius) : Spells.groundAt(viewer, sl, spot);
    }

    /** The ground no more than 'reach' above or below a place; the place itself where there is none. */
    static Vec3 ground(ServerLevel sl, Vec3 at, int reach) {
        for (int y = Mth.floor(at.y) + reach; y >= at.y - reach - 1; y--) {
            Vec3 in = new Vec3(at.x, y + 0.5, at.z);
            if (isWall(sl, in) && !isWall(sl, in.add(0, 1, 0))) {
                BlockPos pos = BlockPos.containing(in);
                return new Vec3(at.x, y + sl.getBlockState(pos).getCollisionShape(sl, pos).max(Direction.Axis.Y), at.z);
            }
        }
        return at;
    }

    // =========================
    // Signs in the sky
    // =========================

    /** A sign as one player sees it: where it stands, how large it is (blocks), which way it looks: at them. */
    record Sign(ServerPlayer viewer, Vec3 at, float size, float yaw, float pitch) {
        Vec3 front() { return Vec3.directionFromRotation(pitch, yaw); }
        Vec3 right() { return front().scale(-1).cross(Spells.UP).normalize(); }
        Vec3 up() { return right().cross(front().scale(-1)); }

        /** A place on it, in parts of its size: to the right, up, and toward the player. */
        Vec3 spot(double right, double up, double near) {
            return at.add(right().scale(right * size)).add(up().scale(up * size)).add(front().scale(near * size));
        }

        /** Scale the model yourself: size is only told. */
        void show(ModelFx model) { show(model, at); }
        void show(ModelFx model, Vec3 spot) { ParticleShapes.modelFor(viewer, model, spot, yaw, pitch, 0); }
        /** A model whose front looks along 'way': jaws that come from the side. */
        void along(ModelFx model, Vec3 spot, Vec3 way) { ParticleShapes.modelFor(viewer, model, spot, Spells.yawOf(way), Spells.pitchOf(way), 0); }
        void clear(String tag) { far(viewer, ModelFx.clearingTag(tag), viewer.position(), Vec3.ZERO); }
    }

    /**
     * A sign over a place for everyone who can see it: 'high' over it (lower under a roof), larger for whoever is far away. Who stands under it has it before them
     * instead, where they look, in front of a wall if there is one.
     */
    static List<Sign> signs(ServerLevel sl, Vec3 over, double high, float size) {
        List<Sign> all = new ArrayList<>();
        double roof = roof(sl, over, high + size * 0.5) - size * 0.5;
        float under = roof >= high ? 1 : (float) Mth.clamp((roof + size * 0.5) / (high + size * 0.5), 0.35, 1);
        for (ServerPlayer viewer : watching(sl, over, SEEN)) {
            double away = over.subtract(viewer.position()).horizontalDistance();
            if (away < UNDER) all.add(ahead(viewer, sl, Spells.flatLook(viewer), size));
            else all.add(sign(viewer, over.add(0, Math.max(roof, size * 0.45), 0), size * under * (float) Math.max(1, away / READABLE)));
        }
        return all;
    }

    /** The same, but before each of them, on their way to the middle: for what is meant for them and not for the place. */
    static List<Sign> before(ServerLevel sl, Vec3 middle, double within, float size) {
        List<Sign> all = new ArrayList<>();
        for (ServerPlayer viewer : watching(sl, middle, within)) {
            Vec3 way = middle.subtract(viewer.position()).multiply(1, 0, 1);
            all.add(ahead(viewer, sl, way.length() < UNDER ? Spells.flatLook(viewer) : way.normalize(), size));
        }
        return all;
    }

    private static Sign ahead(ServerPlayer viewer, ServerLevel sl, Vec3 way, float size) {
        Vec3 eye = viewer.getEyePosition(), spot = eye.add(way.scale(AHEAD)).add(0, AHEAD_UP, 0);
        float free = (float) Math.max(0.18, free(sl, eye, spot));                                   // nearer and smaller looks the same
        return sign(viewer, eye.lerp(spot, free), size * free);
    }

    static Sign sign(ServerPlayer viewer, Vec3 at, float size) {
        Vec3 way = viewer.getEyePosition().subtract(at);
        return new Sign(viewer, at, size, yawToward(viewer, at), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }

    /** How much of the way from here to there is free, 0 to 1. */
    private static double free(ServerLevel sl, Vec3 from, Vec3 to) {
        int steps = (int) from.distanceTo(to);
        for (int i = 2; i <= steps; i++) if (isWall(sl, from.lerp(to, (double) i / steps))) return Math.max(0, i - 1.5) / steps;
        return 1;
    }

    /** How high it is up to the roof, at most 'most'. */
    static double roof(ServerLevel sl, Vec3 at, double most) {
        for (int i = 2; i <= most; i++) if (isWall(sl, at.add(0, i, 0))) return i - 1;
        return most;
    }

    private static boolean isWall(ServerLevel sl, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        if (!sl.isLoaded(pos)) return false;
        BlockState state = sl.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(sl, pos).isEmpty();
    }
}
