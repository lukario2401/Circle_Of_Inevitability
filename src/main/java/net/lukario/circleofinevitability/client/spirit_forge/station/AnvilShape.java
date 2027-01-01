package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * The hammering: the billet in little blocks on the anvil's face, glowing by its heat, and just above it the ghost of the weapon.
 * A golden cage stands where metal is missing (as high as it has to get), a blue plate lies where there is too much, nothing where
 * it fits; a thin line goes round the whole shape. At the front edge a rail: a pip for each strike left, three notches for strikes
 * on cold metal. Plain Java, no game classes.
 */
public final class AnvilShape {
    private AnvilShape() {}

    // ---- the grid on the anvil's face (blocks, as AnvilBlockEntity.aimed has it)

    public static final float FACE = 14 / 16f, X0 = 1 / 16f, X1 = 15 / 16f, Z0 = 4 / 16f, Z1 = 12 / 16f;
    /** How high one unit of thickness is. */
    public static final float UNIT = .045f;
    /** The billet before it has a grid. */
    private static final float SLAB_LONG = .58f, SLAB_WIDE = .20f, SLAB_HIGH = .15f;

    // ---- the rail for strikes and notches

    private static final float RAIL_BACK = 3.5f / 16, RAIL_FRONT = 1.7f / 16, RAIL_TOP = FACE + .020f, RAIL_LOW = FACE - .034f;
    private static final float PIPS_LEFT = 15 / 16f - .03f, PIPS_WIDE = .655f, NOTCHES_RIGHT = 1 / 16f + .025f, NOTCH = .046f;
    private static final int PIPS_IN_ROW = 25, PIP_ROWS = 3, LAST_STRIKES = 5;
    /** So many notches have room beside a full row of pips, with its gaps. Further cold strikes do not show: then all notches are full. */
    private static final int NOTCHES_FIT = Math.round((PIPS_LEFT - PIPS_WIDE - (PIPS_IN_ROW / 5 - 1) * PIPS_WIDE / PIPS_IN_ROW * .35f - NOTCHES_RIGHT) / NOTCH);

    // ---- how long the squash, the ring and the light of a strike last, in ticks

    private static final float SQUASH = 7, FLASH = 9;

    // ---- colours

    private static final int MISSING = 0xFFC53A, TOO_MUCH = 0x7FC6FF, TOO_MUCH_DARK = 0x0E2F5C, EDGE = 0xE6F2FF;
    private static final int AIMED = 0xFFFFFF, AIMED_COLD = 0xFF3B2E;
    private static final int RAIL = 0x565A64, PIP = 0xFFB648, PIP_LAST = 0xFF4A32, NOTCH_EMPTY = 0x24252B, NOTCH_COLD = 0xA8E4FF;
    private static final int EMBER = 0xFFB060;

    public static final class In {
        public int columns, rows;
        /** A billet lies here. Without a grid (no weapon chosen yet, or the work is done) it is a slab, or the blade it has become. */
        public boolean billet;
        public Blade blade;
        /** Thickness of each cell now (row * columns + column), what the weapon wants there, and the thickness as it is shown (metal flows, it does not jump). */
        public int[] cells = {}, wanted = {};
        public float[] shown = {};
        public boolean outline;
        /** 0..1: how clearly the ghost is seen (it fades in when another weapon is chosen). */
        public float ghost = 1;
        /** The work goes on: show strikes and notches. */
        public boolean playing;
        public float heat;
        public int metal;
        /** The cell the viewer would strike, or -1. */
        public int aimed = -1;
        public int struckCell = -1;
        /** Ticks since the last strike. */
        public float struckAge = 1000;
        public int strikesLeft, coldStrikes;
        public float time;
    }

    /** Lets the shown thickness run after the real one; the time in ticks since the last call. */
    public static void flow(float[] shown, int[] cells, float ticks) {
        float k = 1 - (float) Math.exp(-ticks / 1.6f);
        for (int i = 0; i < shown.length && i < cells.length; i++) {
            float d = cells[i] - shown[i];
            shown[i] = Math.abs(d) < .01f || Math.abs(d) > 3 ? cells[i] : shown[i] + d * k;
        }
    }

