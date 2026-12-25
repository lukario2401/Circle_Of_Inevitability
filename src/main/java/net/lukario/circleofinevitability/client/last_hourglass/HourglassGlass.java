package net.lukario.circleofinevitability.client.last_hourglass;

import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Look;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Place;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Turn;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.chance;
import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.mix;
import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.round;

/**
 * The Last Hourglass's glass: two bulbs, each cut into sixteen curved shards along jagged seams. The shards fit
 * together exactly, so the same ones make the whole glass and the broken one: whole, the seams are its cracks (some
 * of them glow, brightest round the chip that is missing from the upper bulb); broken, every shard drifts out along
 * the way it faced and rocks there, except the teeth left in the discs' collars. Sealing draws them back into place.
 *
 * What makes it read as glass and not as grey foil:
 *   - It is hollow: an outer skin, and an inner skin a little further in that only shows from inside (the far wall).
 *     Most of both is fully clear.
 *   - Its brightness at the edges is real thickness: between the two skins run thin fins, standing on edge. Looked at
 *     straight on they can't be seen; where the bulb curves away from you they face you and pile up into a bright rim,
 *     from every side, without knowing where the camera is.
 *   - The broken edges are the brightest thing on a shard, as on real glass.
 * Plain Java, no game classes. Units, axes and the texture as HourglassShape says.
 */
public final class HourglassGlass {

    private static final int PANE_SIZE = 32;
    /** Four panes a shard's outer skin may wear (clear, with streaks and hairline cracks), and the far wall's. */
    static final QuadMesh.Rect[] PANES = {QuadMesh.rect(128, 0, PANE_SIZE, PANE_SIZE), QuadMesh.rect(160, 0, PANE_SIZE, PANE_SIZE),
            QuadMesh.rect(192, 0, PANE_SIZE, PANE_SIZE), QuadMesh.rect(224, 0, PANE_SIZE, PANE_SIZE)};
    static final QuadMesh.Rect PANE_BACK = QuadMesh.rect(128, 32, 32, 32);
    /** Panes of broken glass, both skins: they catch the light, so that a shard in the air reads as a plate. */
    static final QuadMesh.Rect[] BROKEN = {QuadMesh.rect(176, 64, PANE_SIZE, PANE_SIZE), QuadMesh.rect(208, 64, PANE_SIZE, PANE_SIZE),
            QuadMesh.rect(176, 96, PANE_SIZE, PANE_SIZE), QuadMesh.rect(208, 96, PANE_SIZE, PANE_SIZE)};
    /** A broken edge, and the fins inside whole glass that make its rim. */
    static final QuadMesh.Rect EDGE = QuadMesh.rect(160, 32, 32, 8), FIN = QuadMesh.rect(160, 40, 32, 8);
    /** Glowing cracks: bright, middling, faint. */
    static final QuadMesh.Rect[] CRACKS = {QuadMesh.rect(192, 32, 32, 4), QuadMesh.rect(192, 36, 32, 4),
            QuadMesh.rect(192, 40, 32, 4)};
    /** The sheen on whole glass: a tall window's reflection, and a small one low on the other side. */
    static final QuadMesh.Rect SHEEN = QuadMesh.rect(224, 32, 16, 32), SHEEN_SMALL = QuadMesh.rect(240, 32, 16, 16);

    /** The bulb's outline from the neck to the collar: height from the neck, radius. The other bulb is its mirror. */
    private static final float[] HEIGHTS = {0, .35f, .80f, 1.35f, 2.00f, 2.65f, 3.20f, 3.65f, 3.95f, 4.15f};
    private static final float[] RADII = {.36f, .42f, .76f, 1.26f, 1.78f, 2.12f, 2.22f, 2.10f, 1.86f, 1.62f};
    /** The glass starts here (hidden in the neck's ring) and ends here (hidden in the collar). */
    public static final float GLASS_FROM = .20f, GLASS_TO = 4.12f;
    /** The widest the bulbs get. */
    public static final float WIDEST = 2.23f;
    /** How thick the glass is (pixels). */
    public static final float THICKNESS = .13f;

