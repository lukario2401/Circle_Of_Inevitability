package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The trails of the forged weapons' attacks and the sparks where they land. Each weapon has a hand of its own:
 *
 *   dagger   two tiny slivers side by side, an X for the last one
 *   sword    clean crescents, a whole ring for the spin
 *   rapier   needle lines with a pinpoint where the point stops
 *   katana   long thin razor crescents; a hairline stays in the air when they are gone
 *   scythe   huge heavy crescents with a dark streak running inside them
 *   spear    lance lines, and one wide sweep
 *
 * Asleep they are faint pale steel; awake they glow in the colour of the ingot's Sequence (VEIN).
 *
 * Each goes the way the blade goes (client/animation/SpiritForgeSwings): 'roll' tilts it (+ = the right end higher), a
 * minus before the arc means from right to left. To see them with the swings without the game: tools/swing_stage
 * (docs/ANIMATIONS.md, "Seeing a swing without the game").
 */
public final class ChainTrails {
    private ChainTrails() {}

    /**
     * The glowing vein of each Sequence, 0xRRGGBB, from Sequence 0 to 9: white gold, gold, ember red, rose, violet, indigo,
     * sky blue, green, teal, misty gray blue. The same colours as the models' (client/spirit_forge/SpiritForgeLooks).
     */
    static final int[] VEIN = {0xFFF0B8, 0xFFBE2E, 0xFF5226, 0xFF5E98, 0xB45CFF, 0x5F62FF, 0x52B8FF, 0x52D868, 0x2CC9B4, 0x9FB4CC};
    /** What a sleeping blade leaves behind. */
    private static final int STEEL = 0xC6D2DE;

    /** The colour of an ingot of that Sequence, 9 (weakest) .. 0; a number outside is the nearest. */
    static int veinColour(int sequence) { return VEIN[Mth.clamp(sequence, 0, 9)]; }

    // ---------- one line (or two) for each weapon's strokes; colours are put on when they are drawn (Ink)

    private static final SlashFx DAGGER_CUT = SlashFx.arc("slash/smooth").radius(1.35f).width(.17f).lifetime(5).sweep(2);
    private static final SlashFx DAGGER_STAB = SlashFx.line("slash/smooth").width(.10f).taper(Taper.COMET).lifetime(5).sweep(1);

    private static final SlashFx SWORD_CRESCENT = SlashFx.arc("slash/smooth").radius(2.15f).width(.62f).lifetime(7).sweep(2);
    private static final SlashFx SWORD_RIM = SlashFx.arc("slash/smooth").radius(2.62f).width(.08f).lifetime(8).sweep(2);
    /** Begins at the left, passes the front after a fifth of its way and ends there a whole turn later: 450 degrees. */
    private static final SlashFx SWORD_RING = SlashFx.arc("slash/smooth").radius(1.95f).endRadius(2.55f).arc(450).width(.42f).taper(Taper.UNIFORM)
            .lifetime(13).sweep(6).rotation(135, 0, 0);

    private static final SlashFx RAPIER_NEEDLE = SlashFx.line("slash/smooth").width(.055f).taper(Taper.COMET).lifetime(6).sweep(1);
    private static final SlashFx RAPIER_POINT = SlashFx.line("slash/smooth").width(.05f).taper(Taper.CRESCENT).fromCenter().lifetime(5).sweep(1);

    private static final SlashFx KATANA_RAZOR = SlashFx.arc("slash/smooth").radius(2.35f).width(.26f).lifetime(7).sweep(2);
    private static final SlashFx KATANA_HAIR = SlashFx.arc("slash/smooth").radius(2.44f).width(.035f).lifetime(17).sweep(2);

