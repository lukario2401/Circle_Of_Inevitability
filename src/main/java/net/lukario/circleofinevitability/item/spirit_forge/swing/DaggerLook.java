package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.world.phys.Vec3;

/**
 * Claws in the dark. Every cut tears open a few uneven rips, black inside with a ragged rim of light; every stab is a barbed fang in a torn sheath of shadow. The
 * one who swings darts: left foot, right foot, a skid under each and the image of the heels left behind. The fifth is a huge X of claws over a pool of shadow
 * that snaps open under the feet. All of it small, fast and close. Pictures: tools/model_gen/spirit_forge/swing_fx/dagger.py.
 */
final class DaggerLook implements SwingLook {

    private static final SlashFx CLAWS = SlashFx.arc("slash/forge/dagger_claws").radius(1.5f).width(.92f).lifetime(7).sweep(2);
    private static final SlashFx CLAWS_LIT = SlashFx.arc("slash/forge/dagger_claws_lit").radius(1.5f).width(.92f).lifetime(5).sweep(2);
    private static final SlashFx TWO = SlashFx.arc("slash/forge/dagger_claws_two").radius(1.5f).width(.84f).lifetime(7).sweep(2);
    private static final SlashFx TWO_LIT = SlashFx.arc("slash/forge/dagger_claws_two_lit").radius(1.5f).width(.84f).lifetime(5).sweep(2);

    private static final SlashFx FANG = SlashFx.line("slash/forge/dagger_fang").width(.5f).lifetime(5).sweep(1);
    private static final SlashFx FANG_LIT = SlashFx.line("slash/forge/dagger_fang_lit").width(.5f).lifetime(4).sweep(1);
    private static final SlashFx RAGS = SlashFx.line("slash/forge/dagger_rags").width(.8f).lifetime(8).sweep(1);

    private static final SlashFx RIP = SlashFx.line("slash/forge/dagger_rip").lifetime(7).sweep(1);

    private static final SlashFx SKID = SlashFx.line("slash/forge/dagger_skid").lifetime(12).sweep(2);
    private static final SlashFx STREAK = SlashFx.line("slash/forge/dagger_streak").width(.3f).taper(Taper.COMET).lifetime(7).sweep(2);
    private static final SlashFx HEEL = SlashFx.arc("slash/forge/dagger_heel").translucent().lifetime(8).sweep(2);
    private static final SlashFx POOL = SlashFx.arc("slash/forge/dagger_pool").translucent().flat().radius(.64f).width(1.2f).arc(384).taper(Taper.UNIFORM).fromCenter().delay(1).lifetime(15).sweep(2);
    private static final SlashFx POOL_LIT = SlashFx.arc("slash/forge/dagger_pool_lit").flat().radius(.65f).width(1.2f).arc(384).taper(Taper.UNIFORM).fromCenter().delay(1).lifetime(8).sweep(2);

    private static final ParticleFx[] SHREDS = {shred(0, 14), shred(1, -14), shred(2, 14), shred(3, -14)};
    private static final ParticleFx WISP = ParticleFx.of("fx/forge/dagger_wisp_0", "fx/forge/dagger_wisp_1", "fx/forge/dagger_wisp_2").size(.1f).endSize(.18f).sizeRandom(.4f).lifetime(9, 5)
            .gravity(-.02f).friction(.88f).randomRotation();
    private static final ParticleFx SLIVER = ParticleFx.of("fx/forge/dagger_sliver").size(.1f).endSize(.03f).sizeRandom(.4f).lifetime(5, 3).friction(.8f).randomRotation().glow();

    private static ParticleFx shred(int picture, float spin) {
        return ParticleFx.of("fx/forge/dagger_shred_" + picture).size(.085f).endSize(.04f).sizeRandom(.5f).lifetime(8, 6).gravity(.25f).friction(.86f).spin(spin).randomRotation();
    }

    // =========================
    // Strokes
    // =========================

    @Override public void strokes(Pen pen, int step) {
        switch (step) {
            case 0 -> stab(pen, .34, 1.3, 1.9, 0, 1);
            case 1 -> claws(pen, CLAWS, CLAWS_LIT, -112, 28, 1);
            case 2 -> claws(pen, TWO, TWO_LIT, 118, 24, 1);
            case 3 -> {
                stab(pen, .34, .85, 1.95, -.2, 1.15f);
                if (pen.ink.awake()) stab(pen, .1, .7, 1.6, -.45, .7f);
            }
            default -> {
                claws(pen, CLAWS, CLAWS_LIT, -118, 50, 1.3f);
                claws(pen, CLAWS, CLAWS_LIT, 118, -50, 1.3f);
            }
        }
    }