    /** A broken shard is drawn this much thinner than whole glass, so that its edges are lines and not bands. */
    private static final float BROKEN_THINNER = .42f;

    /** The three rows of shards from the neck out: how many, faces across, faces along, how far they fly (pixels). */
    private static final int[] ROW_SHARDS = {4, 6, 6}, ROW_ACROSS = {3, 4, 4}, ROW_ALONG = {3, 3, 2};
    private static final float[] ROW_FLIGHT = {1.05f, 1.55f, .16f};
    /** Where the rows meet (height from the neck), and how jagged the seams are (pixels). */
    private static final float SEAM_1 = 1.42f, SEAM_2 = 2.98f, JAG = .24f;
    /** How far each seam runs aslant round the bulb (pixels up and down), so that no crack lies level. */
    private static final float SLANT_1 = .22f, SLANT_2 = .42f;
    /**
     * How far a shard reaches past the seams between the rows (pixels): two rows have their corners at different angles, so
     * without it slivers of nothing would show between them.
     */
    private static final float OVERLAP = .05f;
    /** How far a free shard rocks (degrees): about the way it faces, and tipping. A tooth rocks this share of it. */
    private static final float ROCK = 62, TIP = 34, TOOTH_ROCK = .12f;
    /** Cracks this close to the chip glow brightly, middling, faintly (pixels). */
    private static final float[] CRACK_REACH = {1.5f, 2.9f, 4.4f};
    /** How wide a glowing crack is at the chip and at its far end (pixels), and how far it lies off the glass. */
    private static final float CRACK_WIDE = .105f, CRACK_THIN = .05f, CRACK_LIFT = .014f;
    /** Above this much burst the glass counts as open: its edges shine as broken ones. */
    private static final float OPEN = .03f;
    /** Where the chip is missing: height from the neck and angle (degrees), upper bulb, between the two front posts. */
    private static final float CHIP_HEIGHT = 2.5f, CHIP_ANGLE = -84;

    private HourglassGlass() {}

    /** The outer radius of the glass 'height' from the neck (either bulb). */
    public static float radius(float height) {
        float h = Math.max(0, Math.min(HEIGHTS[HEIGHTS.length - 1], Math.abs(height)));
        int i = 0;
        while (i < HEIGHTS.length - 2 && h > HEIGHTS[i + 1]) i++;
        float h0 = HEIGHTS[i], h1 = HEIGHTS[i + 1], t = (h - h0) / (h1 - h0);
        float m0 = slope(i) * (h1 - h0), m1 = slope(i + 1) * (h1 - h0), t2 = t * t, t3 = t2 * t;
        return (2 * t3 - 3 * t2 + 1) * RADII[i] + (t3 - 2 * t2 + t) * m0 + (-2 * t3 + 3 * t2) * RADII[i + 1] + (t3 - t2) * m1;
    }

    private static float slope(int i) {
        if (i == 0) return 0;                                   // the neck runs straight into the other bulb
        int j = Math.min(HEIGHTS.length - 1, i + 1);
        return (RADII[j] - RADII[i - 1]) / (HEIGHTS[j] - HEIGHTS[i - 1]);
    }

    // ---- the shards, cut once

    /** One shard, in the hourglass's own space, fitted into its place. */
    private static final class Shard {
        int across, along, row;
        float[][][] outer, inner;                               // [along][across] corners
        float[] centre, away, rockAxis, tipAxis;
        float flight, phase;
        int pane;
        boolean flipped;
        int chip = -1;                                          // the chip's point is the corner {along - 1, chip}, or -1
        final List<Crack> cracks = new ArrayList<>();
    }

    /** A glowing crack on a shard's skin, from corner to corner along its edge, 'w0' to 'w1' wide. */
    private record Crack(float[] a, float[] b, float[] c, float[] d, QuadMesh.Rect rect, float[] facing) {}

    private static final List<Shard> SHARDS = cut();

