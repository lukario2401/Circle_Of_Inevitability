package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx.Taper;
import net.minecraft.world.phys.Vec3;

/**
 * The rapier is an instrument for the stars. Each thrust is a needle with graduations on it that runs on where the blade points; where it stops, a compass rose
 * opens square to it inside thin rings, like an armillary sphere, and two small stars light up beside the target. The lunge turns two dials against each other and
 * joins the stars. Under the feet lies a chart of the night sky, a sector wider with each step and whole at the lunge; behind the shoulders stand pieces of an
 * astrolabe's rim. Everything is thin, open in the middle and still: lines and points, no wind.
 */
final class RapierLook implements SwingLook {
    /** The coloured body of the needle and, on the same layout, the light in it. */
    private static final SlashFx SHEATH = SlashFx.line("slash/forge/rapier_sheath").width(.34f).lifetime(7).sweep(1);
    private static final SlashFx CORE = SlashFx.line("slash/forge/rapier_core").width(.34f).lifetime(6).sweep(1);

    /** Pictures that lie square to the thrust, as wide as they are long. */
    private static SlashFx dial(String name, float radius) { return SlashFx.line("slash/forge/rapier_" + name).flat().radius(radius).width(radius * 2).lifetime(7).sweep(1); }
    private static final SlashFx[] ROSE = {dial("rose", .46f), dial("rose_low", .46f), dial("rose", .7f).spin(5)};
    private static final SlashFx SQUARE = dial("square", .88f).spin(-5);
    private static final SlashFx[] LIGHT = {dial("light", .42f).lifetime(4), dial("light_low", .42f).lifetime(4), dial("light", .5f).lifetime(5)};
    private static final SlashFx HOOP = SlashFx.arc("slash/forge/rapier_hoop").arc(360).width(.2f).taper(Taper.UNIFORM).lifetime(7).sweep(2);
    private static final SlashFx DOTS = SlashFx.line("slash/forge/rapier_dots").width(.14f).lifetime(10).sweep(2);

    private static final SlashFx[] CHART = {chart(0), chart(1), chart(2)};
    private static SlashFx chart(int step) { return SlashFx.line("slash/forge/rapier_chart_" + step).width(3 + .5f * step).lifetime(11 + 2 * step).sweep(2); }
    /** First behind the free shoulder, then behind the one with the blade. Their middle lies YAW from straight ahead and HIGH above level. */
    private static final float[] YAW = {-120, 124, 128}, HIGH = {38, 25, 24};
    private static final SlashFx[] ASTROLABE = {rim(0, 1.05f, 85, 66), rim(1, 1.1f, 110, -66), rim(2, 1.35f, 132, -66)};
    private static SlashFx rim(int step, float radius, float arc, float roll) {
        return SlashFx.arc("slash/forge/rapier_astrolabe").radius(radius).width(.34f).arc(arc).taper(Taper.UNIFORM).lifetime(10).sweep(3).rotation(YAW[step], -HIGH[step], roll);
    }
    private static final SlashFx ALIDADE = SlashFx.line("slash/forge/rapier_alidade").width(.26f).lifetime(9).sweep(2);
    private static final double CHEST = 1.15;

    private static final ParticleFx[] STARS = {ParticleFx.of("fx/forge/rapier_star_0").size(.15f).lifetime(10).glow(), ParticleFx.of("fx/forge/rapier_star_1").size(.15f).lifetime(10).glow()};
    private static final ParticleFx FLASH = ParticleFx.of("fx/forge/rapier_flash").size(.3f).endSize(.14f).lifetime(5).glow();
    private static final ParticleFx PRICK = ParticleFx.of("fx/forge/rapier_prick_1").size(.05f).endSize(.02f).sizeRandom(.4f).lifetime(8, 6).friction(.8f).glow();
    private static final ParticleFx DOT = ParticleFx.of("fx/forge/rapier_prick_0").size(.035f).endSize(.015f).sizeRandom(.4f).lifetime(7, 6).friction(.84f).glow();

    /** The thrusts: from the hand, so far to the side and up; the point stops FAR along the view and END above it: the throat, the belly, the heart. */
    private static final double[] SIDE = {.28, .12, .24}, UP = {1.52, 1.07, 1.28}, END = {0, -.35, -.13};
    private static final double FROM = .95, FAR = 2.12, INTO = .2;
    /** The same places on the one who is hit, from Hit.at, in parts of their height. */
    private static final double[] AIM = {.17, -.03, .1};
    /** The small stars beside the target, from the line of sight: right, up, ahead. Two for the first step, two for the second; the third joins them in this order. */
    private static final double[][] BESIDE = {{-.72, .36, 1.95}, {.66, .5, 2.3}, {.78, -.42, 2.0}, {-.6, -.62, 2.25}};

    // =========================
    // Strokes
    // =========================

