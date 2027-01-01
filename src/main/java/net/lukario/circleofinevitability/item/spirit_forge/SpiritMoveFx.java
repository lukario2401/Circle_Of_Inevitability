package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeSounds.play;

/**
 * The looks and sounds of the six signature moves (SignatureMoves decides what they do and when each of these is called). Nothing here hurts
 * or moves anybody, and everything ends by itself. Each has a character of its own, in the colour of the ingot's Sequence (ChainTrails.VEIN):
 *
 *   Shadow Step        night: a crouching shadow is torn to strips where you were, a dark streak runs round them, and it is whole again behind them
 *   Crescent           one clean, bright crescent with skins of light behind it that flies and then breaks
 *   Thousand Points    needles: each leaves a star where it went in, and the last one draws them all together and goes right through
 *   Severing Line      nothing but one hair-thin line in the air, and after a breath the wounds open all at once
 *   Reaping            heavy and dark: sickle hooks in their backs, chains that pull, the ground turning inwards, then a whole ring of the blade
 *   Returning Lance    the spear itself, two threads winding round its way; it comes back whirling
 *
 * What flies is a ModelFx with the tag given by the caller, moved once a tick (ParticleShapes.moveModel...); a tag must be new for every cast. The models
 * are made by tools/model_gen/spirit_forge_moves/models.py. See them: /spiritmovefx, or without the game tools/fx_stage/stage.py --play spirit_moves.
 */
public final class SpiritMoveFx {
    private SpiritMoveFx() {}

    // ---------- shared

    private static final ParticleFx SPARK = ParticleFx.of("fx/spark").size(.07f).endSize(.01f).sizeRandom(.4f).lifetime(7, 6).gravity(.4f).friction(.88f).glow();
    private static final ParticleFx SLIVER = ParticleFx.of("fx/sliver").size(.13f).endSize(.03f).sizeRandom(.4f).lifetime(8, 7).gravity(.25f).friction(.86f).randomRotation().spin(9f).glow();
    private static final ParticleFx GLINT = ParticleFx.of("fx/flare").endSize(.02f).lifetime(5).glow();
    private static final ParticleFx DARK = ParticleFx.of("fx/dark_mist_0").size(.30f).endSize(.10f).sizeRandom(.4f).lifetime(11, 8).gravity(-.02f).friction(.86f).randomRotation().spin(3f);
    private static final ParticleFx DUST = ParticleFx.of("fx/smoke").color(0x70B8B0A4).endColor(0x00B8B0A4).size(.12f).endSize(.26f).sizeRandom(.4f).lifetime(9, 7).friction(.84f).randomRotation();

    private static final SlashFx LINE = SlashFx.line("slash/smooth").width(.06f).taper(Taper.UNIFORM).lifetime(8).sweep(1);
    private static final SlashFx STAR = SlashFx.line("slash/smooth").width(.055f).taper(Taper.CRESCENT).fromCenter().lifetime(6).sweep(1);
    private static final ModelFx RING = ModelFx.of("shock_ring").glow().unshaded().seeThrough();

    private static ModelFx light(String name) { return ModelFx.of("spirit_forge/" + name).pivot(8, 8, 8).glow().unshaded().seeThrough(); }

    /** The colour of one ingot in the strengths a look needs: the vein itself, nearly white, deep, and the night that is left of it. */
    private record Ink(int rgb) {
        static Ink of(int sequence) { return new Ink(ChainTrails.veinColour(sequence)); }

        private static int mix(int a, int b, float part) {
            int out = 0;
            for (int s = 0; s <= 16; s += 8) out |= Math.round(Mth.lerp(part, a >> s & 255, b >> s & 255)) << s;
            return out;
        }

        int vein(int alpha) { return alpha << 24 | rgb; }
        int bright(int alpha) { return alpha << 24 | mix(rgb, 0xFFFFFF, .66f); }
        int deep(int alpha) { return alpha << 24 | mix(rgb, 0x08060E, .55f); }
        int night(int alpha) { return alpha << 24 | mix(rgb, 0x04030A, .9f); }

        /** Dark where it began, coloured, bright at its head; 'core' > 0: a white line in it. */
        SlashFx on(SlashFx fx, int alpha, int core) { return fx.color(vein(alpha)).tailColor(deep(alpha / 2)).headColor(bright(alpha)).core(core > 0 ? bright(core) : 0); }
        SlashFx thin(SlashFx fx, int alpha) { return fx.color(bright(alpha)).tailColor(vein(alpha / 2)).headColor(bright(alpha)); }
        /** One that takes light away. */
        SlashFx dark(SlashFx fx, int alpha) { return fx.translucent().color(night(alpha)).tailColor(night(0)).headColor(night(alpha)); }

        ParticleFx spark() { return SPARK.color(bright(0xFF)).endColor(vein(0)); }
        ParticleFx sliver() { return SLIVER.color(bright(0xF0)).endColor(vein(0)); }
        ParticleFx glint(float size) { return GLINT.size(size).color(bright(0xD0)).endColor(vein(0)); }
        ParticleFx mist() { return DARK.color(night(0xC0)).endColor(night(0)); }
    }