    private static List<Shard> cut() {
        List<Shard> shards = new ArrayList<>();
        float[] chip = round(Math.toRadians(CHIP_ANGLE), radius(CHIP_HEIGHT), -CHIP_HEIGHT);
        for (int side = -1; side <= 1; side += 2)
            for (int row = 0; row < 3; row++)
                for (int i = 0; i < ROW_SHARDS[row]; i++) shards.add(shard(side, row, i));

        // the chip: a piece in the middle row, broken off along the seam above it, its point toward the neck
        Shard chipped = null;
        float best = Float.MAX_VALUE;
        int point = 0;
        for (Shard shard : shards)
            for (int u = 1; u < shard.across && shard.row == 1; u++) {
                float d = distance(shard.outer[shard.along - 1][u], chip);
                if (d < best) {
                    best = d;
                    chipped = shard;
                    point = u;
                }
            }
        chipped.chip = point;
        float[] a = chipped.outer[chipped.along - 1][point], b = chipped.outer[chipped.along][point];
        chip = new float[]{(a[0] + 2 * b[0]) / 3, (a[1] + 2 * b[1]) / 3, (a[2] + 2 * b[2]) / 3};
        for (Shard shard : shards) crack(shard, chip);
        return List.copyOf(shards);
    }

    /** The height of seam 'k' (0 the neck, 1, 2, 3 the collar) at 'angle': jagged, but the same for both its sides. */
    private static float seam(int side, int k, double angle) {
        if (k == 0) return GLASS_FROM;
        if (k == 3) return GLASS_TO;
        int teeth = k == 1 ? 10 : 15;
        float at = HourglassShape.wrap((float) (angle / (2 * Math.PI)), 1) * teeth;
        int i = (int) at;
        float a = chance(i % teeth + 40 * k + (side > 0 ? 400 : 0)), b = chance((i + 1) % teeth + 40 * k + (side > 0 ? 400 : 0));
        float slant = (k == 1 ? SLANT_1 : SLANT_2) * (float) Math.sin(angle * (k == 1 ? 1 : 2) + (side > 0 ? 2.1 : .7));
        return (k == 1 ? SEAM_1 : SEAM_2) + slant + JAG * (k == 1 ? .8f : 1.1f) * (mix(a, b, at - i) * 2 - 1);
    }

    /** The angle of the 'i'th upright seam of a row, 't' of the way along it (0 the neck end, 1 the collar end). */
    private static double upright(int side, int row, int i, float t) {
        int n = ROW_SHARDS[row], seed = 1000 * row + 100 * (i % n) + (side > 0 ? 7000 : 0);
        double base = 2 * Math.PI * (i + .5 * row + (side > 0 ? .3 : 0)) / n;
        float lean = (chance(seed) - .5f) * .75f, bend = (chance(seed + 1) - .5f) * .34f, kink = (chance(seed + 2) - .5f) * .26f;
        float wide = row == 0 ? 1.1f : 1;
        return base + wide * (lean * (t - .5f) + bend * (float) Math.sin(Math.PI * t) + kink * (float) Math.sin(2.7 * Math.PI * t));
    }

    private static Shard shard(int side, int row, int i) {
        Shard s = new Shard();
        s.row = row;
        s.across = ROW_ACROSS[row];
        s.along = ROW_ALONG[row];
        s.outer = new float[s.along + 1][s.across + 1][];
        s.inner = new float[s.along + 1][s.across + 1][];
        float[] sum = new float[3];
        for (int t = 0; t <= s.along; t++)
            for (int u = 0; u <= s.across; u++) {
                float along = t / (float) s.along, over = u / (float) s.across;
                double a0 = upright(side, row, i, along), a1 = upright(side, row, i + 1, along);
                if (i + 1 == ROW_SHARDS[row]) a1 = upright(side, row, 0, along) + 2 * Math.PI;
                double angle = a0 + (a1 - a0) * over;
                float near = seam(side, row, angle) - (row > 0 ? OVERLAP : 0), far = seam(side, row + 1, angle) + (row < 2 ? OVERLAP : 0);
                float height = mix(near, far, along), r = radius(height);
                float in = Math.max(.05f, r - THICKNESS);
                s.outer[t][u] = round(angle, r, side * height);
                s.inner[t][u] = round(angle, in, side * height);
                for (int k = 0; k < 3; k++) sum[k] += s.outer[t][u][k];
            }
        int corners = (s.along + 1) * (s.across + 1), seed = (side > 0 ? 500 : 0) + 50 * row + i;
        s.centre = new float[]{sum[0] / corners, sum[1] / corners, sum[2] / corners};
        s.away = away(s.centre, side, row, seed);
        s.flight = ROW_FLIGHT[row] * (.78f + .5f * chance(seed + 11));
        s.phase = 6.28f * chance(seed + 12);
        s.rockAxis = new float[]{s.centre[0], .5f * (chance(seed + 13) - .5f), s.centre[2]};
        s.tipAxis = new float[]{-s.centre[2], chance(seed + 14) - .5f, s.centre[0]};
        s.pane = (int) (chance(seed + 15) * PANES.length);
        s.flipped = chance(seed + 16) < .5f;
        return s;
    }

