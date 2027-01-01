package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

/**
 * Draws one step of a chain for everybody near (SwingLook). Places are where the player is when it is made; 'right' in any method or field is the side
 * of the hand that holds the weapon, so a left-handed swing comes out mirrored by itself.
 *
 *   strokes    cut (round the player), thrust (from the hand ahead), at (a mark at a point), hoop (a ring across a direction). Always seen, asleep too.
 *   extras     ground, body, hoopExtra, atExtra, lineExtra: what is only for show. Not drawn while the weapon sleeps, in a crowd, or for viewers with particles on "Minimal".
 *   particles  shed (off the stroke as the blade passes), mote, puff, burst. Counts are for an awake weapon alone in the field: asleep and in a crowd there are
 *              fewer, never more than MOST a step, and none that would fly through the middle of the player's own view.
 *
 * The game's particle setting holds for the particles by itself.
 */
public final class Pen {

    /** Particles one step may send while it is awake, and while it sleeps. */
    public static final int MOST = 44, MOST_ASLEEP = 7;
    private static final float ASLEEP = .3f;
    /** In a fuller crowd than this there are no extras. */
    private static final float EXTRAS_FROM = .45f;
    /** No particle within this angle of the line of sight (its tangent) and nearer than CLEAR_TO blocks. */
    private static final double CLEAR = .24, CLEAR_TO = 2.6;
    private static final double GROUND_WITHIN = 1.5, SEEN = 32;

    public final ServerLevel sl;
    public final ServerPlayer player;
    public final Ink ink;
    /** How many steps the chain has, and which this is. */
    public final int steps, step;
    /** Ticks from now until the blow lands. */
    public final int in;
    public final Vec3 feet, ahead, right, eye, look;
    public final float yaw;
    public final RandomSource random;
    private final boolean left;
    private final float share;
    private int room;
    private boolean shedding, onTarget;

    public Pen(ServerLevel sl, ServerPlayer player, Ink ink, int step, int steps, int in) {
        this.sl = sl; this.player = player; this.ink = ink; this.step = Math.floorMod(step, steps); this.steps = steps; this.in = in;
        left = player.getMainArm() == HumanoidArm.LEFT;
        yaw = player.getYRot();
        feet = player.position();
        ahead = Vec3.directionFromRotation(0, yaw);
        right = new Vec3(-ahead.z, 0, ahead.x).scale(left ? -1 : 1);
        eye = player.getEyePosition();
        look = Vec3.directionFromRotation(Mth.clamp(player.getXRot(), -60, 60), yaw);
        random = sl.getRandom();
        share = Crowd.share(sl, feet) * (ink.awake() ? 1 : ASLEEP);
        room = ink.awake() ? MOST : MOST_ASLEEP;
    }

    /** For where a blow lands: its particles are on the target, so they may be before the player's eyes (keep them few and small). */
    public static Pen forHit(ServerLevel sl, ServerPlayer player, Ink ink, int step, int steps) {
        Pen pen = new Pen(sl, player, ink, step, steps, 0);
        pen.onTarget = true;
        return pen;
    }

    /** A swing begins (for the crowd). */
    public static void begins(ServerLevel sl, ServerPlayer player) { Crowd.add(sl, player.position()); }

    /** How far the chain has come: 0 at its first step, 1 at its last. */
    public float build() { return steps < 2 ? 1 : (float) step / (steps - 1); }
    public boolean last() { return step == steps - 1; }

    /** A point in the player's own directions, from their feet. */
    public Vec3 place(double right, double up, double ahead) { return feet.add(this.right.scale(right)).add(0, up, 0).add(this.ahead.scale(ahead)); }
    /** A way in the player's own directions. */
    public Vec3 way(double right, double up, double ahead) { return this.right.scale(right).add(0, up, 0).add(this.ahead.scale(ahead)); }

    // =========================
    // Strokes
    // =========================

    /**
     * A cut round the player, its middle 'up' blocks above the feet; 'share' of its way is done when the blow lands. + arc goes from left to right, - back; + roll: the
     * right end higher. Looking up or down tilts it, but less than the view. The first cut or thrust of a step is what a tempered blade sheds its particles from.
     */
    public void cut(SlashFx fx, double up, float share) {
        SlashFx drawn = (left ? fx.mirrored() : fx).rotated(yaw, pitch(), 0).delay(fx.delayTicks() + Math.max(0, Math.round(in - share * fx.sweepTicks())));
        ParticleShapes.spawn(sl, drawn, feet.add(0, up, 0));
        if (!shedding && ink.shed() != null) {
            shedding = true;
            shed(ink.shed().fx(), ink.shed().count(), fx, up, share, .03, .03, ink.shed().up());
        }
    }

    private float pitch() { return Mth.clamp(player.getXRot() * .5f, -25, 25); }