    public static void draw(ForgePen pen, In in) {
        int n = in.columns * in.rows;
        if (in.columns > 0 && in.rows > 0 && in.cells.length >= n && in.shown.length >= n) {
            metal(pen, in);
            if (in.outline && in.wanted.length >= n && in.ghost > .01f) ghost(pen, in);
            strike(pen, in);
            aim(pen, in);
        } else if (in.billet) piece(pen, in);
        if (in.playing) rail(pen, in);
    }

    // ---- where things are

    private static float wide(In in) { return (X1 - X0) / in.columns; }

    private static float deep(In in) { return (Z1 - Z0) / in.rows; }

    private static float left(In in, int column) {
        return X0 + column * wide(in);
    }

    /** How high the metal stands in this cell, in units, with the last strike still in it: the struck cell springs back, the ones beside it heave. */
    private static float stands(In in, int column, int row) {
        if (column < 0 || row < 0 || column >= in.columns || row >= in.rows) return 0;
        int i = row * in.columns + column;
        float h = in.shown[i];
        if (in.struckAge < SQUASH && in.struckCell >= 0 && h > 0) {
            float left = 1 - in.struckAge / SQUASH, away = Math.abs(in.struckCell % in.columns - column) + Math.abs(in.struckCell / in.columns - row);
            if (away == 0) h *= 1 - .55f * left * left;
            else if (away == 1) h *= 1 + .22f * left * left * LiveMesh.sin(in.struckAge * .9f + .7f);
        }
        return h;
    }

    // ---- the metal

    private static void metal(ForgePen pen, In in) {
        float w = wide(in), d = deep(in), shine = ForgePen.shine(in.heat);
        boolean any = false;
        float lowX = 1, highX = 0, lowZ = 1, highZ = 0;
        for (int row = 0; row < in.rows; row++) {
            for (int column = 0; column < in.columns; column++) {
                int i = row * in.columns + column;
                float h = stands(in, column, row) * UNIT;
                if (h <= .002f) continue;
                any = true;
                float x = left(in, column), z = Z0 + row * d, top = FACE + h;
                lowX = Math.min(lowX, x);
                highX = Math.max(highX, x + w);
                lowZ = Math.min(lowZ, z);
                highZ = Math.max(highZ, z + d);
                // it cools unevenly: thin metal first, and a shimmer goes over it
                float grain = ForgePen.chance(i * 13 + 5), shimmer = LiveMesh.sin(in.time * .11f + column * .8f - row * 1.1f) * .5f + LiveMesh.sin(in.time * .31f + grain * 6.28f) * .5f;
                float heat = in.heat <= .05f ? in.heat : in.heat + shine * ((Math.min(in.shown[i], 4) - 2) * .03f + shimmer * .022f - (grain > .86f ? .07f : 0));
                heat = LiveMesh.clamp(heat);
                float light = (.80f + .05f * Math.min(in.shown[i], 4)) * (.95f + .05f * grain);
                int face = ForgePen.hot(in.metal, heat, light), side = ForgePen.hot(in.metal, heat, light * .80f), ends = ForgePen.hot(in.metal, heat, light * .68f);
                pen.lit(shine);
                ForgePen.plate(pen.solid, ForgePen.CELL, face, x, z, x + w, z + d, top);
                side(pen, side, x, z, w, d, top, stands(in, column, row - 1) * UNIT, 0);
                side(pen, side, x, z, w, d, top, stands(in, column, row + 1) * UNIT, 1);
                side(pen, ends, x, z, w, d, top, stands(in, column + 1, row) * UNIT, 2);
                side(pen, ends, x, z, w, d, top, stands(in, column - 1, row) * UNIT, 3);
                if (shine > .02f) ForgePen.plate(pen.glow, ForgePen.WHITE, ForgePen.clear(ForgePen.hot(in.metal, heat), shine * (.13f + .05f * shimmer)), x, z, x + w, z + d, top + .0015f);
            }
        }
        if (any) light(pen, in, (lowX + highX) / 2, (lowZ + highZ) / 2, (highX - lowX) / 2, (highZ - lowZ) / 2, shine);
    }

