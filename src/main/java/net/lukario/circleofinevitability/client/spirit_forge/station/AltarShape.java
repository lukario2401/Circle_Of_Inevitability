package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * The awakening: the blade lies along the altar, five runes hover over it, each with its own sign and colour. A rune that is lit flares and
 * sends a beam down into the blade; the light of the runes that are done stays in it. A wrong one leaves a crack of dark red light. Along the
 * front edge a small light for each rune of the row. Plain Java, no game classes.
 */
public final class AltarShape {
    private AltarShape() {}

    public static final int RUNES = ForgeTuning.RUNES;

    // ---- where things lie (blocks)

    /** The altar's top, and the middle of the blade over it. */
    public static final float TOP = 13 / 16f, BLADE_Y = TOP + .095f, BLADE_Z = .5f;
    /** It lies a little toward the smith. */
    private static final float TIPPED = 15;
    private static final float BLADE_LONG = 13.4f / 16, BLADE_WIDE = .42f, CELL_MOST = 13.4f / 16 / 12;
    /** The hilt waits beside the blade's end, on the smith's right; what is finished floats here. */
    public static final float HILT_X = 2.6f / 16, HILT_Z = 3.6f / 16, FINISHED_Y = TOP + .34f;
    private static final float ROW_Z = 1.5f / 16, ROW_Y = TOP + .006f, ROW_STEP = .076f, ROW_DOT = .056f;

    // ---- the runes

    private static final float RUNE = .20f, BOB = .010f, SWELLS = .16f, FLARES = .42f;
    /** How long a rune goes on shining after it was lit, in ticks. */
    public static final float FLARE = 9;
    private static final int[] COLOURS = {0xFFC94A, 0x55E8C4, 0x6BB2FF, 0xC987FF, 0xFF8A68};
    private static final float DIM = .46f;

    // ---- what goes wrong

    private static final int WRONG = 0xC01018, WRONG_DEEP = 0x3A0508;
    /** Where along the blade each crack goes, how it is turned, in the order they come. */
    private static final float[] CRACK_AT = {.58f, .30f, .80f, .45f, .16f}, CRACK_TURN = {24, -31, 40, -18, 33};
    private static final int ROW_WAITS = 0x8E97A6;

    public static final class In {
        public boolean billet, finished;
        /** Is there a hilt too, so that the runes wait for the smith? 0 gone .. 1 all there. */
        public float runes;
        /** x, y, z of the middle of each rune. */
        public float[] at = {};
        /** Ticks since each rune was last lit. */
        public final float[] litAge = {1000, 1000, 1000, 1000, 1000};
        /** The rune the viewer points at, or -1. */
        public int aimed = -1;
        /** The altar plays the row: the smith has to wait and look. */
        public boolean showing;
        public int done, row, wrong;
        /** 0..1, how much of the blade is full of light: that of all the runes that were ever done. */
        public float light;
        /** Ticks since the weapon was finished. */
        public float finishedAge = 1000;
        public Blade blade;
        public float heat;
        public int metal;
        public int vein = 0x9FD8FF;
        public float time;
    }

    public static void draw(ForgePen pen, In in) {
        if (in.billet && !in.finished) blade(pen, in);
        if (in.finished) finished(pen, in);
        if (in.runes > .01f && in.at.length >= RUNES * 3) {
            for (int i = 0; i < RUNES; i++) rune(pen, in, i);
        }
        if (in.runes > .5f && in.row > 0 && !in.finished) row(pen, in);
    }

    /** How strongly a rune shines, 0..1. */
    static float flare(In in, int rune) {
        float t = in.litAge[rune] / FLARE;
        return t >= 1 || t < 0 ? 0 : LiveMesh.smooth(0, .10f, t) * (1 - t * t * .85f) * LiveMesh.smooth(1, .7f, t);
    }