    private static final SlashFx SCYTHE_ARC = SlashFx.arc("slash/band").radius(2.65f).width(1f).lifetime(10).sweep(4);
    private static final SlashFx SCYTHE_DARK = SlashFx.arc("slash/smooth").translucent().radius(2.02f).width(.46f).lifetime(11).sweep(4);
    private static final SlashFx SCYTHE_RIM = SlashFx.arc("slash/smooth").radius(3.22f).width(.09f).lifetime(12).sweep(4);

    private static final SlashFx SPEAR_LANCE = SlashFx.line("slash/streaks").width(.2f).taper(Taper.COMET).lifetime(7).sweep(2);
    private static final SlashFx SPEAR_CORE = SlashFx.line("slash/smooth").width(.06f).taper(Taper.COMET).lifetime(6).sweep(2);
    private static final SlashFx SPEAR_SWEEP = SlashFx.arc("slash/streaks").radius(3.25f).width(.6f).lifetime(10).sweep(4);
    private static final SlashFx SPEAR_RIM = SlashFx.arc("slash/smooth").radius(3.95f).width(.09f).lifetime(11).sweep(4);

    private static final ParticleFx SPARK = ParticleFx.of("fx/spark").size(.07f).endSize(.01f).sizeRandom(.4f).lifetime(5, 5).gravity(.5f).friction(.86f).glow();
    private static final ParticleFx GLINT = ParticleFx.of("fx/flare").endSize(.02f).lifetime(4).glow();

    /** A trail is placed this many ticks before the blow: no stroke needs longer from its beginning to the front. */
    private static final int AHEAD = 2;

    /**
     * The trail of a step that begins now: it crosses the front 'impactIn' ticks from now, when the blade does. It is put where
     * the player is just before that, so it does not stay behind somebody who runs.
     *
     * @param step from 0
     */
    public static void play(ServerLevel sl, ServerPlayer player, WeaponType type, int step, ForgedWeapon weapon, boolean awake, int impactIn) {
        int ahead = Math.min(AHEAD, Math.max(0, impactIn));
        Ink ink = new Ink(awake ? veinColour(weapon.sequence()) : STEEL, awake);
        Later.run(sl, impactIn - ahead, () -> {
            if (player.isAlive() && player.level() == sl) draw(new Front(sl, player, ahead, ink), type, step);
        });
    }

    private static void draw(Front f, WeaponType type, int step) {
        Ink ink = f.ink;
        switch (type) {
            case DAGGER -> {
                switch (Math.floorMod(step, 5)) {
                    case 0 -> slivers(f, 1.3, 0);
                    case 1 -> crossCut(f, -105, 28);
                    case 2 -> crossCut(f, 105, 22);
                    case 3 -> slivers(f, .85, -.25);
                    default -> { crossCut(f, -95, 50); crossCut(f, 95, -50); }
                }
            }
            case SWORD -> {
                switch (Math.floorMod(step, 4)) {
                    case 0 -> crescent(f, -165, 20, 0);
                    case 1 -> crescent(f, 165, 22, 0);
                    case 2 -> crescent(f, -160, 60, -12);
                    default -> {
                        f.cut(ink.on(SWORD_RING, 0xA0, 0x40), 1.15, .2f);
                        crescent(f, 150, 3, 0);
                    }
                }
            }
            case RAPIER -> {
                switch (Math.floorMod(step, 3)) {
                    case 0 -> needle(f, 1.55, 0, 3.2, .17f);
                    case 1 -> needle(f, .95, -.15, 3.2, .17f);
                    default -> needle(f, 1.25, 0, 3.6, .3f);
                }
            }
            case KATANA -> {
                switch (Math.floorMod(step, 4)) {
                    case 0 -> razor(f, 215, 12, 0, 1.35f);
                    case 1 -> razor(f, -190, 52, -10, 1);
                    case 2 -> razor(f, 190, 46, 10, 1);
                    default -> razor(f, -185, 81, -24, 1.2f);
                }
            }
            case SCYTHE -> {
                switch (Math.floorMod(step, 3)) {
                    case 0 -> reap(f, -205, 14, 0);
                    case 1 -> reap(f, 205, 14, 0);
                    default -> reap(f, -215, 40, -8);
                }
            }
            case SPEAR -> {
                switch (Math.floorMod(step, 4)) {
                    case 0 -> lance(f, 1.05, 0, 4.2);
                    case 1 -> lance(f, 1.3, .1, 4.2);
                    case 2 -> lance(f, .85, -.3, 4.4);
                    default -> {
                        f.cut(ink.on(SPEAR_SWEEP.arc(-180).layers(3).spread(.22f).rotation(0, 0, 10), 0x90, 0), 1.1, .5f);
                        f.cut(ink.thin(SPEAR_RIM.arc(-170).rotation(0, 0, 10), 0xC0), 1.1, .5f);
                    }
                }
            }
        }
    }

