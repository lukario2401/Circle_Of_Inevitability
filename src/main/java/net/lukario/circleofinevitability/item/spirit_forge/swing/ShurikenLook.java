package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;

/** A throw: a thin streak off the hand, a few sparks, and a small cross where a shuriken bites. Quiet, since three come quickly. */
final class ShurikenLook implements SwingLook {

    private static final SlashFx FLICK = SlashFx.line("slash/forge/dagger_fang_lit").width(.22f).lifetime(4).sweep(1);
    private static final SlashFx BITE = SlashFx.line("slash/forge/dagger_rip").lifetime(6).sweep(1);
    private static final ParticleFx SPARK = ParticleFx.of("fx/forge/dagger_sliver").size(.08f).endSize(.02f).sizeRandom(.4f).lifetime(5, 3).friction(.8f).randomRotation().glow();

    @Override public void strokes(Pen pen, int step) {
        pen.thrust(pen.ink.thin(FLICK, 0xB0), .3, 1.15, .6, 1.5, 0);
    }

    @Override public void around(Pen pen, int step) {
        if (pen.ink.awake()) pen.puff(pen.ink.lit(SPARK, 0xFF), 2, 0, pen.place(.3, 1.15, .9), pen.way(0, 0, 1), 40, .04, .1);
    }

    @Override public void lands(Pen pen, int step, Hit hit) {
        for (float roll : new float[]{45, -45}) pen.at(pen.ink.body(BITE.radius(.35f).width(.16f).rotation(0, 0, roll), 0xF0), hit.at().add(hit.back().scale(.06)));
        pen.puff(pen.ink.lit(SPARK, 0xFF), 3, 0, hit.at(), hit.back(), 70, .08, .2);
    }
}