    private static void blade(ForgePen pen, In in) {
        Blade blade = in.blade == null ? Blade.PLAIN : in.blade;
        float cell = blade.fit(BLADE_LONG, BLADE_WIDE, CELL_MOST), length = blade.columns * cell, x = .5f - length / 2, half = blade.halfThickness(cell);
        float beat = .5f + .5f * LiveMesh.sin(in.time * .10f), flare = 0;
        for (int i = 0; i < RUNES; i++) flare = Math.max(flare, flare(in, i));
        float bob = .006f * LiveMesh.sin(in.time * .07f) * in.runes;
        pen.push().move(x, BLADE_Y + bob, BLADE_Z).turnX(-TIPPED);
        blade.draw(pen, cell, in.metal, in.heat, in.heat, 0);
        // the light of the runes that are done, and a faint one that waits
        blade.vein(pen, cell, in.vein, (.10f + .08f * beat) * in.runes, 1);
        blade.vein(pen, cell, in.vein, .62f + .18f * beat + .2f * flare, in.light);
        for (int i = 0; i < Math.min(in.wrong, CRACK_AT.length); i++) crack(pen, in, blade, cell, half, i);
        pen.pop();
        if (in.light > .01f) {
            float lx = x + length * in.light / 2, wide = length * in.light;
            pen.glow.disc(lx, BLADE_Y, BLADE_Z, -.05f, wide + .34f, .42f, ForgePen.GLOW.u0(), ForgePen.GLOW.v0(), ForgePen.GLOW.u1(), ForgePen.GLOW.v1(), ForgePen.clear(in.vein, .20f + .10f * beat + .2f * flare));
            pen.sparks(lx, BLADE_Y + half, BLADE_Z, wide * .45f, .03f, in.time, 8, .25f + .6f * in.light, LiveMesh.mix(in.vein, 0xFFFFFF, .3f));
        }
    }

