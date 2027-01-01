package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * What lies in the crucible: bars of the base metal and the spirit ingot, which sink into a glowing melt; the billet that comes out of
 * it, or one put back in to be heated. Plain Java, no game classes. The gauge beside it is GaugeShape's.
 */
public final class CrucibleShape {
    private CrucibleShape() {}

    // ---- the inside of the pot (blocks)

    public static final float X0 = 4.5f / 16, X1 = 11.5f / 16, Z0 = 4.5f / 16, Z1 = 11.5f / 16, FLOOR = 11 / 16f, FULL = 14.3f / 16;

    // ---- the bars

    private static final float BAR_LONG = 5.4f / 16, BAR_WIDE = 2.3f / 16, BAR_HIGH = 1.5f / 16;
    /** Iron, diamond, netherite bars as they lie in the pot: cold colours, a little lighter than in a blade. */
    private static final int[] BARS = {0xC9CCD2, 0x6FD8CF, 0x554A50};
    /** How many bars of each a billet takes. */
    private static final int[] COUNTS = {3, 2, 1};
    /** From here to there of the work the bars sink; from here to there the melt rises. */
    private static final float SINKS = .06f, SUNK = .62f, RISES = .02f, RISEN = .55f;

    // ---- the melt

    private static final int[] MELT = {0x8E1E0E, 0xE04A14, 0xFF8A22, 0xFFC55E, 0xFFF0C4};
    private static final int WAVES = 7;
    private static final float WAVE = .006f;

    // ---- a billet in the pot

    private static final float BILLET_LONG = 9.4f / 16, BILLET_WIDE = 2.7f / 16, BILLET_HIGH = 2.1f / 16, BLADE_LONG = 11.5f / 16;

    public static final class In {
        public boolean hasMetal, hasIngot, smelting, billet;
        /** 0 iron, 1 diamond, 2 netherite. */
        public int metal;
        public int vein = 0x9FD8FF;
        /** 0..100. */
        public float temperature;
        /** 0..1. */
        public float progress, heat;
        /** The shape of the billet once it has been hammered, or null: a plain slab. */
        public Blade blade;
        public float time;
    }

    public static void draw(ForgePen pen, In in) {
        if (in.billet) billet(pen, in);
        else if (in.hasMetal || in.hasIngot) {
            float done = in.smelting ? LiveMesh.clamp(in.progress) : 0;
            bars(pen, in, done);
            if (done > 0) melt(pen, in, done);
        }
    }