    /** Light on the anvil and in the air round hot metal that lies here, half as wide and deep as this. */
    private static void light(ForgePen pen, In in, float mx, float mz, float rx, float rz, float shine) {
        if (shine < .02f) return;
        int light = ForgePen.hot(0, in.heat * .92f);
        ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(light, shine * .55f), mx - rx - .28f, mz - rz - .24f, mx + rx + .28f, mz + rz + .24f, FACE + .004f);
        pen.glow.disc(mx, FACE + .07f, mz, -.12f, rx * 2 + .7f, .62f, ForgePen.GLOW.u0(), ForgePen.GLOW.v0(), ForgePen.GLOW.u1(), ForgePen.GLOW.v1(), ForgePen.clear(light, shine * .22f));
        pen.sparks(mx, FACE + .1f, mz, rx * .9f, rz * .9f, in.time, 9, shine * .8f, EMBER);
    }

    /** Without a grid: a slab, or the blade it has become. */
    private static void piece(ForgePen pen, In in) {
        float shine = ForgePen.shine(in.heat);
        if (in.blade != null) {
            float cell = in.blade.fit(X1 - X0, Z1 - Z0, (X1 - X0) / 12);
            pen.push().move(.5f - in.blade.columns * cell / 2, FACE + in.blade.halfThickness(cell), (Z0 + Z1) / 2);
            in.blade.draw(pen, cell, in.metal, in.heat, in.heat, 0);
        } else {
            pen.push().move(.5f, FACE, (Z0 + Z1) / 2).turnY(4);
            pen.lit(shine);
            ForgePen.ingot(pen.solid, SLAB_LONG, SLAB_WIDE, SLAB_HIGH, ForgePen.hot(in.metal, in.heat, 1), ForgePen.hot(in.metal, in.heat, .84f), ForgePen.hot(in.metal, in.heat, .72f));
        }
        pen.pop();
        light(pen, in, .5f, (Z0 + Z1) / 2, SLAB_LONG / 2, SLAB_WIDE / 2, shine);
    }

    /** One side of a cell, down to the metal beside it: 0 front, 1 back, 2 left (+x), 3 right. Those to the sides are a little darker, so that hot metal has a shape too. */
    private static void side(ForgePen pen, int argb, float x, float z, float w, float d, float top, float beside, int which) {
        float low = FACE + beside;
        if (low >= top - .001f) return;
        float x1 = x + w, z1 = z + d;
        switch (which) {
            case 0 -> ForgePen.face(pen.solid, ForgePen.SIDE, argb, x1, top, z, x1, low, z, x, low, z, x, top, z);
            case 1 -> ForgePen.face(pen.solid, ForgePen.SIDE, argb, x, top, z1, x, low, z1, x1, low, z1, x1, top, z1);
            case 2 -> ForgePen.face(pen.solid, ForgePen.SIDE, argb, x1, top, z1, x1, low, z1, x1, low, z, x1, top, z);
            default -> ForgePen.face(pen.solid, ForgePen.SIDE, argb, x, top, z, x, low, z, x, low, z1, x, top, z1);
        }
    }

    // ---- the ghost of the weapon

    private static int wanted(In in, int column, int row) {
        return column < 0 || row < 0 || column >= in.columns || row >= in.rows ? 0 : in.wanted[row * in.columns + column];
    }

    private static void ghost(ForgePen pen, In in) {
        float w = wide(in), d = deep(in), line = Math.min(w, d) * .13f, gap = Math.min(w, d) * .07f;
        float breath = .86f + .14f * LiveMesh.sin(in.time * .12f);
        for (int row = 0; row < in.rows; row++) {
            for (int column = 0; column < in.columns; column++) {
                int i = row * in.columns + column, want = in.wanted[i], more = want - in.cells[i];
                float x = left(in, column), z = Z0 + row * d, h = stands(in, column, row) * UNIT;
                if (want > 0) edges(pen, in, column, row, x, z, w, d, h);
                if (more == 0) continue;
                float x0 = x + gap, x1 = x + w - gap, z0 = z + gap, z1 = z + d - gap;
                if (more > 0) {
                    float a = in.ghost * breath * Math.min(1, .62f + .14f * more), low = FACE + h + .002f, top = FACE + want * UNIT + .006f;
                    int c = ForgePen.clear(MISSING, a), faint = ForgePen.clear(MISSING, a * .6f);
                    ForgePen.plate(pen.soft, ForgePen.WHITE, ForgePen.clear(MISSING, in.ghost * (.10f + .07f * more)), x0, z0, x1, z1, top);
                    ForgePen.frame(pen.soft, c, x0, z0, x1, z1, top, line);
                    float t = line * .8f, s = line * .4f;
                    ForgePen.line(pen.soft, x0 + s, low, z0 + s, x0 + s, top, z0 + s, t, faint);
                    ForgePen.line(pen.soft, x1 - s, low, z0 + s, x1 - s, top, z0 + s, t, faint);
                    ForgePen.line(pen.soft, x0 + s, low, z1 - s, x0 + s, top, z1 - s, t, faint);
                    ForgePen.line(pen.soft, x1 - s, low, z1 - s, x1 - s, top, z1 - s, t, faint);
                } else {
                    float y = FACE + h + .004f, a = in.ghost * breath * Math.min(1, .86f - .07f * more);
                    ForgePen.plate(pen.soft, ForgePen.WHITE, ForgePen.clear(TOO_MUCH_DARK, in.ghost * Math.min(.55f, .20f - .10f * more)), x0, z0, x1, z1, y);
                    ForgePen.frame(pen.soft, ForgePen.clear(TOO_MUCH, a), x0, z0, x1, z1, y + .002f, line);
                    for (int k = 0; k < Math.min(3, -more); k++) {               // how much too much: a bar for each unit
                        float mid = (x0 + x1) / 2, step = (z1 - z0 - line * 2) / 4, at = z0 + line + step * (k + 1);
                        ForgePen.plate(pen.soft, ForgePen.WHITE, ForgePen.clear(TOO_MUCH, a), mid - (x1 - x0) * .22f, at - line * .45f, mid + (x1 - x0) * .22f, at + line * .45f, y + .002f);
                    }
                }
            }
        }
    }

    /** The line round the weapon: where a wanted cell borders on one that is not. */
    private static void edges(ForgePen pen, In in, int column, int row, float x, float z, float w, float d, float h) {
        float t = Math.min(w, d) * .09f;
        int c = ForgePen.clear(EDGE, in.ghost * .62f);
        if (wanted(in, column, row - 1) == 0) edge(pen, in, c, x - t, z - t, x + w + t, z + t, h, stands(in, column, row - 1));
        if (wanted(in, column, row + 1) == 0) edge(pen, in, c, x - t, z + d - t, x + w + t, z + d + t, h, stands(in, column, row + 1));
        if (wanted(in, column + 1, row) == 0) edge(pen, in, c, x + w - t, z - t, x + w + t, z + d + t, h, stands(in, column + 1, row));
        if (wanted(in, column - 1, row) == 0) edge(pen, in, c, x - t, z - t, x + t, z + d + t, h, stands(in, column - 1, row));
    }

    private static void edge(ForgePen pen, In in, int argb, float x0, float z0, float x1, float z1, float h, float beside) {
        ForgePen.plate(pen.soft, ForgePen.WHITE, argb, x0, z0, x1, z1, FACE + Math.max(h, beside * UNIT) + .003f);
    }

    // ---- the strike

    private static void strike(ForgePen pen, In in) {
        if (in.struckAge >= FLASH || in.struckCell < 0 || in.struckCell >= in.columns * in.rows) return;
        int column = in.struckCell % in.columns, row = in.struckCell / in.columns;
        float x = left(in, column) + wide(in) / 2, z = Z0 + (row + .5f) * deep(in), y = FACE + stands(in, column, row) * UNIT + .012f, t = in.struckAge / FLASH, out = (1 - t) * (1 - t);
        boolean cold = in.heat < ForgeTuning.RED;
        int light = cold ? NOTCH_COLD : ForgePen.hot(0, Math.min(1, in.heat + .2f));
        float r = .04f + .2f * (float) Math.sqrt(t);
        ForgePen.plate(pen.glow, ForgePen.RING, ForgePen.clear(light, out * .8f), x - r, z - r, x + r, z + r, y);
        ForgePen.disc(pen.glow, ForgePen.GLOW, x, y + .02f, z, .34f, ForgePen.clear(light, out * .9f));
        ForgePen.disc(pen.glow, ForgePen.SPARK, x, y + .02f, z, .26f * (1.2f - t), ForgePen.clear(0xFFFFFF, out));
        for (int i = 0; i < 12; i++) {                                         // sparks fly off low and fall
            int seed = in.struckCell * 97 + i * 13;
            float a = ForgePen.chance(seed) * 6.283f, far = (.12f + .34f * ForgePen.chance(seed + 1)) * (float) Math.pow(t, .7), up = (.05f + .22f * ForgePen.chance(seed + 2)) * 4 * t * (1 - t * .9f);
            float sx = x + LiveMesh.cos(a) * far, sz = z + LiveMesh.sin(a) * far, sy = y + up, back = .05f * (1 - t) + .01f;
            ForgePen.line(pen.glow, ForgePen.BEAM, sx, sy, sz, sx - LiveMesh.cos(a) * back, sy - back * .5f, sz - LiveMesh.sin(a) * back, .016f, .004f,
                    ForgePen.clear(cold ? 0xD8F2FF : 0xFFE0A0, 1 - t * t), ForgePen.clear(light, .3f * (1 - t)));
        }
    }

    private static void aim(ForgePen pen, In in) {
        if (in.aimed < 0 || in.aimed >= in.columns * in.rows) return;
        int column = in.aimed % in.columns, row = in.aimed / in.columns;
        float w = wide(in), d = deep(in), x = left(in, column), z = Z0 + row * d, y = FACE + Math.max(stands(in, column, row), in.outline && in.wanted.length > in.aimed ? in.wanted[in.aimed] : 0) * UNIT + .012f;
        float pulse = .5f + .5f * LiveMesh.sin(in.time * .45f), out = w * (.10f + .07f * pulse);
        boolean cold = in.cells[in.aimed] > 0 && in.heat < ForgeTuning.RED;
        int c = cold ? AIMED_COLD : AIMED;
        ForgePen.plate(pen.soft, ForgePen.CORNERS, ForgePen.clear(0x0A0A10, .7f), x - out - .004f, z - out - .004f, x + w + out + .004f, z + d + out + .004f, y);
        ForgePen.plate(pen.soft, ForgePen.CORNERS, ForgePen.clear(c, 1), x - out, z - out, x + w + out, z + d + out, y + .004f);
        ForgePen.plate(pen.glow, ForgePen.WHITE, ForgePen.clear(c, .16f + .12f * pulse), x, z, x + w, z + d, y + .002f);
    }

    // ---- strikes left, strikes on cold metal

    private static void rail(ForgePen pen, In in) {
        LiveMesh m = pen.solid;
        pen.lit(.25f);
        float l = X1, r = X0, side = .012f;
        int top = ForgePen.shade(RAIL, 1), dark = ForgePen.shade(RAIL, .7f);
        ForgePen.face(m, ForgePen.BAR, top, l, RAIL_TOP, RAIL_BACK, l, RAIL_LOW, RAIL_FRONT, r, RAIL_LOW, RAIL_FRONT, r, RAIL_TOP, RAIL_BACK);
        ForgePen.face(m, ForgePen.BAR, dark, l, RAIL_LOW, RAIL_FRONT, l, RAIL_LOW - .03f, RAIL_FRONT, r, RAIL_LOW - .03f, RAIL_FRONT, r, RAIL_LOW, RAIL_FRONT);
        ForgePen.face(m, ForgePen.BAR, dark, r, RAIL_TOP, RAIL_BACK, r, FACE - .002f, RAIL_BACK, l, FACE - .002f, RAIL_BACK, l, RAIL_TOP, RAIL_BACK);
        for (int end = 0; end < 2; end++) {
            float x = end == 0 ? l : r, low = RAIL_LOW - .03f;
            if (end == 0) ForgePen.face(m, ForgePen.BAR, dark, x, RAIL_TOP, RAIL_BACK, x, low, RAIL_BACK, x, low, RAIL_FRONT, x, RAIL_LOW, RAIL_FRONT);
            else ForgePen.face(m, ForgePen.BAR, dark, x, RAIL_LOW, RAIL_FRONT, x, low, RAIL_FRONT, x, low, RAIL_BACK, x, RAIL_TOP, RAIL_BACK);
        }

        int left = Math.max(0, in.strikesLeft), rows = Math.clamp((left + PIPS_IN_ROW - 1) / PIPS_IN_ROW, 1, PIP_ROWS);
        float step = PIPS_WIDE / PIPS_IN_ROW, pip = step * .86f, high = Math.min(.86f / rows, .44f);
        boolean last = left <= LAST_STRIKES;
        float pulse = last ? .6f + .4f * LiveMesh.sin(in.time * .5f) : 1;
        int colour = last ? PIP_LAST : PIP;
        for (int i = 0; i < Math.min(left, PIPS_IN_ROW * rows); i++) {
            int row = i / PIPS_IN_ROW, k = i % PIPS_IN_ROW;
            float x = PIPS_LEFT - k * step - k / 5 * step * .35f, from = .07f + (.86f - high * rows) / 2 + row * high;
            slope(pen, m, ForgePen.DOT, colour, pulse, x, x - pip, from, from + high * .96f, .0015f, true);
        }
        int most = Math.min(NOTCHES_FIT, Math.max(ForgeTuning.COLD_STRIKES, in.coldStrikes));
        for (int i = 0; i < most; i++) {
            float x = NOTCHES_RIGHT + (most - i) * NOTCH;
            boolean struck = i < in.coldStrikes;
            slope(pen, m, ForgePen.WHITE, NOTCH_EMPTY, 1, x - side * .3f, x - NOTCH + side * .3f, .1f, .9f, .0012f, false);
            if (struck) slope(pen, m, ForgePen.NOTCH, NOTCH_COLD, 1, x - side * .3f, x - NOTCH + side * .3f, .1f, .9f, .003f, true);
        }
    }

    /** A picture on the rail's slope: from and to (0 at its back, 1 at its front), lifted off it a little; 'shines': it gives light too. */
    private static void slope(ForgePen pen, LiveMesh m, ForgePen.Spot s, int rgb, float k, float x0, float x1, float from, float to, float off, boolean shines) {
        float y0 = LiveMesh.lerp(from, RAIL_TOP, RAIL_LOW) + off, y1 = LiveMesh.lerp(to, RAIL_TOP, RAIL_LOW) + off, z0 = LiveMesh.lerp(from, RAIL_BACK, RAIL_FRONT), z1 = LiveMesh.lerp(to, RAIL_BACK, RAIL_FRONT);
        pen.lit(shines ? 1 : .2f);
        ForgePen.face(m, s, ForgePen.shade(rgb, k), x0, y0, z0, x0, y1, z1, x1, y1, z1, x1, y0, z0);
        if (shines) ForgePen.face(pen.glow, s, ForgePen.clear(rgb, .35f * k), x0, y0 + .002f, z0, x0, y1 + .002f, z1, x1, y1 + .002f, z1, x1, y0 + .002f, z0);
    }
}