    /**
     * Which way a shard flies: straight out, a little up or down with its bulb; the ones at the back, where the hand
     * and the arm are, slide round to the sides instead.
     */
    private static float[] away(float[] centre, int side, int row, int seed) {
        float x = centre[0], z = centre[2];
        if (row != 2 && z > 0) {
            float push = z * 1.5f;
            x += x >= 0 ? push : -push;
            z *= .15f;
        }
        float length = (float) Math.sqrt(x * x + z * z);
        if (length < 1.0E-3f) length = 1;
        float y = row == 0 ? side * .55f : (chance(seed + 21) - .5f) * .7f;
        return new float[]{x / length, y, z / length};
    }

    /** Lays the glowing cracks along the seams on this shard's side of them, brighter near the chip. */
    private static void crack(Shard s, float[] chip) {
        // the edge a shard shares with the next one round (across = 0) and with the row nearer the neck (along = 0)
        for (int t = 0; t < s.along; t++) strip(s, s.outer[t][0], s.outer[t + 1][0], s.outer[t][1], s.outer[t + 1][1], chip, t);
        if (s.row > 0)
            for (int u = 0; u < s.across; u++)
                strip(s, s.outer[0][u], s.outer[0][u + 1], s.outer[1][u], s.outer[1][u + 1], chip, u + 7);
        // a hairline or two that left a seam and died inside the shard
        for (int n = 0; n < 2; n++) {
            int key = Math.round(s.centre[0] * 113 + s.centre[1] * 71 + s.centre[2] * 37) + 19 * n;
            if (chance(key) < .35f || s.chip >= 0) continue;
            int t = (int) (chance(key + 1) * s.along), u = n == 0 ? 0 : s.across, step = n == 0 ? 1 : -1;
            float[] a = s.outer[t][u], b = s.outer[t + 1][u + step], c = s.outer[Math.min(s.along, t + 1)][u + 2 * step];
            float[] m = {(b[0] + c[0]) / 2, (b[1] + c[1]) / 2, (b[2] + c[2]) / 2};
            hairline(s, a, b, .042f, .034f);
            hairline(s, b, m, .034f, .008f);
        }
        if (s.chip >= 0) {                                      // round the hole, and on from its point toward the neck
            float[] point = s.outer[s.along - 1][s.chip], left = s.outer[s.along][s.chip - 1], right = s.outer[s.along][s.chip + 1];
            strip(s, point, left, s.outer[s.along - 1][s.chip - 1], s.outer[s.along - 1][s.chip - 1], chip, 3);
            strip(s, point, right, s.outer[s.along - 1][s.chip + 1], s.outer[s.along - 1][s.chip + 1], chip, 5);
            for (int t = s.along - 2; t >= 0; t--)
                strip(s, s.outer[t][s.chip], s.outer[t + 1][s.chip], s.outer[t][s.chip + 1], s.outer[t + 1][s.chip + 1], chip, 1);
        }
    }