    /**
     * A thrust from the hand (so far to the side, up from the feet, ahead) to the point 'to' blocks along the view, 'end' above it. It is there when
     * the blow lands. Returns that point.
     */
    public Vec3 thrust(SlashFx fx, double side, double up, double from, double to, double end) {
        Vec3 hand = place(side, up, from), tip = tip(to, end);
        ParticleShapes.slashBetween(sl, fx.delay(fx.delayTicks() + Math.max(0, in - fx.sweepTicks())), hand, tip);
        if (!shedding && ink.shed() != null) {
            shedding = true;
            shedLine(ink.shed().fx(), ink.shed().count(), hand, tip, .04, .03, ink.shed().up());
        }
        return tip;
    }

    /** The point a thrust goes to. */
    public Vec3 tip(double to, double end) { return eye.add(look.scale(to)).add(0, end - .12, 0); }

    /** A mark at a point, facing the player, from when the blow lands. */
    public void at(SlashFx fx, Vec3 point) { ParticleShapes.spawn(sl, facing(fx), point); }
    private SlashFx facing(SlashFx fx) { return (left ? fx.mirrored() : fx).rotated(yaw, player.getXRot(), 0).delay(fx.delayTicks() + in); }

    /** An arc that lies across 'way', like a ring a lance goes through, from when the blow lands (and its own delay). */
    public void hoop(SlashFx fx, Vec3 point, Vec3 way) { ParticleShapes.spawn(sl, across(fx, way), point); }
    private SlashFx across(SlashFx fx, Vec3 way) {
        Vec3 w = way.normalize();
        return (left ? fx.mirrored() : fx).rotated(Spells.yawOf(w), 90 - (float) Math.toDegrees(Math.asin(Mth.clamp(w.y, -1, 1))), 0).delay(fx.delayTicks() + in);
    }

    // =========================
    // Extras
    // =========================

    /** Lying on the ground round the feet (use .flat()); nothing when the ground is further down than a jump. Its middle faces ahead. Its delay counts from now. */
    public void ground(SlashFx fx) { ground(fx, 0, 0); }

    /** The same with its middle so far to the right and ahead of the feet. */
    public void ground(SlashFx fx, double right, double ahead) {
        Vec3 on = floor();
        if (on != null) extra((left ? fx.mirrored() : fx).rotated(yaw, 0, 0), on.add(way(right, .04, ahead)));
    }

    /** A flat line along the ground between two places given from the feet: right, ahead. */
    public void groundLine(SlashFx fx, double right1, double ahead1, double right2, double ahead2) {
        Vec3 on = floor();
        if (on == null || !extras()) return;
        Vec3 from = on.add(way(right1, .04, ahead1)), to = on.add(way(right2, .04, ahead2)), d = to.subtract(from);
        line(fx.flat(), from, to, new Vec3(-d.z, 0, d.x));
    }

    /** Round the body, its middle 'up' above the feet and facing ahead. Its delay counts from now. */
    public void body(SlashFx fx, double up) { extra((left ? fx.mirrored() : fx).rotated(yaw, 0, 0), feet.add(0, up, 0)); }

    public void hoopExtra(SlashFx fx, Vec3 point, Vec3 way) { extra(across(fx, way), point); }
    public void atExtra(SlashFx fx, Vec3 point) { extra(facing(fx), point); }
    /** A straight line from one point to another. Its delay counts from now. */
    public void lineExtra(SlashFx fx, Vec3 from, Vec3 to) { if (extras()) line(fx, from, to, Vec3.ZERO); }

    private boolean extras() { return ink.awake() && share >= EXTRAS_FROM; }

    private void line(SlashFx fx, Vec3 from, Vec3 to, Vec3 across) {
        for (ServerPlayer viewer : sl.players()) if (sees(viewer, from)) ParticleShapes.spawnFor(viewer, ParticleShapes.between(fx, from, to, across), from.add(to).scale(.5), Vec3.ZERO);
    }

    private void extra(SlashFx fx, Vec3 at) {
        if (!extras()) return;
        for (ServerPlayer viewer : sl.players()) if (sees(viewer, at)) ParticleShapes.spawnFor(viewer, fx, at, Vec3.ZERO);
    }

    /** Slashes are always shown by the client, whatever its particle setting: who wants few particles is not sent what is only for show. */
    private static boolean sees(ServerPlayer viewer, Vec3 at) {
        return viewer.distanceToSqr(at) < SEEN * SEEN && !viewer.clientInformation().particleStatus().name().equals("MINIMAL");
    }

    /** The ground under the feet, or null. */
    public Vec3 floor() {
        if (player.onGround()) return feet;
        Vec3 under = Spells.groundAt(player, sl, feet);
        return under.y > feet.y - 1e-3 || feet.y - under.y > GROUND_WITHIN ? null : under;            // (groundAt gives the point back when there is none)
    }

    // =========================
    // Particles
    // =========================

    /** How many of 'count' there are now: fewer asleep and in a crowd. */
    public int few(int count) {
        float much = count * share;
        int whole = (int) much;
        return whole + (random.nextFloat() < much - whole ? 1 : 0);
    }

