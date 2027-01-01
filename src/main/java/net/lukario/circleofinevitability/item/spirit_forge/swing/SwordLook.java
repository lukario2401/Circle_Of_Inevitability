package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.world.phys.Vec3;

/**
 * A knight's light. Every cut is a wing: a hard bright edge with two rows of feathers hanging from it. On the ground round the feet each of the three cuts
 * writes another third of a circle of heraldic signs; the spin closes and lights it, sends a ring outward along the ground and raises rays of light on its rim.
 * Orderly and upright: stars, rays and feathers that rise slowly. Pictures: tools/model_gen/spirit_forge/swing_fx/sword.py.
 */
final class SwordLook implements SwingLook {

    private static final String WING_PICTURE = "slash/forge/sword_wing", WING_LIGHT = "slash/forge/sword_wing_lit";
    private static final SlashFx WING = SlashFx.arc(WING_PICTURE).radius(2.1f).width(.86f).lifetime(6).sweep(2);
    private static final SlashFx STUDS = SlashFx.arc("slash/forge/sword_studs").translucent().radius(2.75f).width(.2f).lifetime(9).sweep(2);

    /** The spin is three wings, one after the other, that widen from SPIN_FROM to SPIN_TO: together 450 degrees, over the front after a fifth and again at the end. */
    private static final float SPIN_FROM = 1.9f, SPIN_TO = 2.5f, SPIN_UP = 1.02f;
    private static final SlashFx SPIN = SlashFx.arc(WING_PICTURE).translucent().width(.62f).arc(154).taper(Taper.UNIFORM).lifetime(6).sweep(2);
    private static final SlashFx SPIN_EDGE = SlashFx.arc(WING_LIGHT).radius(SPIN_FROM).endRadius(SPIN_TO).width(.62f).arc(450).taper(Taper.UNIFORM).lifetime(13).sweep(6).rotation(135, 0, 0);

    /** Half a pair of wings low behind the back. */
    private static final SlashFx MANTLE = SlashFx.arc(WING_PICTURE).radius(1).width(.5f).taper(Taper.COMET).lifetime(9).sweep(3);

    private static final float CIRCLE = 1.35f;
    private static final SlashFx SIGNS = SlashFx.arc("slash/forge/sword_signs").translucent().flat().radius(CIRCLE).width(.56f).arc(114).taper(Taper.UNIFORM);
    private static final SlashFx OUTWARD = SlashFx.arc("slash/forge/sword_halo").translucent().flat().radius(1.85f).endRadius(2.8f).width(.46f).arc(440).taper(Taper.UNIFORM).lifetime(12).sweep(5);
    private static final SlashFx RAY = SlashFx.line("slash/forge/sword_ray").width(.3f).lifetime(13).sweep(2);
    private static final SlashFx CROSS = SlashFx.line("slash/forge/sword_cross").fromCenter().lifetime(5).sweep(1);

    private static final ParticleFx STAR = ParticleFx.of("fx/forge/sword_star_0", "fx/forge/sword_star_1", "fx/forge/sword_star_0", "fx/forge/sword_star_1").size(.09f).endSize(.05f).sizeRandom(.35f)
            .lifetime(8, 6).friction(.84f).gravity(-.01f).glow();
    private static final ParticleFx LIGHT = ParticleFx.of("fx/forge/sword_light").size(.2f).endSize(.26f).sizeRandom(.3f).lifetime(12, 6).friction(.96f).glow();
    private static final ParticleFx FEATHER = ParticleFx.of("fx/forge/sword_feather_0").size(.13f).sizeRandom(.25f).lifetime(18, 8).friction(.9f).gravity(-.006f).spin(3).randomRotation().glow();
    private static final ParticleFx FEATHER_TOO = ParticleFx.of("fx/forge/sword_feather_1").size(.13f).sizeRandom(.25f).lifetime(18, 8).friction(.9f).gravity(-.006f).spin(-3).randomRotation().glow();

    /** Before the spin the light of the circle runs inward. */
    @Override public void gathers(Pen pen, int step) {
        if (pen.last()) pen.circle(pen.ink.lit(STAR, 0xE0), 5, 0, -180, 180, CIRCLE + .7, .1, -.14, .03, .01);
    }

    // =========================
    // Strokes
    // =========================

    @Override public void strokes(Pen pen, int step) {
        switch (step) {
            case 0 -> wing(pen, -165, 20, 0, 1);
            case 1 -> { wing(pen, 165, 22, 0, 1.05f); studs(pen, 150, 22, 0); }
            case 2 -> { wing(pen, -160, 60, -12, 1.25f); studs(pen, -150, 60, -12); }
            default -> spin(pen);
        }
    }

    private static void wing(Pen pen, float arc, float roll, float pitch, float big) {
        Ink ink = pen.ink;
        float share = .5f - pitch / Math.abs(arc);
        SlashFx wing = WING.arc(arc).width(WING.widthBlocks() * big).rotation(0, pitch, roll);
        if (ink.awake()) pen.cut(light(ink, wing, 0xE0), 1.15, share);
        pen.cut(ink.thin(lit(wing).lifetime(5), 0xB0), 1.15, share);
        pen.shed(ink.lit(STAR, 0xFF), 6, wing, 1.15, share, .04, .05, .015);
        pen.shed(ink.lit(FEATHER, 0xE0), 2, wing, 1.15, share, .02, .03, .03);
        pen.shed(ink.lit(FEATHER_TOO, 0xE0), 1, wing, 1.15, share, .02, .03, .03);
    }