    private static void strip(Shard s, float[] p, float[] q, float[] inP, float[] inQ, float[] chip, int seed) {
        float dp = distance(p, chip), dq = distance(q, chip), d = (dp + dq) / 2;
        // a crack loses its way: the further from the chip, the more of the seams stay dark
        int key = Math.round(p[0] * 97 + p[1] * 57 + p[2] * 31) + seed;
        int level = d < CRACK_REACH[0] ? 0 : d < CRACK_REACH[1] ? 1 : d < CRACK_REACH[2] ? 2 : 3;
        if (level == 1 && chance(key) < .2f || level == 2 && chance(key) < .45f || level == 3 && chance(key) < .8f) return;
        level = Math.min(level, 2);
        float reach = CRACK_REACH[2] + 2;
        float wp = mix(CRACK_WIDE, CRACK_THIN, Math.min(1, dp / reach)), wq = mix(CRACK_WIDE, CRACK_THIN, Math.min(1, dq / reach));
        float[] out = {(p[0] + q[0]) / 2, 0, (p[2] + q[2]) / 2};
        float cut = 8 * chance(key + 5);
        QuadMesh.Rect rect = QuadMesh.rect(CRACKS[level].u() + cut, CRACKS[level].v(), 16, 4);
        s.cracks.add(new Crack(lift(p, p, 0), lift(q, q, 0), lift(q, inQ, wq), lift(p, inP, wp), rect, out));
    }

    /** A thin faint crack from p to q, 'wp' wide at p and 'wq' at q. */
    private static void hairline(Shard s, float[] p, float[] q, float wp, float wq) {
        float[] up = {p[0], p[1] + 1, p[2]}, uq = {q[0], q[1] + 1, q[2]};
        QuadMesh.Rect rect = QuadMesh.rect(CRACKS[2].u(), CRACKS[2].v(), 12, 3);
        float[] out = {p[0] + q[0], 0, p[2] + q[2]};
        s.cracks.add(new Crack(lift(p, p, 0), lift(q, q, 0), lift(q, uq, wq), lift(p, up, wp), rect, out));
    }

