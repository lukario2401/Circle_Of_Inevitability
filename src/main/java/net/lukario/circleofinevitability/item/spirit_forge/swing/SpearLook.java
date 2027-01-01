package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.world.phys.Vec3;

/**
 * The gale. A jab is a lance of wind that pushes a bow wave before it, with arrowheads racing along the shaft and a screw turning round it that widens
 * toward the point: from the side a drill, for the one who thrusts rings round the crosshair, open in the middle. Dust flies back from the rear foot and
 * the ground is pressed into a wedge that points ahead, longer with each jab. The last step is a wall of wind with waves breaking on it, and a gust over the ground.
 */
final class SpearLook implements SwingLook {

    private static final SlashFx LANCE = SlashFx.line("slash/forge/spear_lance").width(1.15f).lifetime(5).sweep(2);
    /** They run: what is drawn first is gone first. */
    private static final SlashFx ARROWS = SlashFx.line("slash/forge/spear_chevrons").width(.9f).lifetime(4).sweep(2);
    /** The turns of the screw, each a third of a turn on from the one before it. They all spin the same way. */
    private static final SlashFx[] SCREW = {turn(0), turn(1), turn(2)};
    private static SlashFx turn(int third) {
        return SlashFx.arc("slash/forge/spear_screw_" + third).translucent().arc(360).width(.3f).taper(Taper.UNIFORM).lifetime(7).sweep(1).spin(55);
    }
    private static final SlashFx SHOCK = SlashFx.arc("slash/forge/spear_ring").arc(360).width(.3f).taper(Taper.UNIFORM).lifetime(6).sweep(1);
    private static final SlashFx WEDGE = SlashFx.line("slash/forge/spear_wedge").width(1.5f).lifetime(13).sweep(3);

    private static final SlashFx GALE = SlashFx.arc("slash/forge/spear_gale").radius(3.05f).width(1.5f).arc(-185).taper(Taper.UNIFORM).lifetime(10).sweep(4).rotation(0, 0, 10);
    /** On the same layout: its bright outer edge. */
    private static final SlashFx RIM = SlashFx.arc("slash/forge/spear_rim").translucent().radius(3.05f).width(1.5f).arc(-185).taper(Taper.UNIFORM).lifetime(11).sweep(4).rotation(0, 0, 10);
    /** The second half of the gale's way, in the same tilted plane, a little further out. It breaks when the blade is past the front. */
    private static final SlashFx CREST = SlashFx.arc("slash/forge/spear_crest").translucent().radius(3.75f).width(1.15f).arc(-84).taper(Taper.UNIFORM).lifetime(13).sweep(2).rotation(-48, 7, 7);

    /** Runs out over the ground from the feet. */
    private static final SlashFx GUST = SlashFx.arc("slash/forge/spear_gust").translucent().flat().radius(1f).endRadius(2.9f).arc(-430).width(.9f).taper(Taper.UNIFORM).lifetime(15).sweep(5);

    private static final ParticleFx DUST = ParticleFx.of("fx/forge/spear_dust_0", "fx/forge/spear_dust_1", "fx/forge/spear_dust_2").size(.14f).endSize(.27f).sizeRandom(.35f).lifetime(9, 6).friction(.84f).randomRotation();
    private static final ParticleFx SWIRL = ParticleFx.of("fx/forge/spear_swirl_0", "fx/forge/spear_swirl_1").size(.13f).endSize(.07f).sizeRandom(.3f).lifetime(8, 5).friction(.88f).spin(24).randomRotation().glow();
    private static final ParticleFx GRIT = ParticleFx.of("fx/forge/spear_grit").size(.05f).endSize(.03f).sizeRandom(.5f).lifetime(10, 8).gravity(.5f).friction(.92f).spin(20).randomRotation();
    private static final ParticleFx GRASS = ParticleFx.of("fx/forge/spear_grass_0", "fx/forge/spear_grass_1", "fx/forge/spear_grass_0", "fx/forge/spear_grass_1").size(.07f).sizeRandom(.4f).lifetime(14, 8).gravity(.12f).friction(.9f).spin(26).randomRotation();

    private static final double[] UP = {1.05, 1.3, .85}, END = {0, .1, -.25}, TO = {3.5, 3.6, 3.9};
    private static final int TURNS = 4;