    private static Vec3 flat(Vec3 way) {
        Vec3 f = way.multiply(1, 0, 1);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 right(Vec3 way) { return flat(way).cross(new Vec3(0, 1, 0)).normalize(); }
    private static Vec3 up(double y) { return new Vec3(0, y, 0); }
    private static Vec3 middle(LivingEntity one) { return one.getBoundingBox().getCenter(); }
    private static double side(ServerPlayer player) { return player.getMainArm() == HumanoidArm.LEFT ? -1 : 1; }

    /** A cross of light that faces along 'way'. */
    private static void star(ServerLevel sl, Ink ink, Vec3 at, Vec3 way, float size, int delay) {
        float yaw = Spells.yawOf(way), pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(way.normalize().y, -1, 1)));
        for (float roll : new float[]{0, 90}) ParticleShapes.slash(sl, ink.thin(STAR.radius(size), 0xFF).delay(delay), at, yaw, pitch, roll);
        for (float roll : new float[]{45, -45}) ParticleShapes.slash(sl, ink.on(STAR.radius(size * .5f), 0xC0, 0).delay(delay), at, yaw, pitch, roll);
    }

    /** A ring square to 'way' that opens from one width to another (blocks) and is gone. */
    private static void ring(ServerLevel sl, int argb, Vec3 at, Vec3 way, float from, float to, int ticks, int delay) {
        ParticleShapes.modelAlong(sl, RING.color(argb).scale(to, 1, to).pivot(8, 0, 8).lifetime(ticks).delay(delay).key(0, ModelFx.pose().scale(from / to)).key(ticks, ModelFx.pose().scale(1), Ease.OUT)
                .during(ticks / 3, ticks, ModelFx.pose().alpha(0)), at, way);
    }

    /** A move begins, some ticks before anything comes of it: the spirit of the weapon draws itself together in the hand. */
    public static void begins(ServerLevel sl, ServerPlayer player, WeaponType type, int seq) {
        Ink ink = Ink.of(seq);
        Vec3 look = Spells.flatLook(player), hand = player.position().add(up(1.05)).add(look.scale(.55)).add(Spells.rightOf(player).scale(.42 * side(player)));
        for (int i = 0; i < 9; i++) {
            Vec3 off = ParticleShapes.randomDirectionInCone(sl.getRandom(), new Vec3(0, 1, 0), 300).scale(.75);
            ParticleShapes.spawn(sl, ink.spark().size(.05f).endSize(.02f).lifetime(5).gravity(0).friction(1).endColor(ink.bright(0x80)), hand.add(off), off.scale(-.19));
        }
        play(sl, hand, "move_gathers", .7f, SpiritForgeSounds.weight(type));
    }

    /** Hits of a move that have no look of their own. */
    public static void impact(ServerLevel sl, LivingEntity victim, int seq) {
        Ink ink = Ink.of(seq);
        ParticleShapes.spawn(sl, ink.glint(.34f), middle(victim));
        ParticleShapes.burst(sl, ink.spark(), middle(victim), 7, .12, .34);
    }

    // =========================
    // Dagger: Shadow Step
    // =========================

    private static final ModelFx SHADOW = ModelFx.of("spirit_forge/shadow").frames(5).smooth().pivot(8, 0, 8).scale(1.06f).glow();
    private static final SlashFx SHADE = SlashFx.line("slash/smooth").width(.9f).flat().lifetime(9).sweep(2);

    /** At the blink: 'from' and 'to' are the feet before and after it. */
    public static void shadowStep(ServerLevel sl, ServerPlayer player, Vec3 from, Vec3 to, LivingEntity target, int seq) {
        Ink ink = Ink.of(seq);
        Vec3 there = target.position(), way = flat(there.subtract(from)), back = flat(there.subtract(to));
        // where you were: the shadow you left is torn to strips and blown after you
        ParticleShapes.model(sl, SHADOW.color(ink.vein(0xFF)).lifetime(12).fade(0, 6).key(0, ModelFx.pose().frame(.2f)).key(11, ModelFx.pose().frame(4).forward(.7f).up(.12f), Ease.IN_OUT), from, Spells.yawOf(way), 0, 0);
        ParticleShapes.cone(sl, ink.mist(), from.add(0, .5, 0), way.add(up(.5)), 110, 9, .05, .22);
        // it runs along the ground, round them
        Vec3 turn = there.add(right(way).scale(target.getBbWidth() * .5 + .75)).add(up(.04)), a = from.add(up(.04)), b = to.add(up(.04));
        Vec3[] path = {a, a.lerp(turn, .55).add(right(way).scale(.18)), turn, b};
        for (int i = 0; i + 1 < path.length; i++) {
            Vec3 across = right(path[i + 1].subtract(path[i]));
            ParticleShapes.slashBetween(sl, ink.dark(SHADE.taper(i == 0 ? Taper.COMET : Taper.UNIFORM), 0xE0).tailColor(ink.night(i == 0 ? 0 : 0xE0)).delay(i), path[i], path[i + 1], across);
            ParticleShapes.slashBetween(sl, ink.thin(LINE.width(.045f).flat().lifetime(8).sweep(2), 0xB0).delay(i), path[i].add(up(.02)), path[i + 1].add(up(.02)), across);
        }
        // behind them it stands up again and is you (you yourself do not see it: you are inside)
        ParticleShapes.modelOn(sl, SHADOW.color(ink.vein(0xFF)).unseenByWearer().lifetime(7).fade(0, 3).key(0, ModelFx.pose().frame(4)).key(3, ModelFx.pose().frame(0), Ease.OUT), player, Vec3.ZERO, Spells.yawOf(back), 0, 0);
        ParticleShapes.ring(sl, ink.mist().size(.24f), to.add(up(.12)), .25, 10, .11);
        // the point is raised: a glint on it, and a small cross of light on the back it is meant for
        Vec3 blade = to.add(up(1.62)).add(right(back).scale(.34 * side(player))).add(back.scale(.42));
        star(sl, ink, blade, back, .26f, 1);
        Vec3 nape = there.add(up(target.getBbHeight() * .72)).subtract(back.scale(target.getBbWidth() * .5 + .06));
        for (float roll : new float[]{52, -52})
            ParticleShapes.slash(sl, ink.on(STAR.radius(.25f).width(.06f).lifetime(10).sweep(2), 0xE0, 0xC0).delay(2), nape, Spells.yawOf(back), 0, roll);
        play(sl, from, "shadow_gone", .8f, 1);
        play(sl, to, "shadow_there", .9f, 1);
    }

    // =========================
    // Sword: Crescent
    // =========================

    private static final int CRESCENT_TICKS = 24;
    private static final ModelFx CRESCENT_BODY = light("crescent_body"), CRESCENT_WAKE = light("crescent_wake"), CRESCENT_EDGE = ModelFx.of("spirit_forge/crescent_edge").pivot(8, 8, 8).glow().unshaded();
    private static final SlashFx RELEASE = SlashFx.arc("slash/smooth").radius(2.3f).width(.46f).lifetime(6).sweep(2);
    private static final SlashFx RELEASE_RIM = SlashFx.arc("slash/smooth").radius(2.85f).width(.06f).lifetime(8).sweep(2);
    /** The crescent lies in the plane of the cut, which falls from the upper right to the lower left, its back a little lower so that it is seen from behind. */
    private static final float LIES_YAW = -13.7f, LIES_PITCH = -14.7f, LIES_ROLL = -43.8f, CUT_ROLL = 42;
    /** The crescents that were cut by a left hand lie the other way. */
    private static final Set<String> LEFT_HANDED = ConcurrentHashMap.newKeySet();

    private static ModelFx.Pose lies(float side) { return ModelFx.pose().yaw(LIES_YAW * side).pitch(LIES_PITCH).roll(LIES_ROLL * side); }
    private static float sideOf(String tag) { return LEFT_HANDED.contains(tag) ? -1 : 1; }

    /** The blade crosses the front and the slash leaves it at 'at' (its middle). */
    public static void crescentStart(ServerLevel sl, ServerPlayer player, Vec3 at, Vec3 dir, int seq, String tag) {
        Ink ink = Ink.of(seq);
        float side = (float) side(player);
        if (side < 0) {
            if (LEFT_HANDED.size() > 200) LEFT_HANDED.clear();
            LEFT_HANDED.add(tag);
        }
        // the cut it comes from
        Vec3 chest = player.position().add(up(1.15));
        float tilt = Mth.clamp(player.getXRot() * .5f, -25, 25);
        for (SlashFx fx : new SlashFx[]{ink.on(RELEASE.arc(-210), 0xC8, 0x80), ink.thin(RELEASE_RIM.arc(-190), 0xD0)})
            ParticleShapes.slash(sl, (side < 0 ? fx.rotation(0, -8, CUT_ROLL).mirrored() : fx.rotation(0, -8, CUT_ROLL)), chest, player.getYRot(), tilt, 0);
        // and the slash itself
        int late = CRESCENT_TICKS;
        ModelFx.Pose small = lies(side).scale(.55f), whole = ModelFx.pose().scale(1);
        ParticleShapes.modelFacing(sl, CRESCENT_WAKE.color(ink.vein(0xD0)).tag(tag).lifetime(late).fade(4, 4).key(0, small).key(4, whole, Ease.OUT), at, dir);
        ParticleShapes.modelFacing(sl, CRESCENT_BODY.color(ink.vein(0xFF)).tag(tag).lifetime(late).fade(1, 4).key(0, small).key(3, whole, Ease.OUT), at, dir);
        ParticleShapes.modelFacing(sl, CRESCENT_EDGE.color(ink.bright(0xFF)).aura(ink.vein(0x58), .13f, 3).tag(tag).lifetime(late).fade(0, 4).key(0, small).key(3, whole, Ease.OUT), at, dir);
        Vec3 feet = player.position().add(up(.1)).add(flat(dir).scale(.8));
        ParticleShapes.cone(sl, DUST, feet, flat(dir).add(up(.15)), 120, 8, .08, .24);
        play(sl, at, "crescent_cut", 1f, 1);
    }

    private static Vec3 horn(String tag, Vec3 at, Vec3 dir, int which) {
        double a = Math.toRadians(CUT_ROLL * sideOf(tag));
        return at.add(right(dir).scale(Math.cos(a) * 1.24 * which)).add(up(Math.sin(a) * 1.24 * which)).subtract(dir.normalize().scale(.45));
    }

    /** Every tick of its flight, about a block further each time. */
    public static void crescentAt(ServerLevel sl, String tag, Vec3 at, Vec3 dir, int seq, int tick) {
        Ink ink = Ink.of(seq);
        ParticleShapes.moveModelFacing(sl, tag, at, dir);
        Vec3 step = dir.normalize();
        for (int which : new int[]{-1, 1}) {                                                       // two hairlines stay where the horns went
            Vec3 now = horn(tag, at, dir, which);
            if (tick > 0) ParticleShapes.slashBetween(sl, ink.thin(LINE.width(.04f).lifetime(9), 0xA0).tailColor(ink.bright(0xA0)), now.subtract(step), now.add(step.scale(.06)));
        }
        RandomSource random = sl.getRandom();
        double along = random.nextDouble() * 2 - 1;
        Vec3 off = horn(tag, at, dir, 1).subtract(at).scale(along).add(at).subtract(step.scale(.3));
        ParticleShapes.spawn(sl, random.nextBoolean() ? ink.spark() : ink.sliver().size(.1f), off, step.scale(.25).add(up(random.nextDouble() * .1 - .05)));
        if (tick == 1) play(sl, at, "crescent_flies", .8f, 1);
    }

    /** Spent, or against a wall: it opens once more and breaks. */
    public static void crescentEnd(ServerLevel sl, String tag, Vec3 at, Vec3 dir, int seq) {
        Ink ink = Ink.of(seq);
        float side = sideOf(tag);
        ParticleShapes.clearModels(sl, at, tag);
        ModelFx.Pose open = ModelFx.pose().scale(1.5f).alpha(0);
        ParticleShapes.modelFacing(sl, CRESCENT_BODY.color(ink.vein(0xE0)).lifetime(7).key(0, lies(side)).key(7, open, Ease.OUT), at, dir);
        ParticleShapes.modelFacing(sl, CRESCENT_EDGE.color(ink.bright(0xFF)).lifetime(6).key(0, lies(side)).key(6, ModelFx.pose().scale(1.3f).alpha(0), Ease.OUT), at, dir);
        Vec3 wide = horn(tag, at, dir, 1).subtract(at);
        for (int i = 0; i < 16; i++) {
            double k = i / 7.5 - 1;
            Vec3 out = dir.normalize().scale(.14 + .16 * (1 - Math.abs(k))).add(wide.scale(k * .14)).add(ParticleShapes.randomDirectionInCone(sl.getRandom(), new Vec3(0, 1, 0), 360).scale(.05));
            ParticleShapes.spawn(sl, i % 3 == 0 ? ink.spark() : ink.sliver(), at.add(wide.scale(k)).add(dir.normalize().scale(.5 * (1 - k * k))), out);
        }
        LEFT_HANDED.remove(tag);
        play(sl, at, "crescent_breaks", .8f, 1);
    }

    // =========================
    // Rapier: Thousand Points
    // =========================

    private static final SlashFx NEEDLE = SlashFx.line("slash/smooth").width(.06f).taper(Taper.COMET).lifetime(6).sweep(1);
    private static final ParticleFx WOUND = ParticleFx.of("fx/star4").size(.10f).endSize(.07f).friction(1).glow();
    /** Where the first four go in, in shares of the body's half width and height as the one who thrusts sees it (right, up); the last goes through the middle. */
    private static final double[][] POINTS = {{.72, .78}, {-.66, -.62}, {-.74, .58}, {.62, -.7}, {0, 0}};

    private static Vec3 point(LivingEntity target, Vec3 way, int index) {
        double wide = Mth.clamp(target.getBbWidth() * .6, .25, .9), high = Mth.clamp(target.getBbHeight() * .24, .22, .9);
        double[] p = POINTS[Mth.clamp(index, 0, 4)];
        return target.position().add(up(target.getBbHeight() * .6)).add(right(way).scale(p[0] * wide)).add(up(p[1] * high)).subtract(way.scale(target.getBbWidth() * .5 + .06));
    }

    /** One of the five thrusts lands, 'index' from 0; 4 is the deep one. */
    public static void thousandPoint(ServerLevel sl, ServerPlayer player, LivingEntity target, int index, int seq) {
        Ink ink = Ink.of(seq);
        RandomSource random = sl.getRandom();
        boolean last = index >= 4;
        Vec3 eye = player.getEyePosition(), way = flat(middle(target).subtract(eye)), in = point(target, way, index);
        Vec3 hand = eye.add(right(way).scale((.36 - .12 * (index % 3)) * side(player))).add(up(-.34 + .12 * (index % 2))).add(way.scale(.95));
        Vec3 thrust = in.subtract(hand).normalize(), out = in.add(thrust.scale(target.getBbWidth() + (last ? 2.6 : .8)));
        ParticleShapes.slashBetween(sl, ink.thin(NEEDLE.width(last ? .09f : .055f).lifetime(last ? 9 : 6), 0xFF), hand, out);
        ParticleShapes.slashBetween(sl, ink.on(NEEDLE.width(last ? .3f : .15f).lifetime(5), last ? 0x80 : 0x60, 0), hand.add(thrust.scale(.4)), out);
        // the ones you only think you saw
        for (int i = 0; i < (last ? 6 : 3); i++) {
            Vec3 beside = right(way).scale((random.nextDouble() - .5) * 1.5).add(up((random.nextDouble() - .5) * 1.3));
            Vec3 from = hand.add(beside.scale(.55)).add(way.scale(.5 + random.nextDouble() * .5)), to = in.add(beside).add(way.scale(random.nextDouble() * .7));
            ParticleShapes.slashBetween(sl, ink.on(NEEDLE.width(.035f).lifetime(4), 0x90, 0).delay(random.nextInt(2)), from, to);
        }
        ParticleShapes.cone(sl, ink.spark().size(.05f), in, way.scale(-1), 34, last ? 8 : 3, .14, .4);
        if (!last) {
            star(sl, ink, in, way, .2f, 0);
            ParticleShapes.spawn(sl, WOUND.color(ink.bright(0xFF)).endColor(ink.bright(0xC0)).lifetime(Math.max(2, 9 - 2 * index)), in);     // it stays open until the last one
            play(sl, in, "point", .7f, .94f + .07f * index);
            return;
        }
        // the four others run into the middle, and all of it leaves through the back
        for (int i = 0; i < 4; i++) ParticleShapes.slashBetween(sl, ink.thin(NEEDLE.width(.06f).lifetime(7).sweep(1), 0xE0), point(target, way, i).subtract(way.scale(.02)), in);
        star(sl, ink, in.subtract(way.scale(.05)), way, .62f, 0);
        ParticleShapes.spawn(sl, ink.glint(.5f), in);
        Vec3 behind = in.add(thrust.scale(target.getBbWidth() + .25));
        for (int i = 0; i < 7; i++) {
            Vec3 fan = ParticleShapes.randomDirectionInCone(random, thrust, 46);
            ParticleShapes.slashBetween(sl, ink.on(NEEDLE.width(.05f).lifetime(7).sweep(2), 0xC0, 0), behind, behind.add(fan.scale(1.1 + random.nextDouble() * .9)));
        }
        ring(sl, ink.bright(0xC0), behind, thrust, .3f, 1.9f, 7, 0);
        ParticleShapes.cone(sl, ink.sliver(), behind, thrust, 50, 8, .15, .45);
        play(sl, in, "point_last", 1f, 1);
    }

    // =========================
    // Katana: Severing Line
    // =========================

    private static final double BLADE_HEIGHT = 1.12;
    /** Ticks the dash takes, and from its end until the wounds open (SignatureMoves.SEVER_TO, SEVER_CUT). */
    private static final int DASH = 3, BREATH = 4;
    private static final SlashFx RAZOR = SlashFx.line("slash/smooth").width(.034f).taper(Taper.UNIFORM).lifetime(DASH + BREATH + 11).sweep(DASH);

    /** The dash begins: the line of the blade runs along with it from 'from' to 'to' (the feet) and stays in the air until the wounds open. */
    public static void severDash(ServerLevel sl, ServerPlayer player, Vec3 from, Vec3 to, int seq) {
        Ink ink = Ink.of(seq);
        Vec3 way = to.subtract(from).lengthSqr() < .01 ? flat(player.getLookAngle()) : to.subtract(from).normalize(), side = right(way);
        Vec3 a = from.add(up(BLADE_HEIGHT)).add(way.scale(.6)), b = to.add(up(BLADE_HEIGHT)).add(way.scale(.35));
        double length = a.distanceTo(b);
        // a breath of colour goes first, then the slit, and the edge in it
        ParticleShapes.slashBetween(sl, ink.on(RAZOR.width(.55f).taper(Taper.COMET).lifetime(DASH + 6), 0x90, 0), a, b);
        ParticleShapes.slashBetween(sl, ink.dark(RAZOR.width(.16f).lifetime(DASH + BREATH + 9), 0xE8).tailColor(ink.night(0xE8)), a, b);
        ParticleShapes.slashBetween(sl, RAZOR.color(ink.bright(0xFF)), a, b);
        // the flat of the cut, seen from above and below
        ParticleShapes.slashBetween(sl, ink.on(SlashFx.line("slash/streaks").width(2.1f).taper(Taper.COMET).flat().lifetime(DASH + 6).sweep(DASH), 0x68, 0), a, b, side);
        for (int tick = 0; tick < DASH; tick++) {                                                  // the ground feels every step
            int now = tick;
            Later.run(sl, tick, () -> {
                for (int i = 0; i < 4; i++)
                    ParticleShapes.spawn(sl, DUST, from.lerp(to, (now + i / 4.0) / DASH).add(up(.1)), side.scale((i % 2 == 0 ? 1 : -1) * .12).add(way.scale(.07)).add(up(.02)));
            });
        }
        for (int i = -2; i <= 2; i++) {                                                            // the air goes on without them
            if (i == 0) continue;
            Vec3 past = to.add(up(.3 + .36 * Math.abs(i))).add(side.scale(.66 * i)).add(way.scale(.3));
            ParticleShapes.slashBetween(sl, ink.thin(LINE.width(.035f).taper(Taper.COMET).lifetime(6).sweep(2), 0x80).delay(DASH + Math.abs(i) - 2), past, past.add(way.scale(2.4)));
        }
        Later.run(sl, DASH + BREATH, () -> {                                                       // the line gives way as the wounds open
            ParticleShapes.slashBetween(sl, ink.on(SlashFx.line("slash/smooth").width(.26f).taper(Taper.CRESCENT).fromCenter().lifetime(6).sweep(2), 0xD0, 0xFF), a, b);
            for (int i = 0; i < Math.min(16, 3 + 1.5 * length); i++) {
                RandomSource random = sl.getRandom();
                ParticleShapes.spawn(sl, ink.sliver().size(.09f), a.lerp(b, random.nextDouble()), up((random.nextBoolean() ? .12 : -.07) * (.5 + random.nextDouble())).add(side.scale(random.nextDouble() * .08 - .04)));
            }
        });
        play(sl, player.getEyePosition(), "sever_dash", 1f, 1);
    }

    /** Four ticks after it the wound opens ('dir': the way the blade went). */
    public static void severCut(ServerLevel sl, LivingEntity victim, Vec3 dir, int seq) {
        Ink ink = Ink.of(seq);
        Vec3 way = flat(dir), side = right(dir);
        Vec3 at = new Vec3(victim.getX(), victim.getY() + Mth.clamp(BLADE_HEIGHT, victim.getBbHeight() * .35, victim.getBbHeight() * .8), victim.getZ());
        double half = victim.getBbWidth() * .5 + .55;
        SlashFx wound = SlashFx.line("slash/smooth").fromCenter().width(.24f).taper(Taper.CRESCENT).lifetime(9).sweep(2);
        for (Vec3 line : new Vec3[]{way, side.add(up(.1))}) {
            ParticleShapes.slashBetween(sl, ink.dark(wound.width(.36f).lifetime(10), 0xC0), at.subtract(line.scale(half)), at.add(line.scale(half)));
            ParticleShapes.slashBetween(sl, ink.on(wound, 0xE0, 0xFF), at.subtract(line.scale(half)), at.add(line.scale(half)));
        }
        ring(sl, ink.bright(0xB0), at, up(1), (float) half * .8f, (float) half * 4.2f, 7, 0);
        for (int i = 0; i < 12; i++) {                                                             // it opens sideways, flat, like a page
            double a = Math.PI * 2 * i / 12 + sl.getRandom().nextDouble() * .4;
            Vec3 out = way.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
            ParticleShapes.spawn(sl, i % 3 == 0 ? ink.spark() : ink.sliver(), at.add(out.scale(half * .5)), out.scale(.16 + sl.getRandom().nextDouble() * .2).add(way.scale(.1)).add(up(.04)));
        }
        play(sl, at, "sever_wound", .9f, .95f + sl.getRandom().nextFloat() * .1f);
    }

    // =========================
    // Scythe: Reaping
    // =========================

    private static final int MOST_CHAINS = 10;
    private static final double REAP_RADIUS = 6;
    private static final ModelFx HOOK = ModelFx.of("spirit_forge/reap_hook").pivot(8, 8, 8).glow();
    private static final SlashFx CHAIN = SlashFx.line("slash/dashed").width(.3f).taper(Taper.UNIFORM).lifetime(3).sweep(1), CHAIN_SHADE = SlashFx.line("slash/smooth").width(.17f).taper(Taper.UNIFORM).lifetime(3).sweep(1);
    private static final SlashFx SUCK = SlashFx.arc("slash/band").flat().radius(6).endRadius(1.1f).arc(230).width(1.1f).taper(Taper.COMET).lifetime(9).sweep(4);
    private static final SlashFx REAP_RING = SlashFx.arc("slash/band").radius(2.7f).endRadius(3.5f).arc(-460).width(1.35f).taper(Taper.UNIFORM).lifetime(14).sweep(6);
    private static final SlashFx REAP_DARK = SlashFx.arc("slash/smooth").radius(2.1f).endRadius(2.8f).arc(-460).width(.85f).taper(Taper.UNIFORM).lifetime(15).sweep(6);
    private static final SlashFx REAP_RIM = SlashFx.arc("slash/smooth").radius(3.5f).endRadius(4.15f).arc(-450).width(.1f).taper(Taper.UNIFORM).lifetime(17).sweep(6);

    /** The scythe has hooked them: for 'ticks' they are dragged in. */
    public static void reapPull(ServerLevel sl, ServerPlayer player, List<LivingEntity> pulled, int ticks, int seq) {
        Ink ink = Ink.of(seq);
        List<LivingEntity> hooked = List.copyOf(pulled.subList(0, Math.min(pulled.size(), MOST_CHAINS)));
        for (LivingEntity one : hooked) {
            Vec3 toMe = flat(player.position().subtract(one.position()));
            float big = Mth.clamp(Math.max(one.getBbWidth() / .6f, one.getBbHeight() / 1.9f), .6f, 3.5f);
            ParticleShapes.modelOn(sl, HOOK.color(ink.vein(0xFF)).scale(big).lifetime(ticks + 4).fade(1, 4).key(0, ModelFx.pose().scale(.4f).forward(-.5f).pitch(40)).key(3, ModelFx.pose().scale(1).forward(-.12f).pitch(0), Ease.OUT_BACK),
                    one, up(one.getBbHeight() * .56), Spells.yawOf(toMe), 0, 0);
            ParticleShapes.cone(sl, ink.spark(), middle(one), toMe, 70, 4, .12, .3);
        }
        Later.repeat(sl, 1, Math.max(1, ticks), t -> {
            if (!player.isAlive() || player.level() != sl) return false;
            Vec3 hand = player.position().add(up(1.35 - .03 * t)).add(Spells.flatLook(player).scale(1.25)).add(Spells.rightOf(player).scale(.3 * side(player)));
            for (LivingEntity one : hooked) {
                if (!one.isAlive() || one.level() != sl) continue;
                Vec3 to = one.position().add(up(one.getBbHeight() * .56)), way = to.subtract(hand);
                if (way.length() < .6) continue;
                to = to.subtract(way.normalize().scale(one.getBbWidth() * .5 + .25));
                ParticleShapes.slashBetween(sl, ink.dark(CHAIN_SHADE, 0xD0).tailColor(ink.night(0xD0)), to, hand);
                ParticleShapes.slashBetween(sl, CHAIN.color(ink.vein(0xFF)).headColor(ink.bright(0xFF)), to, hand);
                if (t % 3 == 1) ParticleShapes.spawn(sl, DUST, one.position().add(up(.1)), way.normalize().scale(-.1));
            }
            return true;
        });
        // the ground turns inwards
        Vec3 ground = player.position().add(up(.05));
        for (int i = 0; i < 5; i++) {
            float turn = i * 72 + player.getYRot() + 30;
            int delay = Math.round(i * Math.max(1, ticks - 5) / 5f);
            ParticleShapes.slash(sl, ink.dark(SUCK, 0xB8).delay(delay), ground.add(up(.004 * i)), turn, 0, 0);
            ParticleShapes.slash(sl, ink.on(SUCK.width(.16f).radius(6.2f), 0xA0, 0).delay(delay), ground.add(up(.03)), turn + 7, 0, 0);
        }
        Later.times(sl, 0, 3, Math.max(1, ticks / 3), i -> ParticleShapes.ring(sl, ink.mist().size(.34f).lifetime(12, 4).friction(.97f), ground.add(up(.25)), REAP_RADIUS * (.95 - .12 * i), 12, -.34));
        play(sl, player.getEyePosition(), "reap_hooks", 1f, 1);
        play(sl, player.getEyePosition(), "reap_drags", .9f, 1);
    }

    /** The blade crosses the front and goes round the whole circle. */
    public static void reapSweep(ServerLevel sl, ServerPlayer player, int seq) {
        Ink ink = Ink.of(seq);
        Vec3 at = player.position().add(up(1.0)), ground = player.position().add(up(.06));
        boolean left = side(player) < 0;
        for (SlashFx fx : new SlashFx[]{ink.dark(REAP_DARK, 0xD8).tailColor(ink.night(0x90)), ink.on(REAP_RING, 0xA8, 0), ink.thin(REAP_RIM, 0xE0)}) {
            SlashFx turned = fx.rotation(-160, 0, 7);                                              // it begins at the back and is in front after a quarter of its way
            ParticleShapes.slash(sl, left ? turned.mirrored() : turned, at, player.getYRot(), 0, 0);
        }
        ring(sl, ink.night(0xD0), ground, up(1), 1.4f, 9.5f, 10, 0);
        ring(sl, ink.vein(0xC0), ground.add(up(.03)), up(1), 1, 8.6f, 9, 1);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 26; i++) {
            double a = Math.PI * 2 * i / 26 + random.nextDouble() * .2, far = 2.3 + random.nextDouble() * 1.5;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), round = new Vec3(out.z, 0, -out.x).scale(left ? -1 : 1);
            ParticleFx what = i % 3 == 0 ? ink.mist() : i % 3 == 1 ? ink.sliver() : DUST;
            ParticleShapes.spawn(sl, what, ground.add(out.scale(far)).add(up(i % 3 == 1 ? .9 : .1)), round.scale(.22).add(out.scale(.08)).add(up(.05 + random.nextDouble() * .16)));
        }
        play(sl, at, "reap_sweep", 1.1f, 1);
    }

    // =========================
    // Spear: Returning Lance
    // =========================

    private static final int LANCE_TICKS = 100, TURN = 68;
    private static final ModelFx LANCE_HELIX = light("lance_helix");
    private static final SlashFx WHEEL = SlashFx.arc("slash/smooth").radius(1.42f).arc(-150).width(.18f).taper(Taper.COMET).rotation(0, 0, 90).lifetime(4).sweep(1);

    private static ModelFx lance(String part, String tag) { return ModelFx.of("spirit_forge/lance_" + part).pivot(8, 8, 8).glow().tag(tag).lifetime(LANCE_TICKS).fade(0, 3); }

    /** It leaves the hand: 'from' is the hand, the spear is seen a little ahead of it. */
    public static void lanceThrow(ServerLevel sl, ServerPlayer player, ItemStack stack, Vec3 from, Vec3 dir, int seq, String tag) {
        Ink ink = Ink.of(seq);
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        Vec3 way = dir.normalize(), first = from.add(way);
        String metal = switch (IngotTier.of(seq).metal()) {
            case IRON -> "iron";
            case DIAMOND -> "diamond";
            case NETHERITE -> "netherite";
        };
        ParticleShapes.modelAlong(sl, lance("body_" + metal, tag), first, dir);
        ParticleShapes.modelAlong(sl, lance("grip_" + (weapon == null ? Hilt.LEATHER : weapon.hilt()).id(), tag), first, dir);
        ParticleShapes.modelAlong(sl, lance("vein", tag).unshaded().color(ink.vein(0xFF)), first, dir);
        ParticleShapes.modelAlong(sl, lance("core", tag).unshaded().color(ink.bright(0xFF)), first, dir);
        ParticleShapes.modelAlong(sl, lance("spirit", tag).unshaded().seeThrough().color(ink.vein(0xFF)).key(0, ModelFx.pose().alpha(.5f)).key(4, ModelFx.pose().alpha(1)), first, dir);
        ring(sl, ink.bright(0xB0), from.add(way.scale(1.5)), way, .5f, 2.3f, 7, 0);
        ring(sl, ink.vein(0xA0), from.add(way.scale(3.4)), way, .3f, 1.5f, 7, 1);
        ParticleShapes.cone(sl, ink.sliver(), from.add(way.scale(1.3)), way, 40, 8, .2, .55);
        ParticleShapes.cone(sl, DUST, player.position().add(up(.1)), flat(dir).scale(-1).add(up(.2)), 130, 7, .05, .17);
        play(sl, from, "lance_throw", 1f, 1);
    }

    /** Every tick of its way, two blocks each. Back it comes end over end. */
    public static void lanceAt(ServerLevel sl, String tag, Vec3 at, Vec3 dir, int seq, boolean returning) {
        Ink ink = Ink.of(seq);
        Vec3 way = dir.normalize();
        if (!returning) {
            ParticleShapes.moveModelAlong(sl, tag, at, way);
            ParticleShapes.modelAlong(sl, LANCE_HELIX.color(ink.vein(0xE0)).lifetime(12).fade(1, 9).key(0, ModelFx.pose().scale(1)).key(12, ModelFx.pose().scale(1.18f).spin(70), Ease.OUT), at.subtract(way.scale(1.2)), way);
            ParticleShapes.slashBetween(sl, ink.on(LINE.width(.1f).lifetime(8), 0xA0, 0xC0).tailColor(ink.vein(0xA0)), at.subtract(way.scale(2.6)), at.subtract(way.scale(.5)));
            return;
        }
        float yaw = Spells.yawOf(way), pitch = Math.floorMod(sl.getGameTime() * TURN, 360L);         // (the angle goes the short way round on the client, so less than 180 a tick)
        ParticleShapes.moveModel(sl, tag, at, yaw, pitch, 0);
        // the wheel it draws: where the tip and the butt were in the last ticks (roll 90 stands the arc up along its way; a tip at 'pitch' is 90 - pitch degrees up)
        for (int half = 0; half < 2; half++)
            ParticleShapes.slash(sl, ink.on(half == 0 ? WHEEL : WHEEL.width(.08f), half == 0 ? 0xD0 : 0x80, 0), at, yaw, -(90 - pitch - 180 * half + 75), 0);
        if (sl.getGameTime() % 2 == 0) ParticleShapes.spawn(sl, ink.spark(), at, way.scale(.3));
        if (sl.getGameTime() % 4 == 0) play(sl, at, "lance_whirls", .6f, 1.05f);
    }

    /** It goes through somebody, in and out behind. */
    public static void lanceHit(ServerLevel sl, LivingEntity victim, Vec3 dir, int seq) {
        Ink ink = Ink.of(seq);
        Vec3 way = dir.normalize(), at = middle(victim), in = at.subtract(way.scale(victim.getBbWidth() * .5 + .1)), out = at.add(way.scale(victim.getBbWidth() * .5 + .2));
        star(sl, ink, in, way, .5f, 0);
        ParticleShapes.slashBetween(sl, ink.on(NEEDLE.width(.28f).lifetime(7).sweep(2), 0xC0, 0xFF), in.subtract(way.scale(.8)), out.add(way.scale(2.2)));
        ring(sl, ink.bright(0xD0), out, way, .4f, 2.2f, 7, 0);
        ParticleShapes.cone(sl, ink.sliver(), out, way, 52, 10, .18, .5);
        ParticleShapes.cone(sl, ink.spark(), in, way.scale(-1), 60, 5, .12, .3);
        play(sl, at, "lance_pierces", .95f, .96f + sl.getRandom().nextFloat() * .08f);
    }

    /** Its flight is broken off (the spear was put away, dropped, its thrower died): it comes apart where it is, 'at'. */
    public static void lanceGone(ServerLevel sl, String tag, Vec3 at, int seq) {
        Ink ink = Ink.of(seq);
        ParticleShapes.clearModels(sl, at, tag);
        ParticleShapes.burst(sl, ink.sliver(), at, 12, .06, .2);
        play(sl, at, "crescent_breaks", .5f, .8f);
    }

    /** It is in the hand again. */
    public static void lanceCaught(ServerLevel sl, ServerPlayer player, String tag, int seq) {
        Ink ink = Ink.of(seq);
        ParticleShapes.clearModels(sl, player.position(), tag);
        Vec3 ahead = Spells.flatLook(player), hand = player.position().add(up(1.85)).add(Spells.rightOf(player).scale(.5 * side(player))).add(ahead.scale(.5));
        star(sl, ink, hand, ahead, .42f, 0);
        ring(sl, ink.vein(0x70), hand.add(ahead.scale(.9)), ahead, .9f, .25f, 5, 0);                  // (small and ahead: it is right before their own eyes)
        for (int i = 0; i < 8; i++) {                                                              // what was left behind comes after it
            double a = Math.PI * 2 * i / 8;
            Vec3 off = Spells.rightOf(player).scale(Math.cos(a)).add(up(Math.sin(a)));
            ParticleShapes.spawn(sl, ink.spark().lifetime(5).gravity(0), hand.add(off.scale(1.1)), off.scale(-.24));
        }
        play(sl, hand, "lance_caught", 1f, 1);
    }
}