    private static void claws(Pen pen, SlashFx rips, SlashFx lit, float arc, float roll, float big) {
        Ink ink = pen.ink;
        SlashFx cut = rips.arc(arc).width(rips.widthBlocks() * big).rotation(0, 0, roll);
        if (ink.awake()) pen.cut(ink.body(cut, 0xF0), 1.2, .5f);
        pen.cut(ink.thin(lit.arc(arc).width(cut.widthBlocks()).rotation(0, 0, roll), 0xB0), 1.2, .5f);
        for (ParticleFx shred : SHREDS) pen.shed(ink.in(shred, 0xFF), 1, cut, 1.2, .5f, .05, .1, .01);
        pen.shed(ink.lit(SLIVER, 0xFF), 3, cut, 1.2, .5f, .05, .14, 0);
    }

    /** 'big' 1 or more: the blade's own; less: one that only goes with it. */
    private static void stab(Pen pen, double side, double up, double to, double end, float big) {
        Ink ink = pen.ink;
        if (ink.awake()) {
            pen.thrust(ink.dark(RAGS.width(.8f * big), 0xE0), side, up, .55, to - .15, end);
            pen.thrust(ink.body(FANG.width(.5f * big), 0xFF), side, up, .75, to + .1, end);
        }
        if (big < 1) return;
        Vec3 tip = pen.thrust(ink.thin(FANG_LIT.width(.5f * big), 0xC0), side, up, .75, to + .1, end), hand = pen.place(side, up, .7);
        pen.shedLine(ink.in(SHREDS[pen.random.nextInt(4)], 0xFF), 4, hand, tip, .07, .05, .01);
        pen.shedLine(ink.lit(SLIVER, 0xFF), 3, hand, tip, .03, .12, 0);
    }

    // =========================
    // Around the one who swings
    // =========================

    @Override public void around(Pen pen, int step) {
        if (pen.last()) { pool(pen); return; }
        int foot = step % 2 == 0 ? -1 : 1;                                                            // left, right, left, right
        float more = 1 + .35f * pen.build();
        Ink ink = pen.ink;
        pen.groundLine(ink.body(SKID.width(.44f * more), 0xE0), foot * .5, -1.05 * more, foot * .24, .42);
        pen.lineExtra(ink.dark(STREAK, 0xD0), pen.place(foot * .62, .42, -1.3 * more), pen.place(foot * .42, .34, .15));
        heel(pen, .62f * more, .16f, foot * -120, 180 + foot * 20);
        pen.puff(ink.dark(WISP, 0xD0), 4, 1, pen.place(foot * .4, .12, -.5), pen.way(foot * .5, .5, -1), 50, .03, .1);
        pen.puff(ink.in(SHREDS[step], 0xFF), 3, 1, pen.place(foot * .35, .08, -.3), pen.way(foot * .6, .8, -1), 60, .06, .16);
    }

    private static void heel(Pen pen, float radius, float width, float arc, float yaw) {
        pen.body(HEEL.radius(radius).width(width).arc(arc).rotation(yaw, 0, 0).color(pen.ink.accent(0xD0)).tailColor(pen.ink.deep(0x40)), .12);
    }

    private static void pool(Pen pen) {
        Ink ink = pen.ink;
        pen.ground(POOL.color(ink.of(0xF0)));
        pen.ground(POOL_LIT.color(ink.accent(0xFF)));
        for (int foot = -1; foot <= 1; foot += 2) {
            pen.groundLine(ink.body(SKID.width(.46f), 0xF0), foot * .95, -1.5, foot * .3, .5);
            heel(pen, .95f, .24f, foot * -110, 180 + foot * 55);
        }
        for (int i = 0; i < 4; i++) pen.circle(ink.in(SHREDS[i].size(.105f), 0xFF), 3, 1, -180, 180, .7, .1, .1, .03, .12);
        pen.circle(ink.dark(WISP, 0xE0), 6, 1, -180, 180, .9, .1, .05, .04, .03);
    }

    // =========================
    // Where it lands
    // =========================

    @Override public void lands(Pen pen, int step, Hit hit) {
        boolean last = pen.last(), stab = step == 0 || step == 3;
        float roll = stab || last ? 48 : 30, half = last ? .88f : stab ? .4f : .52f;
        rip(pen, hit, half, roll);
        rip(pen, hit, stab || last ? half : half * .8f, -roll - (stab || last ? 0 : 20));
        pen.puff(pen.ink.in(SHREDS[step % 4], 0xFF), last ? 7 : 3, 0, hit.at(), hit.back().add(0, .4, 0), 80, .06, .2);
        pen.puff(pen.ink.lit(SLIVER, 0xFF), last ? 4 : 2, 0, hit.at(), hit.back(), 85, .16, .3);
    }

    /** One short rip across who was hit, 'half' as long to either side. */
    private static void rip(Pen pen, Hit hit, float half, float roll) {
        pen.at(pen.ink.body(RIP.radius(half).width(.12f + half * .26f).rotation(0, 0, roll), 0xF0), hit.at().add(hit.back().scale(.06)));
    }
}
