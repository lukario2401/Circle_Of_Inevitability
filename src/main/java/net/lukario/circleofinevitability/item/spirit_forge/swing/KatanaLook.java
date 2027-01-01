package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;

/**
 * The katana paints, on still water. Every cut is one stroke of a loaded brush: a blot where it begins, thin where it passes the front, split into dry bristles
 * at its end, with a razor line on its cutting edge; a hairline stays when the ink is gone. Under the feet ripples run out as on a pond, one more with every
 * step; the last cut, straight down, parts them and lets petals rain beside and behind.
 */
final class KatanaLook implements SwingLook {
    /** The three layers of a stroke have the same shape, so that the edge lies on the ink from everywhere. */
    private static final SlashFx STROKE = SlashFx.arc("slash/forge/katana_edge").taper(Taper.UNIFORM).radius(2.35f).width(.72f).lifetime(7).sweep(2);
    private static final double UP = 1.25;

    private static final SlashFx RIPPLE = SlashFx.arc("slash/forge/katana_ripple").flat().taper(Taper.UNIFORM).arc(360).width(.16f).sweep(1);
    private static final SlashFx WAVES = SlashFx.line("slash/forge/katana_curl").lifetime(13).sweep(4);
    private static final SlashFx SPLIT = SlashFx.line("slash/forge/katana_split").width(.16f).lifetime(14).sweep(2);
    private static final SlashFx MARK = SlashFx.line("slash/forge/katana_cut").width(.13f).lifetime(5).sweep(1);

    /** Turns over while it falls: face, side, edge, back and round again. */
    private static final ParticleFx PETAL = ParticleFx.of("fx/forge/katana_petal_0", "fx/forge/katana_petal_1", "fx/forge/katana_petal_2", "fx/forge/katana_petal_3", "fx/forge/katana_petal_2", "fx/forge/katana_petal_1")
            .size(.065f).sizeRandom(.35f).lifetime(20, 12).gravity(.09f).friction(.95f).spin(4).randomRotation();
    private static final ParticleFx DROP = ParticleFx.of("fx/forge/katana_drop_0", "fx/forge/katana_drop_1").size(.045f).endSize(.025f).sizeRandom(.6f).lifetime(8, 5).gravity(.9f).friction(.94f).randomRotation();

    /** Falling and overhead cuts are pushed back along their circle (a rising one on), so that the blot and the dry bristles are in the air and not under the ground. */
    @Override public void strokes(Pen pen, int step) {
        switch (step) {
            case 0 -> stroke(pen, "katana_draw", STROKE.arc(215).radius(2.7f).width(.4f).rotation(0, 0, 12), .5f);
            case 1 -> stroke(pen, "katana_brush_fall", STROKE.arc(-165).rotation(16, -19.5f, 49), .65f);
            case 2 -> stroke(pen, "katana_brush_rise", STROKE.arc(165).rotation(16, -15.5f, 44), .37f);
            default -> stroke(pen, "katana_brush_great", STROKE.arc(-150).radius(2.5f).width(.95f).rotation(6, -33.5f, 79), .73f);
        }
    }

    /** 'share' of its way is done when it passes the front. */
    private static void stroke(Pen pen, String brush, SlashFx shape, float share) {
        Ink ink = pen.ink;
        if (!ink.awake()) {                                                                            // a plain blade does not paint
            pen.cut(ink.body(picture(shape, "katana_draw").width(.4f), 0xF0), UP, share);
            return;
        }
        pen.cut(picture(shape, brush).translucent().color(ink.of(0xF8)).headColor(ink.bright(0xF8)), UP, share);
        pen.cut(ink.thin(shape.lifetime(6), 0xFF), UP, share);
        pen.cut(picture(shape, "katana_hair").translucent().lifetime(pen.last() ? 20 : 17).color(ink.bright(0xC0)), UP, share);
        pen.shed(ink.dark(DROP, 0xFF), 4 + 2 * pen.step, shape, UP, share, .04, .22, .02);
        pen.shed(petal(ink), 3 + pen.step, shape, UP, share, .05, .07, .03);
    }

    /** The same shape with another picture. */
    private static SlashFx picture(SlashFx shape, String name) {
        return SlashFx.arc("slash/forge/" + name).taper(Taper.UNIFORM).arc(shape.arcDegrees()).radius(shape.radiusBlocks()).width(shape.widthBlocks()).rotation(shape.yaw(), shape.pitch(), shape.roll())
                .lifetime(shape.lifetimeTicks()).sweep(shape.sweepTicks());
    }

    private static ParticleFx petal(Ink ink) { return PETAL.color(ink.bright(0xFF)).endColor(ink.accent(0x70)); }

    @Override public void around(Pen pen, int step) {
        Ink ink = pen.ink;
        if (!ink.awake()) return;
        if (pen.last()) {
            for (int side = -1; side <= 1; side += 2)
                for (int i = 0; i < 2; i++) pen.ground(water(ink, RIPPLE.arc(150).radius(.75f + .55f * i).rotation(90 * side, 0, 0), 2 + 2 * i, 14), (.3 + .12 * i) * side, .2);
            pen.groundLine(SPLIT.translucent().color(ink.bright(0xFF)).delay(pen.in), 0, -.5, 0, 2.5);
            for (int n = pen.few(12); n > 0; n--) {                                                    // the rain: beside and behind, never before the eyes
                double a = Math.toRadians(70 + 220 * pen.random.nextDouble()), r = .7 + .8 * pen.random.nextDouble();
                pen.mote(petal(ink), pen.in + pen.random.nextInt(5), r * Math.sin(a), 1.6 + .9 * pen.random.nextDouble(), r * Math.cos(a), .01, -.03, .01);
            }
        } else for (int i = 0; i <= step; i++) pen.ground(water(ink, RIPPLE.radius(.5f + .45f * i), 2 * i, 11), .1, .25);
        if (step == 0) return;
        float wide = .55f + .15f * step;                                                               // like the water before a bow: from the front foot back on both sides
        for (int side = -1; side <= 1; side += 2)
            pen.lineExtra(WAVES.width(.24f + .03f * step).translucent().color(ink.bright(0xE0)).tailColor(ink.of(0xE0)), pen.place(.12 * side, .1, .55), pen.place(wide * side, .1, -.7));
    }

    private static SlashFx water(Ink ink, SlashFx ripple, int delay, int life) { return ripple.translucent().color(ink.bright(0xE0)).tailColor(ink.of(0xC0)).headColor(ink.of(0xC0)).lifetime(life).delay(delay); }

    @Override public void lands(Pen pen, int step, Hit hit) {
        float roll = new float[]{12, 232, 46, 261}[step], half = .36f + .03f * step;                       // (from the side the blade comes from)
        double up = new double[]{.2, -.5, .8, -1}[step];
        pen.at(MARK.translucent().color(pen.ink.of(0xFF)).radius(half).rotation(0, 0, roll), hit.at());
        pen.puff(pen.ink.dark(DROP, 0xFF), 3, 0, hit.at(), pen.way(step % 2 == 0 ? 1 : -1, up, -.3), 30, .12, .28);
        if (!pen.ink.awake()) return;
        pen.at(pen.ink.thin(MARK.width(.04f).lifetime(4).radius(half).rotation(0, 0, roll), 0xFF), hit.at());
        pen.puff(petal(pen.ink), 3 + step, 1, hit.at(), hit.back().add(0, .6, 0), 80, .07, .2);
    }
}