    @Override public void strokes(Pen pen, int step) {
        Ink ink = pen.ink;
        if (pen.last()) {
            pen.cut(wind(ink, GALE, 0xFF), .98, .5f);
            pen.cut(ink.thin(RIM, 0xFF), .98, .5f);
            if (ink.awake()) {
                pen.cut(ink.thin(CREST, 0xFF).tailColor(ink.bright(0xC0)), .98, 0);
                pen.cut(wind(ink, GALE.radius(2.45f).width(1.2f).rotation(0, 0, 4).delay(1), 0xA0), .62, .5f);      // a lower wall behind the first
            }
            pen.shed(ink.in(GRIT, 0xFF), 8, GALE, 1, .5f, .08, .24, .05);
            pen.shed(ink.lit(SWIRL, 0xFF), 5, GALE, 1, .5f, .04, .12, .02);
            pen.shed(ink.in(GRASS, 0xFF), 5, GALE, .7, .5f, .04, .2, .05);
            return;
        }
        Vec3 hand = pen.place(.36, UP[step], .9), tip = pen.thrust(wind(ink, LANCE, 0xFF), .36, UP[step], .9, TO[step], END[step]);
        pen.lineExtra(ink.thin(ARROWS, 0xFF), hand, tip);
        if (step > 0) pen.lineExtra(ink.on(ARROWS.delay(2), 0xC0, 0), hand, tip);                     // and a second flight of them
        pen.shedLine(ink.lit(SWIRL, 0xFF), 3, hand, tip, .07, .12, 0);
        Vec3 near = pen.tip(1.5, END[step] * .5 - .2), way = tip.subtract(near);          // (close to the line of sight: rings round the crosshair)
        for (int i = 0; i < TURNS; i++) {
            float part = (i + .3f) / (TURNS - .5f);
            SlashFx turn = step == 1 ? SCREW[i % 3].mirrored() : SCREW[i % 3];                       // the second jab winds the other way
            pen.hoopExtra(ink.thin(turn.radius(.26f + (.36f + .07f * step) * part).delay(i / 2), 0xFF), near.add(way.scale(part)), way.add(0, .45, 0));
        }
    }

    /** In full colour, pale where it began: air, not shadow. */
    private static SlashFx wind(Ink ink, SlashFx fx, int alpha) { return fx.translucent().color(ink.of(alpha)).tailColor(ink.bright(alpha / 2)).headColor(ink.bright(alpha)); }

    @Override public void around(Pen pen, int step) {
        Ink ink = pen.ink;
        if (pen.last()) {
            pen.ground(ink.thin(GUST.delay(1), 0xD0));
            pen.circle(ink.lit(DUST.size(.2f).endSize(.34f), 0xC0), 10, pen.in, -180, 180, .9, .12, .2, -.1, .012);
            return;
        }
        if (step == 2)                                                                              // the gale winds round the hips
            pen.body(ink.thin(SCREW[0].radius(.62f).width(.26f).spin(-40).lifetime(9).rotation(0, 14, 0).delay(pen.in - 1), 0xE0), .75);
        pen.groundLine(ink.thin(WEDGE.translucent(), 0xC0), 0, -.2, 0, 2.1 + .6 * step);
        Vec3 heel = pen.place(.24, .1, -.35);                                                       // the rear foot pushes off
        pen.puff(ink.lit(DUST, 0xD0), 7 + step, pen.in - 1, heel, pen.way(.15, .3, -1), 60, .08, .28);
        pen.puff(ink.in(GRIT, 0xFF), 4 + step, pen.in - 1, heel, pen.way(.1, .7, -1), 50, .12, .3);
        pen.puff(ink.in(GRASS, 0xFF), 2 + step, pen.in - 1, heel, pen.way(.1, .8, -.7), 80, .1, .22);
    }

    @Override public void lands(Pen pen, int step, Hit hit) {
        Ink ink = pen.ink;
        Vec3 through = hit.back().scale(-1);
        if (pen.last()) {
            pen.puff(ink.lit(DUST, 0xD0), 4, 0, hit.at(), hit.right().scale(-1).add(hit.back().scale(.3)), 60, .1, .25);
            pen.puff(ink.lit(SWIRL, 0xFF), 4, 0, hit.at(), hit.right().scale(-1), 70, .1, .26);
            return;
        }
        pen.hoop(ink.thin(SHOCK.translucent().radius(.42f + .06f * step), 0xF0), hit.at().add(hit.back().scale(.1)), hit.back());
        pen.puff(ink.lit(DUST, 0xD0), 4, 1, hit.behind(), through, 50, .12, .3);                    // it comes out behind
        pen.puff(ink.lit(SWIRL, 0xFF), 2, 1, hit.behind(), through, 70, .12, .3);
        pen.puff(ink.in(GRIT, 0xFF), 4, 0, hit.at(), hit.back().add(0, .4, 0), 110, .1, .2);
    }
}