    private static void bars(ForgePen pen, In in, float done) {
        float sunk = LiveMesh.smooth(SINKS, SUNK, done), heat = in.smelting ? LiveMesh.clamp(in.temperature / 78) * LiveMesh.smooth(-.02f, .10f, done) : LiveMesh.clamp(in.temperature / 100) * .3f;
        if (sunk >= 1) return;
        float down = -sunk * .17f, soft = 1 - .45f * sunk;
        int count = in.hasMetal ? COUNTS[Math.clamp(in.metal, 0, 2)] : 0;
        for (int i = 0; i < count + (in.hasIngot ? 1 : 0); i++) {
            boolean spirit = i == count;
            pen.push();
            // the first two lie side by side, the third across them, the spirit ingot leans on top
            if (spirit) pen.move(.5f, FLOOR + .002f + (count == 0 ? 0 : count > 2 ? BAR_HIGH * 2 : BAR_HIGH) + .012f + down, .5f).turnY(-28).turnZ(count == 0 ? 0 : 7);
            else if (count == 1) pen.move(.5f, FLOOR + down * .6f, .5f).turnY(90);
            else if (i < 2) pen.move(.5f + (i == 0 ? -.085f : .085f), FLOOR + down * .6f, .5f + (i == 0 ? .01f : -.012f)).turnY(i == 0 ? 87 : 95);
            else pen.move(.5f, FLOOR + BAR_HIGH + down * .8f, .5f).turnY(6);
            int cold = spirit ? LiveMesh.mix(in.vein, 0x6B7078, .45f) : BARS[Math.clamp(in.metal, 0, 2)];
            float own = heat * (spirit ? .9f : .95f + .06f * i);
            pen.lit(Math.max(ForgePen.shine(own), spirit ? .45f : 0));
            ForgePen.ingot(pen.solid, BAR_LONG, BAR_WIDE, BAR_HIGH * soft, own < .08f ? cold : LiveMesh.mix(cold, ForgePen.hot(0, own), LiveMesh.smooth(.06f, .4f, own)));
            if (spirit) {                                       // its vein beats
                float beat = (.55f + .3f * LiveMesh.sin(in.time * .12f)) * (1 - sunk), x = BAR_LONG * .36f, y = BAR_HIGH * soft + .002f;
                ForgePen.plate(pen.glow, ForgePen.WHITE, ForgePen.clear(in.vein, beat), -x, -.006f, x, .006f, y);
                ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(in.vein, beat * .8f), -x * 1.3f, -.07f, x * 1.3f, .07f, y + .002f);
            }
            pen.pop();
        }
    }

    private static int melt(float warm) {
        float t = LiveMesh.clamp(warm) * (MELT.length - 1);
        int i = Math.min(MELT.length - 2, (int) t);
        return LiveMesh.mix(MELT[i], MELT[i + 1], t - i);
    }

    private static void melt(ForgePen pen, In in, float done) {
        float y = LiveMesh.lerp(LiveMesh.smooth(RISES, RISEN, done), FLOOR + .006f, FULL), warm = LiveMesh.clamp((in.temperature - 18) / 72);
        pen.lit(.55f + .45f * warm);
        LiveMesh m = pen.solid;
        m.grid(WAVES, WAVES);
        for (int r = 0; r < WAVES; r++) {
            for (int c = 0; c < WAVES; c++) {
                float u = c / (WAVES - 1f), v = r / (WAVES - 1f), x = LiveMesh.lerp(u, X1, X0), z = LiveMesh.lerp(v, Z1, Z0);      // rows run toward the front, columns to the right
                float a = LiveMesh.sin(in.time * .06f + u * 5 + v * 2), b = LiveMesh.sin(in.time * .083f - v * 6 + u * 3 + 1);
                float rim = Math.min(Math.min(u, 1 - u), Math.min(v, 1 - v)) * 2;
                int colour = melt(warm * .8f + .1f * a + .09f * b + .16f * rim);
                // the spirit winds through it once the ingot is in
                float swirl = LiveMesh.smooth(.72f, 1, .5f + .5f * LiveMesh.sin((float) Math.atan2(v - .5f, u - .5f) * 2 + (u - .5f) * (u - .5f) * 14 + (v - .5f) * (v - .5f) * 14 - in.time * .07f));
                colour = LiveMesh.mix(colour, LiveMesh.mix(in.vein, 0xFFFFFF, .3f), swirl * .5f * LiveMesh.smooth(.3f, .7f, done) * rim);
                m.point(r, c, x, y + (a + b) * WAVE * .5f * warm, z, LiveMesh.lerp(u, ForgePen.MELT.u0(), ForgePen.MELT.u1()), LiveMesh.lerp(v, ForgePen.MELT.v0(), ForgePen.MELT.v1()), colour | 0xFF000000);
            }
        }
        m.sheet(false, LiveMesh.FRONT);
        int light = melt(warm * .8f + .1f);
        ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(light, .30f + .35f * warm), X0 - .1f, Z0 - .1f, X1 + .1f, Z1 + .1f, y + .012f);
        ForgePen.disc(pen.glow, ForgePen.GLOW, .5f, y + .1f, .5f, .95f, ForgePen.clear(light, .34f * warm));
        for (int i = 0; i < 4; i++) {                            // bubbles: they swell and burst
            float age = in.time / (17 + i * 5) + i * .37f, t = age - (float) Math.floor(age);
            int life = (int) Math.floor(age) * 19 + i * 5;
            float x = LiveMesh.lerp(.15f + .7f * ForgePen.chance(life), X0, X1), z = LiveMesh.lerp(.15f + .7f * ForgePen.chance(life + 1), Z0, Z1), r = (.012f + .022f * ForgePen.chance(life + 2)) * (t < .8f ? .4f + .75f * t : 1 + (t - .8f) * 4);
            ForgePen.plate(pen.glow, t < .8f ? ForgePen.DOT : ForgePen.RING, ForgePen.clear(0xFFE2A0, warm * (t < .8f ? .5f : (1 - t) * 3)), x - r, z - r, x + r, z + r, y + .014f);
        }
        pen.sparks(.5f, y, .5f, (X1 - X0) * .4f, (Z1 - Z0) * .4f, in.time, 7, warm * .8f, 0xFFB860);
    }

    private static void billet(ForgePen pen, In in) {
        float heat = in.heat, shine = ForgePen.shine(heat);
        pen.push().move(.5f, FLOOR, .5f).turnY(-24);
        if (in.blade != null) {
            float cell = in.blade.fit(BLADE_LONG, 1, BLADE_LONG / 11);
            pen.turnZ(-26).move(-in.blade.columns * cell * .44f, .12f, 0);
            in.blade.draw(pen, cell, in.metal, heat, heat, 0);
        } else {
            pen.turnZ(15).move(0, .055f, 0);
            pen.lit(shine);
            ForgePen.ingot(pen.solid, BILLET_LONG, BILLET_WIDE, BILLET_HIGH, ForgePen.hot(in.metal, heat, 1), ForgePen.hot(in.metal, heat, .84f), ForgePen.hot(in.metal, heat, .72f));
            float x = BILLET_LONG * .40f, y = BILLET_HIGH + .002f, beat = .4f + .2f * LiveMesh.sin(in.time * .1f);
            ForgePen.plate(pen.glow, ForgePen.BEAM, ForgePen.clear(in.vein, beat), -x, -.02f, x, .02f, y);
            if (shine > .02f) ForgePen.plate(pen.glow, ForgePen.WHITE, ForgePen.clear(ForgePen.hot(in.metal, heat), shine * .2f), -x * 1.06f, -BILLET_WIDE * .34f, x * 1.06f, BILLET_WIDE * .34f, y);
        }
        pen.pop();
        if (shine < .02f) return;
        int light = ForgePen.hot(0, heat * .92f);
        ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(light, shine * .4f), X0 - .12f, Z0 - .12f, X1 + .12f, Z1 + .12f, FLOOR + .01f);
        ForgePen.disc(pen.glow, ForgePen.GLOW, .5f, FLOOR + .18f, .5f, .9f, ForgePen.clear(light, shine * .3f));
        pen.sparks(.5f, FLOOR + .12f, .5f, .18f, .18f, in.time, 6, shine * .7f, 0xFFB860);
    }
}