    private static void crack(ForgePen pen, In in, Blade blade, float cell, float half, int i) {
        float x = blade.columns * cell * CRACK_AT[i], z = blade.back(CRACK_AT[i], cell), y = half + .004f + i * .0006f, l = cell * 2.5f, w = cell * .62f;
        float beat = .72f + .28f * LiveMesh.sin(in.time * .16f + i * 2);
        pen.push().move(x, 0, z).turnY(90 + CRACK_TURN[i]);
        ForgePen.Spot s = ForgePen.CRACKS[i % ForgePen.CRACKS.length];
        for (int k = -1; k <= 1; k += 2) ForgePen.plate(pen.soft, s, ForgePen.clear(WRONG_DEEP, .95f), -l + k * .004f, -w + k * .004f, l + k * .004f, w + k * .004f, y);
        ForgePen.plate(pen.glow, s, ForgePen.clear(WRONG, .9f), -l, -w, l, w, y + .002f);
        ForgePen.plate(pen.glow, s, ForgePen.clear(0xFF4A2A, .55f * beat), -l, -w, l, w, y + .003f);
        ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(WRONG, .75f * beat), -l * 1.15f, -w * 3.4f, l * 1.15f, w * 3.4f, y + .004f);
        pen.pop();
    }

    private static void rune(ForgePen pen, In in, int i) {
        float flare = flare(in, i), wait = in.showing ? .8f : 1, grown = LiveMesh.smooth(i * .13f, i * .13f + .48f, in.runes);
        if (grown <= 0) return;
        float aimed = in.aimed == i ? 1 : 0, x = in.at[i * 3], y = in.at[i * 3 + 1] + BOB * LiveMesh.sin(in.time * .08f + i * 1.3f), z = in.at[i * 3 + 2];
        float size = RUNE * grown * (1 + SWELLS * aimed + FLARES * flare * (.75f + .25f * LiveMesh.sin(in.litAge[i] * .9f)));
        int colour = COLOURS[i], sign = LiveMesh.mix(colour, 0xFFFFFF, flare * .75f);
        float dim = Math.min(1, (DIM + .05f * LiveMesh.sin(in.time * .09f + i * 2.1f)) * wait + .34f * aimed + flare);
        ForgePen.disc(pen.soft, ForgePen.RUNES[i], x, y, z, size, LiveMesh.tint(sign, .62f + .38f * dim, Math.min(1, .52f + dim * .6f) * grown));
        ForgePen.disc(pen.glow, ForgePen.HALOS[i], x, y, z, size * 1.06f, ForgePen.clear(colour, (.26f * dim + .74f * flare) * grown));
        if (aimed > 0) ForgePen.disc(pen.glow, ForgePen.RING, x, y, z, size * 1.42f, ForgePen.clear(colour, .5f));
        ForgePen.disc(pen.glow, ForgePen.GLOW, x, y, z, size * (1.5f + 1.5f * flare), ForgePen.clear(colour, (.10f + .12f * aimed + .75f * flare) * grown));
        if (flare <= .01f) return;

        // down into the blade
        float foot = BLADE_Y + .01f, top = y - size * .36f, wide = .05f + .05f * flare;
        int bright = ForgePen.clear(LiveMesh.mix(colour, 0xFFFFFF, .5f), flare), full = ForgePen.clear(colour, flare * .9f);
        ForgePen.line(pen.glow, ForgePen.BEAM, x, top, z, x, foot, BLADE_Z, wide * 2.4f, wide * 1.5f, ForgePen.clear(colour, flare * .5f), full);
        ForgePen.line(pen.glow, ForgePen.BEAM, x, top, z, x, foot, BLADE_Z, wide * .8f, wide * .6f, bright, bright);
        ForgePen.disc(pen.glow, ForgePen.GLOW, x, foot, BLADE_Z, .36f, ForgePen.clear(colour, flare * .85f));
        ForgePen.disc(pen.glow, ForgePen.SPARK, x, foot + .01f, BLADE_Z, .24f, ForgePen.clear(0xFFFFFF, flare * .8f));
        float out = in.litAge[i] / FLARE, r = .05f + .22f * out;
        ForgePen.plate(pen.glow, ForgePen.RING, ForgePen.clear(colour, flare * .5f), x - r, BLADE_Z - r, x + r, BLADE_Z + r, TOP + .008f);
    }

    /** A light for each rune of the row, from the smith's left: those that are done shine. */
    private static void row(ForgePen pen, In in) {
        float from = .5f + (in.row - 1) * ROW_STEP / 2, h = ROW_DOT / 2;
        for (int i = 0; i < in.row; i++) {
            boolean done = i < in.done;
            float x = from - i * ROW_STEP;
            pen.lit(done ? 1 : .3f);
            ForgePen.plate(pen.solid, ForgePen.DOT, done ? LiveMesh.mix(in.vein, 0xFFFFFF, .45f) | 0xFF000000 : ForgePen.shade(ROW_WAITS, 1), x - h, ROW_Z - h, x + h, ROW_Z + h, ROW_Y);
            if (done) ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(in.vein, .8f), x - h * 2, ROW_Z - h * 2, x + h * 2, ROW_Z + h * 2, ROW_Y + .003f);
        }
    }

    /** The weapon itself is drawn as an item; this is the light it lies in. */
    private static void finished(ForgePen pen, In in) {
        float burst = LiveMesh.smooth(34, 0, in.finishedAge), beat = .5f + .5f * LiveMesh.sin(in.time * .09f);
        ForgePen.disc(pen.glow, ForgePen.GLOW, .5f, FINISHED_Y, .5f, 1.0f + burst * 1.3f, ForgePen.clear(in.vein, .22f + .08f * beat + .6f * burst));
        ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(in.vein, .5f), .05f, .1f, .95f, .9f, TOP + .008f);
        for (int i = 0; i < 2; i++) {
            float turn = in.time * (i == 0 ? .9f : -.6f), r = .30f + .09f * i;
            pen.push().move(.5f, TOP + .012f + .002f * i, .5f).turnY(turn);
            ForgePen.plate(pen.glow, ForgePen.RING, ForgePen.clear(in.vein, .34f - .1f * i), -r, -r, r, r, 0);
            for (int k = 0; k < RUNES; k++) {
                if (i == 0) {
                    pen.push().turnY(72 * k).move(0, 0, r - .02f);
                    ForgePen.plate(pen.glow, ForgePen.HALOS[k], ForgePen.clear(COLOURS[k], .55f + .2f * beat), -.05f, -.05f, .05f, .05f, .002f);
                    pen.pop();
                }
            }
            pen.pop();
        }
        if (burst > 0) {
            ForgePen.line(pen.glow, ForgePen.BEAM, .5f, TOP, .5f, .5f, TOP + 2.2f, .5f, .7f * burst, .25f * burst, ForgePen.clear(LiveMesh.mix(in.vein, 0xFFFFFF, .5f), burst), 0);
            float r = 1.1f * (1 - burst) + .2f;
            ForgePen.plate(pen.glow, ForgePen.RING, ForgePen.clear(in.vein, burst), .5f - r, .5f - r, .5f + r, .5f + r, TOP + .02f);
        }
        pen.sparks(.5f, TOP + .06f, .5f, .36f, .2f, in.time, 10, .7f, LiveMesh.mix(in.vein, 0xFFFFFF, .35f));
    }
}