    // ---------- the hand of each weapon

    private static void slivers(Front f, double up, double end) {
        f.thrust(f.ink.on(DAGGER_STAB, 0xC0, 0xA0), .34, up, .75, 1.9, end);
        f.thrust(f.ink.on(DAGGER_STAB.width(.06f), 0x90, 0), .16, up - .16, .8, 1.75, end - .12);
    }

    private static void crossCut(Front f, float arc, float roll) {
        f.cut(f.ink.on(DAGGER_CUT.arc(arc).rotation(0, 0, roll), 0xD0, 0xB0), 1.2, .5f);
        f.cut(f.ink.on(DAGGER_CUT.arc(arc * .8f).radius(1.62f).width(.09f).rotation(0, 0, roll), 0x90, 0), 1.2, .5f);
    }

    private static void crescent(Front f, float arc, float roll, float pitch) {
        f.cut(f.ink.on(SWORD_CRESCENT.arc(arc).rotation(0, pitch, roll), 0xB0, 0x50), 1.15, .5f - pitch / Math.abs(arc));
        f.cut(f.ink.thin(SWORD_RIM.arc(arc * .9f).rotation(0, pitch, roll), 0xB0), 1.15, .5f - pitch / Math.abs(arc * .9f));
    }

    private static void needle(Front f, double up, double end, double to, float star) {
        Vec3 tip = f.thrust(f.ink.thin(RAPIER_NEEDLE, 0xFF), .32, up, .9, to, end);
        f.thrust(f.ink.on(RAPIER_NEEDLE.width(.12f).lifetime(5), 0x60, 0), .32, up, 1.2, to - .2, end);
        for (float roll : new float[]{0, 90}) f.at(f.ink.thin(RAPIER_POINT.radius(star).rotation(0, 0, roll), 0xFF), tip);
        for (float roll : new float[]{45, -45}) f.at(f.ink.on(RAPIER_POINT.radius(star * .6f).rotation(0, 0, roll), 0xC0, 0), tip);
    }

    private static void razor(Front f, float arc, float roll, float pitch, float weight) {
        float share = .5f - pitch / Math.abs(arc);
        f.cut(f.ink.on(KATANA_RAZOR.arc(arc).width(.26f * weight).rotation(0, pitch, roll), 0xE0, 0xA0), 1.2, share);
        f.cut(f.ink.on(KATANA_HAIR.arc(arc * .96f).rotation(0, pitch, roll), 0xC0, 0), 1.2, share);
    }

    private static void reap(Front f, float arc, float roll, float pitch) {
        float share = .5f - pitch / Math.abs(arc);
        f.cut(f.ink.dark(SCYTHE_DARK.arc(arc * .92f).rotation(0, pitch, roll), 0xC8), 1.0, share);
        f.cut(f.ink.on(SCYTHE_ARC.arc(arc).rotation(0, pitch, roll), 0x8C, 0), 1.0, share);
        f.cut(f.ink.thin(SCYTHE_RIM.arc(arc * .94f).rotation(0, pitch, roll), 0xC0), 1.0, share);
    }