    /** The point 'w' from p toward 'to', lifted a hair off the glass. */
    private static float[] lift(float[] p, float[] to, float w) {
        float dx = to[0] - p[0], dy = to[1] - p[1], dz = to[2] - p[2];
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), k = length < 1.0E-5f ? 0 : w / length;
        float x = p[0] + dx * k, y = p[1] + dy * k, z = p[2] + dz * k;
        float r = (float) Math.sqrt(x * x + z * z), out = r < 1.0E-5f ? 1 : (r + CRACK_LIFT) / r;
        return new float[]{x * out, y, z * out};
    }

    private static float distance(float[] a, float[] b) {
        float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    /** Where the middle of shard 'i' (0..31) is, for this look (the sand's threads reach for them). */
    static float[] middleOf(int i, float age, float burst) {
        Shard s = SHARDS.get(i);
        float[] by = drift(s, age, burst);
        return new float[]{s.centre[0] + by[0], s.centre[1] + by[1], s.centre[2] + by[2]};
    }

    /** True if shard 'i' flies free (the teeth in the collars don't). */
    static boolean free(int i) {
        return SHARDS.get(i).row != 2;
    }

    static int count() {
        return SHARDS.size();
    }

    private static float[] drift(Shard s, float age, float burst) {
        float out = s.flight * burst, hover = .13f * Math.min(1, burst) * (s.row == 2 ? .15f : 1);
        return new float[]{s.away[0] * out + hover * (float) Math.sin(age * .031f + s.phase),
                s.away[1] * out + hover * (float) Math.sin(age * .043f + s.phase * 2.3f),
                s.away[2] * out + hover * (float) Math.sin(age * .027f + s.phase * 1.7f)};
    }

    // ---- drawing

    /** The glass at 'age', whole or burst. */
    static void glass(QuadMesh lit, QuadMesh glow, Place place, float age, Look look) {
        float burst = look.burst();
        for (Shard s : SHARDS) shard(lit, glow, place, s, age, burst);
        if (burst < OPEN) sheen(glow, place);
    }

    private static void shard(QuadMesh lit, QuadMesh glow, Place place, Shard s, float age, float burst) {
        boolean open = burst >= OPEN;
        float[] turn = null, by = null;
        if (burst > 0) {
            float rock = Math.min(1, burst) * (s.row == 2 ? TOOTH_ROCK : 1);
            float rocks = rock * ROCK * (float) Math.sin(age * .019f + s.phase);
            float tips = rock * TIP * (float) Math.sin(age * .025f + s.phase * 1.9f);
            turn = Turn.mul(Turn.axisAngle(s.rockAxis[0], s.rockAxis[1], s.rockAxis[2], rocks),
                    Turn.axisAngle(s.tipAxis[0], s.tipAxis[1], s.tipAxis[2], tips));
            by = drift(s, age, burst);
        }
        float[][][] outer = moved(s, s.outer, turn, by), inner = moved(s, s.inner, turn, by);
        if (open) {
            for (int t = 0; t <= s.along; t++)
                for (int u = 0; u <= s.across; u++)
                    for (int k = 0; k < 3; k++) inner[t][u][k] = mix(inner[t][u][k], outer[t][u][k], BROKEN_THINNER);
        }
        QuadMesh.Rect front = open ? BROKEN[s.pane] : PANES[s.pane], back = open ? BROKEN[(s.pane + 1) % BROKEN.length] : PANE_BACK;
        float du = PANE_SIZE / (float) s.across, dv = PANE_SIZE / (float) s.along;
        for (int t = 0; t < s.along; t++)
            for (int u = 0; u < s.across; u++) {
                float[] a = outer[t][u], b = outer[t][u + 1], c = outer[t + 1][u + 1], d = outer[t + 1][u];
                float[] ia = inner[t][u], ib = inner[t][u + 1], ic = inner[t + 1][u + 1], id = inner[t + 1][u];
                if (t == s.along - 1 && s.chip == u + 1) {      // left of the chip only the upper left half is there
                    c = b;
                    ic = ib;
                } else if (t == s.along - 1 && s.chip == u) {   // right of it only the upper right half
                    d = a;
                    id = ia;
                }
                float fx = a[0] + c[0] - ia[0] - ic[0], fy = a[1] + c[1] - ia[1] - ic[1], fz = a[2] + c[2] - ia[2] - ic[2];
                place.quad(lit, cell(front, s.flipped, du, dv, u, t), a, b, c, d, fx, fy, fz);
                place.quad(lit, cell(back, s.flipped, du, dv, u, t), ia, ib, ic, id, -fx, -fy, -fz);
            }

        if (open) edges(lit, place, s, outer, inner);
        else fins(lit, place, s, outer, inner);
        if (s.chip >= 0) notch(lit, place, s, outer, inner);
        for (Crack crack : s.cracks) {
            float[] out = turn == null ? crack.facing() : Turn.apply(turn, crack.facing()[0], crack.facing()[1], crack.facing()[2]);
            place.quad(glow, crack.rect(), moved(s, crack.a(), turn, by), moved(s, crack.b(), turn, by), moved(s, crack.c(), turn, by),
                    moved(s, crack.d(), turn, by), out[0], out[1], out[2]);
        }
    }

    private static QuadMesh.Rect cell(QuadMesh.Rect pane, boolean flipped, float du, float dv, int u, int t) {
        return flipped ? QuadMesh.rect(pane.u() + PANE_SIZE - du * u, pane.v() + dv * t, -du, dv)
                : QuadMesh.rect(pane.u() + du * u, pane.v() + dv * t, du, dv);
    }

    /** The fins inside whole glass: on edge along every upright line of corners, both sides. */
    private static void fins(QuadMesh lit, Place place, Shard s, float[][][] outer, float[][][] inner) {
        for (int u = 0; u < s.across; u++)
            for (int t = 0; t < s.along; t++) {
                if (t == s.along - 1 && u == s.chip) continue;
                place.both(lit, part(FIN, t, s.along), inner[t][u], inner[t + 1][u], outer[t + 1][u], outer[t][u]);
            }
    }

    /** A broken shard's edges, looking out from it. */
    private static void edges(QuadMesh lit, Place place, Shard s, float[][][] outer, float[][][] inner) {
        int n = s.across, m = s.along;
        for (int t = 0; t < m; t++) {
            edge(lit, place, t, m, inner[t][0], inner[t + 1][0], outer[t + 1][0], outer[t][0], outer[t][1]);
            edge(lit, place, t, m, inner[t][n], inner[t + 1][n], outer[t + 1][n], outer[t][n], outer[t][n - 1]);
        }
        for (int u = 0; u < n; u++) {
            if (s.row > 0) edge(lit, place, u, n, inner[0][u], inner[0][u + 1], outer[0][u + 1], outer[0][u], outer[1][u]);
            if (s.row < 2 && u != s.chip && u + 1 != s.chip)
                edge(lit, place, u, n, inner[m][u], inner[m][u + 1], outer[m][u + 1], outer[m][u], outer[m - 1][u]);
        }
    }

    /** The two sides of the notch the chip left. */
    private static void notch(QuadMesh lit, Place place, Shard s, float[][][] outer, float[][][] inner) {
        int c = s.chip, m = s.along;
        edge(lit, place, 0, 2, inner[m - 1][c], inner[m][c - 1], outer[m][c - 1], outer[m - 1][c], outer[m - 1][c - 1]);
        edge(lit, place, 1, 2, inner[m - 1][c], inner[m][c + 1], outer[m][c + 1], outer[m - 1][c], outer[m - 1][c + 1]);
    }

    /** One face of a shard's edge, looking away from 'inside' (a corner further in). */
    private static void edge(QuadMesh lit, Place place, int i, int n, float[] a, float[] b, float[] c, float[] d, float[] inside) {
        place.quad(lit, part(EDGE, i, n), a, b, c, d, d[0] - inside[0], d[1] - inside[1], d[2] - inside[2]);
    }

    private static QuadMesh.Rect part(QuadMesh.Rect rect, int i, int n) {
        float w = rect.width() / n;
        return QuadMesh.rect(rect.u() + w * i, rect.v(), w, rect.height());
    }

    private static float[][][] moved(Shard s, float[][][] points, float[] turn, float[] by) {
        if (turn == null) return points;
        float[][][] out = new float[points.length][points[0].length][];
        for (int t = 0; t < points.length; t++)
            for (int u = 0; u < points[t].length; u++) out[t][u] = moved(s, points[t][u], turn, by);
        return out;
    }

    /** A point of a shard, turned about the shard's middle and carried off with it. */
    private static float[] moved(Shard s, float[] p, float[] turn, float[] by) {
        if (turn == null) return p;
        float[] q = Turn.apply(turn, p[0] - s.centre[0], p[1] - s.centre[1], p[2] - s.centre[2]);
        for (int k = 0; k < 3; k++) q[k] += s.centre[k] + by[k];
        return q;
    }

    /** The sheen on the whole glass: on each bulb a tall soft reflection, front left and back right, and a small one opposite. */
    private static void sheen(QuadMesh glow, Place place) {
        for (int side = -1; side <= 1; side += 2)
            for (int half = 0; half < 2; half++) {
                double turn = half * Math.PI;
                patch(glow, place, SHEEN, side, 1.55f, 3.45f, -2.42 + turn, -2.02 + turn, 5, 2);
                patch(glow, place, SHEEN_SMALL, side, 2.05f, 2.75f, -.92 + turn, -.72 + turn, 2, 1);
            }
    }

    /** A patch of the bulb's skin between two heights and two angles, a hair off it, looking out. */
    private static void patch(QuadMesh mesh, Place place, QuadMesh.Rect rect, int side, float h0, float h1, double a0, double a1,
                              int rows, int cols) {
        float du = rect.width() / cols, dv = rect.height() / rows;
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) {
                float ha = side < 0 ? mix(h1, h0, i / (float) rows) : mix(h0, h1, i / (float) rows);
                float hb = side < 0 ? mix(h1, h0, (i + 1) / (float) rows) : mix(h0, h1, (i + 1) / (float) rows);
                double oa = a0 + (a1 - a0) * j / cols, ob = a0 + (a1 - a0) * (j + 1) / cols;
                float ra = radius(ha) + CRACK_LIFT, rb = radius(hb) + CRACK_LIFT;
                double mid = (oa + ob) / 2;
                place.quad(mesh, QuadMesh.rect(rect.u() + du * j, rect.v() + dv * i, du, dv),
                        round(oa, ra, side * ha), round(ob, ra, side * ha), round(ob, rb, side * hb), round(oa, rb, side * hb),
                        (float) Math.cos(mid), 0, (float) Math.sin(mid));
            }
    }
}
