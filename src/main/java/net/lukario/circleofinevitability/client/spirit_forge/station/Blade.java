package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import java.util.function.IntUnaryOperator;

/**
 * A weapon out of little blocks, as the anvil leaves it: made once from the thickness of each cell of its outline, drawn in the
 * basin, on the altar and in the crucible. It lies along x, from its hilt's end at 0 to its tip at length(), flat in x and z, its
 * middle at 0. Plain Java, no game classes.
 */
public final class Blade {
    /** One unit of thickness is this much of a cell's width (both sides together). */
    private static final float THICK = .62f;
    /** How much warmer a thick place looks than a thin one, for each unit. */
    private static final float THIN_COOLS = .035f;

    public final int columns, rows;
    private final byte[] thick;
    /** For each column the row its back lies in, or -1 (nothing there): the vein of light runs along it. */
    private final float[] spine;
    private final int least, most;

    /** A plain one, for a piece whose weapon nobody has drawn. */
    static final Blade PLAIN = of(12, 3, i -> i / 12 == 1 ? 2 : i % 12 > 1 && i % 12 < 11 ? 1 : 0);

    private Blade(int columns, int rows, byte[] thick) {
        this.columns = columns;
        this.rows = rows;
        this.thick = thick;
        spine = new float[columns];
        int low = Integer.MAX_VALUE, high = 0;
        for (int c = 0; c < columns; c++) {
            int top = 0, count = 0;
            float sum = 0;
            for (int r = 0; r < rows; r++) {
                int t = at(c, r);
                if (t > 0) low = Math.min(low, t);
                high = Math.max(high, t);
                if (t > top) {
                    top = t;
                    sum = count = 0;
                }
                if (t == top && t > 0) {
                    sum += r;
                    count++;
                }
            }
            spine[c] = count == 0 ? -1 : sum / count;
        }
        least = low;
        most = high;
    }

    /**
     * From an outline of columns x rows cells, its tip at the last column: 'wanted' gives the thickness of cell row * columns + column.
     * Empty edges are cut off. Null when there is nothing in it.
     */
    public static Blade of(int columns, int rows, IntUnaryOperator wanted) {
        int left = columns, right = -1, first = rows, last = -1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                if (wanted.applyAsInt(r * columns + c) <= 0) continue;
                left = Math.min(left, c);
                right = Math.max(right, c);
                first = Math.min(first, r);
                last = r;
            }
        }
        if (right < 0) return null;
        int w = right - left + 1, h = last - first + 1;
        byte[] thick = new byte[w * h];
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) thick[r * w + c] = (byte) Math.clamp(wanted.applyAsInt((first + r) * columns + left + c), 0, 9);
        }
        return new Blade(w, h, thick);
    }

    private int at(int column, int row) {
        return column < 0 || row < 0 || column >= columns || row >= rows ? 0 : thick[row * columns + column];
    }

    /** How wide a cell may be for the whole to fit into this length and width (blocks), and no wider than 'most'. */
    public float fit(float length, float width, float most) {
        return Math.min(most, Math.min(length / columns, width / rows));
    }

    /** Half of how thick it is at its thickest, with cells this wide. */
    public float halfThickness(float cell) {
        return most * cell * THICK / 2;
    }

    /** Its blocks. The heat goes evenly from the hilt's end to the tip; 'cool' lets a front of cold metal go up from the tip (0 none, 1 all of it). */
    void draw(ForgePen pen, float cell, int metal, float hiltHeat, float tipHeat, float cool) {
        LiveMesh m = pen.solid;
        float unit = cell * THICK / 2, deep = rows * cell / 2;
        for (int c = 0; c < columns; c++) {
            float along = (c + .5f) / columns, heat = LiveMesh.lerp(along, hiltHeat, tipHeat);
            if (cool > 0) heat *= LiveMesh.smooth(1 - cool * 1.35f + .35f, 1 - cool * 1.35f, along) * (1 - cool * .55f);
            pen.lit(ForgePen.shine(heat));
            float x0 = c * cell, x1 = x0 + cell;
            for (int r = 0; r < rows; r++) {
                int t = at(c, r);
                if (t == 0) continue;
                float z0 = r * cell - deep, z1 = z0 + cell, h = t * unit, grain = .94f + .1f * ForgePen.chance(r * 41 + c * 7);
                float here = heat <= .1f ? heat : heat + (t - (least + most) * .5f) * THIN_COOLS * ForgePen.shine(heat);
                int face = ForgePen.hot(metal, here, Math.min(1, (.84f + .16f * (t - least + 1) / (most - least + 1)) * grain)), side = ForgePen.hot(metal, here, .78f * grain);
                ForgePen.plate(m, ForgePen.CELL, face, x0, z0, x1, z1, h);
                ForgePen.face(m, ForgePen.CELL, face, x0, -h, z1, x0, -h, z0, x1, -h, z0, x1, -h, z1);
                if (at(c, r - 1) < t) ForgePen.face(m, ForgePen.BAR, side, x1, h, z0, x1, -h, z0, x0, -h, z0, x0, h, z0);
                if (at(c, r + 1) < t) ForgePen.face(m, ForgePen.BAR, side, x0, h, z1, x0, -h, z1, x1, -h, z1, x1, h, z1);
                if (at(c - 1, r) < t) ForgePen.face(m, ForgePen.BAR, side, x0, h, z0, x0, -h, z0, x0, -h, z1, x0, h, z1);
                if (at(c + 1, r) < t) ForgePen.face(m, ForgePen.BAR, side, x1, h, z1, x1, -h, z1, x1, -h, z0, x1, h, z0);
            }
        }
    }

    /** Light in the metal along its back, from the hilt's end to this share of its length (0..1), on both flat sides. */
    void vein(ForgePen pen, float cell, int rgb, float strength, float upTo) {
        if (strength <= .01f || upTo <= 0) return;
        float unit = cell * THICK / 2, deep = rows * cell / 2, end = upTo * columns;
        for (int c = 0; c < columns && c < end; c++) {
            if (spine[c] < 0) continue;
            float x0 = c * cell, x1 = Math.min(end, c + 1) * cell, z = (spine[c] + .5f) * cell - deep, h = at(c, Math.round(spine[c])) * unit + cell * .05f;
            int line = ForgePen.clear(LiveMesh.mix(rgb, 0xFFFFFF, .35f), strength), wide = ForgePen.clear(rgb, strength * .55f);
            for (int side = 1; side >= -1; side -= 2) {
                float y = h * side, w = cell * .2f, g = cell * .95f;
                if (side > 0) {
                    ForgePen.plate(pen.glow, ForgePen.WHITE, line, x0, z - w, x1, z + w, y);
                    ForgePen.face(pen.glow, ForgePen.BEAM, wide, x1, y, z + g, x1, y, z - g, x0, y, z - g, x0, y, z + g);
                } else {
                    ForgePen.face(pen.glow, ForgePen.WHITE, line, x0, y, z + w, x0, y, z - w, x1, y, z - w, x1, y, z + w);
                    ForgePen.face(pen.glow, ForgePen.BEAM, wide, x0, y, z + g, x0, y, z - g, x1, y, z - g, x1, y, z + g);
                }
            }
        }
    }

    /** Where its back lies across at this share of its length, in cells of this width. */
    float back(float along, float cell) {
        int c = Math.clamp((int) (along * columns), 0, columns - 1);
        return spine[c] < 0 ? 0 : (spine[c] + .5f) * cell - rows * cell / 2;
    }
}