    private static void lance(Front f, double up, double end, double to) {
        f.thrust(f.ink.on(SPEAR_LANCE.layers(3).spread(.1f), 0xA0, 0), .36, up, 1.1, to, end);
        f.thrust(f.ink.thin(SPEAR_CORE, 0xE0), .36, up, 1.4, to + .1, end);
    }

    // ---------- where a blow lands

    /** Where the blow lands: a few sparks the way the blade goes, and each weapon's own small mark. */
    public static void impact(ServerLevel sl, ServerPlayer player, LivingEntity target, WeaponType type, int step, ForgedWeapon weapon, boolean awake) {
        Ink ink = new Ink(awake ? veinColour(weapon.sequence()) : STEEL, awake);
        float yaw = player.getYRot();
        double side = player.getMainArm() == HumanoidArm.LEFT ? -1 : 1, h = target.getBbHeight();
        Vec3 middle = target.getBoundingBox().getCenter(), toPlayer = player.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        double y = Mth.clamp(player.getY() + 1.2, target.getY() + h * .3, target.getY() + h * .9);
        Vec3 at = new Vec3(middle.x, y, middle.z).add(toPlayer.scale(target.getBbWidth() * .55));
        Vec3 ahead = Vec3.directionFromRotation(0, yaw), right = new Vec3(-ahead.z, 0, ahead.x).scale(side), up = new Vec3(0, 1, 0);
        ParticleFx spark = SPARK.color(ink.bright(0xFF)).endColor(ink.of(0)), glint = GLINT.color(ink.bright(0xD0)).endColor(ink.of(0));
        int few = awake ? 2 : 1;
        switch (type) {
            case DAGGER -> {
                boolean stab = step == 0 || step == 3;
                Vec3 way = stab ? toPlayer.add(up.scale(.4)) : right.scale(step == 1 ? -1 : 1).add(toPlayer.scale(.5));
                ParticleShapes.cone(sl, spark, at, way, 50, 2 * few, .12, .28);
                if (step == 4) ParticleShapes.spawn(sl, glint.size(.28f), at);
            }
            case SWORD -> {
                ParticleShapes.cone(sl, spark, at, right.scale(step == 1 || step == 3 ? 1 : -1).add(toPlayer.scale(.6)).add(up.scale(step == 2 ? -.5 : .2)), 60, 4 * few, .15, .38);
                ParticleShapes.spawn(sl, glint.size(.3f), at);
            }
            case RAPIER -> {                                                                   // straight in, a pinpoint
                ParticleShapes.cone(sl, spark.size(.05f), at, toPlayer, 24, 2 * few, .2, .45);
                ParticleShapes.spawn(sl, glint.size(step == 2 ? .36f : .22f), at);
            }
            case KATANA -> {                                                                   // one hair-thin line across the body
                float roll = (step == 0 ? 12 : step == 1 ? 52 : step == 2 ? 46 : 81) * (float) side;
                ParticleShapes.slash(sl, ink.thin(SlashFx.line("slash/smooth").fromCenter().radius(.75f).width(.045f).taper(Taper.CRESCENT).lifetime(10).sweep(2), 0xFF),
                        at, yaw, 0, roll);
                ParticleShapes.cone(sl, spark, at, right.scale(step == 0 || step == 2 ? 1 : -1).add(up.scale(step == 2 ? .8 : step == 3 ? -1 : 0)), 30, 3 * few, .2, .45);
            }
            case SCYTHE -> {                                                                   // heavy: thrown up and falling
                ParticleShapes.cone(sl, spark.size(.09f).lifetime(9, 6), at, right.scale(step == 1 ? 1 : -1).add(up.scale(.7)), 80, 5 * few, .15, .42);
                ParticleShapes.spawn(sl, glint.size(.42f), at);
            }
            case SPEAR -> {                                                                    // goes in here and comes out behind
                Vec3 behind = at.subtract(toPlayer.scale(target.getBbWidth() * 1.1));
                if (step == 3) ParticleShapes.cone(sl, spark, at, right.scale(-1).add(toPlayer.scale(.4)), 50, 4 * few, .15, .4);
                else ParticleShapes.cone(sl, spark, behind, toPlayer.scale(-1), 34, 4 * few, .18, .42);
                ParticleShapes.spawn(sl, glint.size(.28f), at);
            }
        }
    }

