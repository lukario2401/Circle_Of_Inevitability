package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.world.phys.Vec3;

/**
 * The grave. Each reap leaves a torn shroud hanging from a hard bright edge, long at both sides and short where it crosses the front, so that the one who swings
 * sees through. Mist crawls in round the feet while the blade is raised and is blown out by the blow; every reap drags more souls out of it. The third is the
 * harvest: the ground tears open along the blade's path and the dead stand up beside and behind.
 */
final class ScytheLook implements SwingLook {

    // the shroud and its edge are drawn on one layout: the same radius and width, and they lie on each other
    private static final SlashFx SHROUD = SlashFx.arc("slash/forge/scythe_shroud").radius(2.6f).width(1.1f).taper(Taper.UNIFORM).lifetime(13).sweep(4);
    private static final SlashFx EDGE = SlashFx.arc("slash/forge/scythe_edge").radius(2.6f).width(1.1f).taper(Taper.UNIFORM).lifetime(11).sweep(4);
    /** A second, darker cloth that comes after it. */
    private static final SlashFx PALL = SlashFx.arc("slash/forge/scythe_pall").radius(2.3f).width(1.1f).taper(Taper.UNIFORM).lifetime(15).sweep(4).delay(1);

    /** The hem of a black cloak on the ground, its rags outward. */
    private static final SlashFx MIRE = SlashFx.arc("slash/forge/scythe_mire").flat().taper(Taper.UNIFORM).width(.8f);
    /** The same about the legs, behind. */
    private static final SlashFx CLOAK = SlashFx.arc("slash/forge/scythe_mire").radius(.62f).width(.75f).taper(Taper.CRESCENT).lifetime(13).sweep(4).rotation(180, 12, 0);
    private static final SlashFx RIP = SlashFx.arc("slash/forge/scythe_rip").flat().taper(Taper.UNIFORM).radius(2.8f).width(1.2f).arc(-190).lifetime(20).sweep(4);
    private static final SlashFx GASH = SlashFx.line("slash/forge/scythe_gash").radius(.6f).width(.24f).lifetime(5).sweep(1);

    private static final ParticleFx SOUL = ParticleFx.of("fx/forge/scythe_soul_0", "fx/forge/scythe_soul_1", "fx/forge/scythe_soul_0", "fx/forge/scythe_soul_2", "fx/forge/scythe_soul_3", "fx/forge/scythe_soul_4")
            .size(.15f).endSize(.2f).sizeRandom(.25f).lifetime(18, 8).gravity(-.06f).friction(.88f).glow();
    private static final ParticleFx SHADE = ParticleFx.of("fx/forge/scythe_shade_0", "fx/forge/scythe_shade_1", "fx/forge/scythe_shade_2", "fx/forge/scythe_shade_3", "fx/forge/scythe_shade_3",
            "fx/forge/scythe_shade_4", "fx/forge/scythe_shade_5", "fx/forge/scythe_shade_6").size(.55f).sizeRandom(.12f).lifetime(20, 4).glow();
    private static final ParticleFx MIST = ParticleFx.of("fx/forge/scythe_mist_0", "fx/forge/scythe_mist_1", "fx/forge/scythe_mist_2").size(.2f).endSize(.34f).sizeRandom(.3f).lifetime(12, 8).friction(.86f);
    private static final ParticleFx ASH = ParticleFx.of("fx/forge/scythe_ash").size(.05f).endSize(.03f).sizeRandom(.5f).lifetime(14, 10).gravity(.05f).friction(.9f).spin(9).randomRotation();

    private static final float[] ARC = {-205, 205, -215}, ROLL = {14, 14, 40}, PITCH = {0, 0, -8}, SIZE = {1, 1.06f, 1.2f};
    private static final int[] SOULS = {4, 6, 7};

    @Override public void gathers(Pen pen, int step) {
        pen.ground(pen.ink.body(MIRE.radius(2.1f).endRadius(.7f).arc(430).sweep(5).lifetime(11).spin(4), 0xC8));
        pen.circle(pen.ink.in(MIST.lifetime(7, 3).endSize(.14f), 0xB0), 4 + step, 0, -180, 180, 1.5, .14, -.16, .06, 0);
    }

    @Override public void strokes(Pen pen, int step) {
        Ink ink = pen.ink;
        float share = .5f - PITCH[step] / Math.abs(ARC[step]);
        SlashFx shroud = reap(SHROUD, step);
        if (ink.awake()) {
            pen.cut(ink.body(reap(PALL, step), 0xD0), .9, share);
            if (step == 1) pen.cut(ink.on(reap(EDGE, step).radius(2.05f).delay(2), 0x90, 0), .85, share);        // the blade's own ghost, late
            pen.shed(ink.lit(SOUL, 0xF0), SOULS[step], shroud, 1, share, -.03, .07, .03);
        }
        pen.cut(ink.body(shroud, 0xF0), 1, share);
        pen.cut(ink.thin(reap(EDGE, step), 0xFF), 1, share);
        pen.shed(ink.dark(ASH, 0xE0), 4, shroud, 1, share, .02, .06, 0);
    }

    private static SlashFx reap(SlashFx fx, int step) {
        return fx.radius(fx.radiusBlocks() * SIZE[step]).width(fx.widthBlocks() * SIZE[step]).arc(ARC[step]).rotation(0, PITCH[step], ROLL[step]);
    }

    @Override public void around(Pen pen, int step) {
        Ink ink = pen.ink;
        if (!ink.awake()) return;
        pen.ground(ink.body(MIRE.radius(.7f).endRadius(1.8f + .2f * step).arc(470).sweep(5).lifetime(18).spin(-3).delay(pen.in), 0xE0));
        pen.circle(ink.in(MIST, 0xA0), 6, pen.in, 40, 320, .7, .15, .17, .04, .004);
        if (step > 0) pen.body(ink.body(CLOAK.arc(ARC[step] * 1.1f).delay(pen.in - 1), 0xE0), .55);
        if (!pen.last()) return;
        pen.ground(ink.body(RIP, 0xFF));
        for (int side = -1; side <= 1; side += 2)                                                    // a choir on either side; the way straight behind stays free for a camera there
            pen.circle(ink.lit(SHADE, 0xE0).endColor(ink.of(0x60)), 4, pen.in, 58 * side, 158 * side, 1.9, .54, 0, 0, 0);
    }

    @Override public void lands(Pen pen, int step, Hit hit) {
        Ink ink = pen.ink;
        Vec3 up = new Vec3(0, 1, 0);
        pen.at(ink.body(GASH.rotation(0, 0, ROLL[step]), 0xF0), hit.at());
        if (pen.last()) pen.atExtra(ink.body(GASH.radius(.45f).delay(1).rotation(0, 0, -50), 0xE0), hit.at());
        for (int side = -1; side <= 1; side += 2)
            pen.puff(ink.lit(SOUL, 0xFF), 1 + step / 2, 1, hit.at().add(hit.right().scale(.42 * side)), hit.right().scale(.3 * side).add(up), 50, .05, .1);
        pen.puff(ink.dark(ASH, 0xE0), 5, 0, hit.at(), hit.back().add(up.scale(.5)), 90, .08, .2);
    }
}