    /** In full colour, bright toward its head. */
    private static SlashFx light(Ink ink, SlashFx fx, int alpha) { return fx.translucent().color(ink.of(alpha)).headColor(ink.bright(alpha)); }

    /** The same wing, only its edge and quills. */
    private static SlashFx lit(SlashFx wing) {
        return SlashFx.arc(WING_LIGHT).radius(wing.radiusBlocks()).width(wing.widthBlocks()).arc(wing.arcDegrees()).taper(wing.taperStyle()).sweep(wing.sweepTicks()).alignedWith(wing);
    }

    private static void studs(Pen pen, float arc, float roll, float pitch) {
        if (pen.ink.awake()) pen.cut(STUDS.arc(arc).rotation(0, pitch, roll).color(pen.ink.accent(0xFF)).headColor(pen.ink.bright(0xFF)), 1.15, .5f - pitch / Math.abs(arc));
    }

    private static void spin(Pen pen) {
        Ink ink = pen.ink;
        if (ink.awake()) for (int i = 0; i < 3; i++) {
            float from = SPIN_FROM + (SPIN_TO - SPIN_FROM) * i / 3, to = SPIN_FROM + (SPIN_TO - SPIN_FROM) * (i + 1) / 3;
            pen.cut(SPIN.radius(from).endRadius(to).rotation(-15 + 150 * i, 0, 0).delay(2 * i).color(ink.of(0xE0)).headColor(i < 2 ? ink.of(0xE0) : ink.bright(0xE0)), SPIN_UP, .6f);
        }
        pen.cut(ink.thin(SPIN_EDGE, 0xB0), SPIN_UP, .2f);
        pen.shed(ink.lit(STAR, 0xFF), 7, SPIN_EDGE, SPIN_UP, .2f, .07, .05, .02);
        pen.shed(ink.lit(FEATHER, 0xE0), 4, SPIN_EDGE, SPIN_UP, .2f, .03, .03, .03);
    }

    // =========================
    // Around the one who swings
    // =========================

    @Override public void around(Pen pen, int step) {
        Ink ink = pen.ink;
        for (int third = 0; third <= Math.min(step, 2); third++) {                                    // what is written already is still there, fainter
            boolean fresh = third == step || pen.last();
            SlashFx signs = SIGNS.rotation(third * 120, 0, 0).lifetime(pen.last() ? 20 : fresh ? 18 : 14).sweep(fresh ? 4 : 1);
            pen.ground(fresh ? signs.color(ink.bright(0xFF)).tailColor(ink.of(0xFF)) : signs.color(ink.of(0xC8)));
        }
        if (pen.last()) { closed(pen); return; }
        if (step > 0) mantle(pen, -1);
        if (step > 1) mantle(pen, 1);
        pen.circle(ink.lit(LIGHT, 0xC0), 4 + step, 2, step * 120 - 55, step * 120 + 55, CIRCLE, .25, 0, 0, .03);
        pen.circle(ink.lit(STAR, 0xFF), 3, 2, step * 120 - 55, step * 120 + 55, CIRCLE, .1, .01, 0, .05);
    }

    private static void mantle(Pen pen, int side) { pen.body(light(pen.ink, MANTLE.arc(side * 95).rotation(180 + side * 50, 0, side * 24), 0xC0), .95); }

    private static void closed(Pen pen) {
        Ink ink = pen.ink;
        pen.ground(OUTWARD.delay(1).color(ink.accent(0xE0)).headColor(ink.bright(0xE0)));
        for (int angle : new int[]{75, 145, 215, 285}) {
            double a = Math.toRadians(angle), x = Math.sin(a) * (CIRCLE + .25), z = Math.cos(a) * (CIRCLE + .25), high = z > 0 ? .8 : 2;
            pen.lineExtra(RAY.delay(2 + angle / 145).color(ink.of(0xF0)).core(ink.bright(0xC0)), pen.place(x, -.1, z), pen.place(x, high, z));
        }
        pen.circle(ink.lit(LIGHT, 0xD0), 8, 3, 50, 310, CIRCLE + .2, .3, .01, 0, .05);
        pen.circle(ink.lit(FEATHER_TOO, 0xE0), 5, 3, -180, 180, CIRCLE + .5, .15, .03, .02, .05);
    }

    // =========================
    // Where it lands
    // =========================

    @Override public void lands(Pen pen, int step, Hit hit) {
        Ink ink = pen.ink;
        float big = .34f + .05f * step;
        Vec3 at = hit.at().add(hit.back().scale(.08));
        pen.at(ink.thin(CROSS.radius(big * 1.2f).width(.17f).rotation(0, 0, 90), 0xFF), at);
        pen.at(ink.thin(CROSS.radius(big * .85f).width(.17f), 0xFF), at);
        pen.puff(ink.lit(STAR, 0xFF), 4 + step, 0, hit.at(), hit.back().add(0, .5, 0), 85, .08, .2);
    }
}