    // ---------- helpers

    /** The colour of one weapon, in the strengths the strokes need. Asleep everything is less than half as strong. */
    private record Ink(int rgb, boolean awake) {
        private int alpha(int alpha) { return (awake ? alpha : alpha * 2 / 5) << 24; }
        private static int mix(int a, int b, float part) {
            int out = 0;
            for (int s = 0; s <= 16; s += 8) out |= Math.round(Mth.lerp(part, a >> s & 255, b >> s & 255)) << s;
            return out;
        }

        int of(int alpha) { return alpha(alpha) | rgb; }
        /** Nearly white, with a breath of the colour. */
        int bright(int alpha) { return alpha(alpha) | mix(rgb, 0xFFFFFF, .6f); }
        int deep(int alpha) { return alpha(alpha) | mix(rgb, 0x08060E, .55f); }

        /** The usual stroke: dark where it began, coloured, bright at its head, with a white line in it when core > 0. */
        SlashFx on(SlashFx fx, int alpha, int core) {
            return fx.color(of(alpha)).tailColor(deep(alpha / 2)).headColor(bright(alpha)).core(core > 0 ? bright(core) : 0);
        }

        /** A thin bright line. */
        SlashFx thin(SlashFx fx, int alpha) { return fx.color(bright(alpha)).tailColor(of(alpha / 2)).headColor(bright(alpha)); }

        /** A stroke that takes light away (for translucent ones). */
        SlashFx dark(SlashFx fx, int alpha) {
            int night = alpha(alpha) | mix(rgb, 0x05030A, .9f);
            return fx.color(night).tailColor(night & 0xFFFFFF).headColor(alpha(alpha) | mix(rgb, 0x05030A, .7f));
        }
    }

    /** Where somebody stands and looks as the blade comes round, and how many ticks until it is in front of them. */
    private record Front(ServerLevel sl, ServerPlayer player, int in, Ink ink) {

        private boolean left() { return player.getMainArm() == HumanoidArm.LEFT; }

        /**
         * A cut around the player, its middle 'up' blocks above their feet; 'share' of its way is done when it crosses the
         * front. Looking up or down tilts it, but less than the view.
         */
        void cut(SlashFx fx, double up, float share) {
            int delay = Math.max(0, Math.round(in - share * fx.sweepTicks()));
            ParticleShapes.slash(sl, (left() ? fx.mirrored() : fx).delay(delay), player.position().add(0, up, 0), player.getYRot(), Mth.clamp(player.getXRot() * .5f, -25, 25), 0);
        }

        /**
         * A thrust from the hand (so far to the side, up from the feet, ahead) to the point 'to' blocks along the view, 'end' above
         * it. It is there when the blow lands. Returns that point.
         */
        Vec3 thrust(SlashFx fx, double side, double up, double from, double to, double end) {
            Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()), right = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 hand = player.position().add(0, up, 0).add(ahead.scale(from)).add(right.scale(left() ? -side : side));
            Vec3 tip = player.getEyePosition().add(Vec3.directionFromRotation(Mth.clamp(player.getXRot(), -60, 60), player.getYRot()).scale(to)).add(0, end - .12, 0);
            ParticleShapes.slashBetween(sl, fx.delay(Math.max(0, in - fx.sweepTicks())), hand, tip);
            return tip;
        }

        /** A mark at a point, facing the player, when the blow lands. */
        void at(SlashFx fx, Vec3 point) {
            ParticleShapes.slash(sl, fx.delay(in), point, player.getYRot(), player.getXRot(), 0);
        }
    }
}