    /**
     * Off a cut as the blade passes: the same cut, 'up' and 'share' as given to cut. Blocks a tick: 'outward' from the middle, 'along' the way of the blade,
     * 'rise' upward; each a little different.
     */
    public void shed(ParticleFx fx, int count, SlashFx cut, double up, float share, double outward, double along, double rise) {
        SlashFx drawn = (left ? cut.mirrored() : cut).rotated(yaw, pitch(), 0);
        int delay = cut.delayTicks() + Math.max(0, Math.round(in - share * cut.sweepTicks())), n = few(count);
        Vec3 middle = feet.add(0, up, 0);
        for (int i = 0; i < n; i++) {
            float t = (i + random.nextFloat()) / n;
            Vec3 out = drawn.outwardAt(t, 0), on = drawn.pointAt(t, 0), way = drawn.pointAt(Math.min(1, t + .02f), 0).subtract(drawn.pointAt(Math.max(0, t - .02f), 0));
            double k = .5 + random.nextDouble(), much = (random.nextDouble() - .5) * drawn.widthBlocks() * .7;
            if (way.lengthSqr() > 1e-8) way = way.normalize();
            send(fx, delay + (int) Math.ceil(t * cut.sweepTicks()), middle.add(on).add(out.scale(much)), out.scale(outward * k).add(way.scale(along * k)).add(any(.012)).add(0, rise * k, 0));
        }
    }

    /** Off a straight line as the point passes, when a thrust is drawn. 'aside' is the speed away from the line. */
    public void shedLine(ParticleFx fx, int count, Vec3 from, Vec3 to, double aside, double along, double rise) {
        Vec3 way = to.subtract(from).normalize();
        int n = few(count);
        for (int i = 0; i < n; i++) {
            Vec3 off = across(way);
            double k = .5 + random.nextDouble();
            send(fx, Math.max(0, in - 1), from.lerp(to, (i + random.nextDouble()) / n).add(off.scale(.05)), off.scale(aside * k).add(way.scale(along * k)).add(0, rise * k, 0));
        }
    }

    /** One particle at place(right, up, ahead) that flies way(...) blocks a tick, 'delay' ticks from now. Counts as one of few(...): call it that often. */
    public void mote(ParticleFx fx, int delay, double right, double up, double ahead, double toRight, double toUp, double toAhead) {
        send(fx, delay, place(right, up, ahead), way(toRight, toUp, toAhead));
    }

    /** From a point into a cone round a way (degrees wide), 'delay' ticks from now. */
    public void puff(ParticleFx fx, int count, int delay, Vec3 from, Vec3 way, double wide, double slow, double fast) {
        Vec3 w = way.normalize();
        for (int n = few(count); n > 0; n--) send(fx, delay, from, ParticleShapes.randomDirectionInCone(random, w, wide).scale(slow + random.nextDouble() * (fast - slow)));
    }

    /**
     * In a circle along the ground round the feet, between two angles from straight ahead (+ to the right; -180, 180: all around), 'radius' from them, flying outward, round
     * (+ = toward the right when ahead) and up, blocks a tick.
     */
    public void circle(ParticleFx fx, int count, int delay, double from, double to, double radius, double high, double outward, double round, double rise) {
        Vec3 on = floor();
        if (on == null) return;
        int n = few(count);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(from + (to - from) * (i + random.nextDouble()) / n), k = .7 + .6 * random.nextDouble();
            Vec3 out = way(Math.sin(a), 0, Math.cos(a)), side = way(Math.cos(a), 0, -Math.sin(a));
            send(fx, delay, on.add(out.scale(radius * (.9 + .2 * random.nextDouble()))).add(0, high, 0), out.scale(outward * k).add(side.scale(round * k)).add(0, rise * k, 0));
        }
    }

    /** A single particle at a point, standing still, that is always drawn (a flash where a blow lands). */
    public void glint(ParticleFx fx, Vec3 at) { ParticleShapes.spawn(sl, fx, at); }

    private Vec3 any(double speed) { return new Vec3((random.nextDouble() - .5) * 2 * speed, (random.nextDouble() - .5) * 2 * speed, (random.nextDouble() - .5) * 2 * speed); }

    private Vec3 across(Vec3 way) {
        Vec3 off = way.cross(new Vec3(random.nextDouble() - .5, random.nextDouble() - .5, random.nextDouble() - .5));
        return off.lengthSqr() < 1e-6 ? right : off.normalize();
    }

    private void send(ParticleFx fx, int delay, Vec3 at, Vec3 speed) {
        if (room <= 0 || !onTarget && (inTheWay(at) || inTheWay(at.add(speed.scale(5))))) return;
        room--;
        if (delay <= 0) ParticleShapes.spawn(sl, fx, at, speed);
        else Later.run(sl, delay, () -> ParticleShapes.spawn(sl, fx, at, speed));
    }

    /** Before the player's own eyes and close. Hits are further off: those are seen on the target. */
    private boolean inTheWay(Vec3 at) {
        Vec3 to = at.subtract(eye);
        double far = to.dot(look);
        return far > 0 && far < CLEAR_TO && to.subtract(look.scale(far)).length() < CLEAR * far + .1;
    }
}