    @Override public void strokes(Pen pen, int step) {
        Ink ink = pen.ink;
        Vec3 point = pen.tip(FAR, END[step]);
        if (ink.awake()) needle(pen, step, plain(SHEATH, ink.of(0xF0), ink.bright(0xF0)));
        needle(pen, step, ink.thin(CORE, 0xFF));
        Later.run(pen.sl, pen.in, () -> pen.glint(ink.lit(FLASH, 0xFF), point));
        if (!ink.awake()) return;
        figure(pen, step, point);
        pen.shedLine(ink.lit(PRICK, 0xFF), 7 + 2 * step, pen.place(SIDE[step], UP[step], FROM), point, .03, .01, 0);
        for (int i = 0; i < BESIDE.length; i++) if (pen.last() || i / 2 == step) star(pen, i);
        if (pen.last()) for (int i = 1; i < BESIDE.length; i++) pen.lineExtra(plain(DOTS.delay(pen.in + i - 1), ink.bright(0xFF), ink.bright(0xFF)), beside(pen, i - 1), beside(pen, i));
    }

    private static void needle(Pen pen, int step, SlashFx fx) { pen.thrust(pen.last() ? fx.width(.44f) : fx, SIDE[step], UP[step], FROM, FAR + INTO, END[step]); }

    /** What opens where the point stops. The rings are in the temper's colour. */
    private static void figure(Pen pen, int step, Vec3 at) {
        Ink ink = pen.ink;
        pen.at(plain(ROSE[step], ink.bright(0xFF), ink.bright(0xFF)), at);
        if (pen.last()) pen.atExtra(plain(SQUARE, ink.accent(0xFF), ink.bright(0xFF)), at);
        SlashFx hoop = plain(HOOP.radius(ROSE[step].radiusBlocks() * .95f), ink.accent(0xF0), ink.bright(0xF0));
        pen.hoopExtra(hoop.spin(step == 1 ? -6 : 6), at, step == 1 ? pen.way(-.8, .8, .9) : pen.way(1, .3, 1));
    }

    private static Vec3 beside(Pen pen, int i) { return pen.tip(BESIDE[i][2], BESIDE[i][1]).add(pen.right.scale(BESIDE[i][0])); }

    private static void star(Pen pen, int i) {
        ParticleFx star = STARS[i / 2].color(pen.ink.bright(0xFF)).endColor(pen.ink.accent(0x50));
        Later.run(pen.sl, pen.last() ? Math.max(0, pen.in - 1) : pen.in, () -> pen.glint(star, beside(pen, i)));
    }

    /** See-through, so that it has its colour in daylight too; another one at its head. */
    private static SlashFx plain(SlashFx fx, int colour, int head) { return fx.translucent().color(colour).headColor(head); }

    // =========================
    // Around the fencer
    // =========================

    @Override public void around(Pen pen, int step) {
        Ink ink = pen.ink;
        if (!ink.awake()) return;
        double half = CHART[step].widthBlocks() / 2;
        pen.groundLine(plain(CHART[step], ink.bright(0xF0), ink.bright(0xF0)).tailColor(ink.of(0xF0)), 0, -half, 0, half);
        pen.circle(ink.lit(PRICK, 0xFF), 5 + 2 * step, 1, -60 - 60 * step, 60 + 60 * step, half * .8, .1, 0, 0, .02);
        SlashFx rim = ASTROLABE[step];
        pen.body(plain(rim, ink.of(0xF0), ink.bright(0xF0)), CHEST);
        double turn = Math.toRadians(YAW[step]), high = Math.toRadians(HIGH[step] + 5), out = rim.radiusBlocks() * 1.3;
        pen.lineExtra(plain(ALIDADE, ink.bright(0xFF), ink.bright(0xFF)), pen.place(0, CHEST, 0),
                pen.place(Math.sin(turn) * Math.cos(high) * out, CHEST + Math.sin(high) * out, Math.cos(turn) * Math.cos(high) * out));
        pen.shed(ink.lit(PRICK, 0xFF), 4 + 2 * step, rim, CHEST, 1, .015, 0, .005);
        if (ink.shed() != null) pen.shed(ink.shed().fx(), ink.shed().count(), rim, CHEST, 1, .03, .02, ink.shed().up());              // (off the needle most would fly before the eyes)
    }

    // =========================
    // Where it lands
    // =========================

    @Override public void lands(Pen pen, int step, Hit hit) {
        Ink ink = pen.ink;
        Vec3 up = new Vec3(0, AIM[step] * hit.target().getBbHeight(), 0), at = hit.at().add(up), behind = hit.behind().add(up);
        pen.at(ink.thin(LIGHT[step], 0xFF), at.add(hit.back().scale(.06)));
        pen.puff(ink.lit(DOT, 0xFF), 7 + step, 0, at, hit.back(), 30, .1, .3);
        if (pen.last()) pen.lineExtra(plain(ALIDADE, ink.bright(0xFF), ink.bright(0xFF)), behind, behind.subtract(hit.back().scale(.8)));     // the point comes out behind
    }
}
