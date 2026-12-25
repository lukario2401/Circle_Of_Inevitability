package net.lukario.circleofinevitability.client.last_hourglass;

import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Look;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Place;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.chance;
import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.mix;
import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.round;
import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.smooth;
import static net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.wrap;

/**
 * The Last Hourglass's living sand. It fills the shape of the glass whether or not the glass is still there:
 *   - Above: a body that sinks as its level falls, with a funnel in its surface where it runs out.
 *   - Between: the falling thread, and single grains beside it.
 *   - Below: a heap with the slope loose sand has, rising up the wall as it grows (the levels and the heap are worked
 *     out from the volume of the bulbs, so what leaves the one arrives in the other).
 *   - Its skin crawls: the grains creep down it, its surface shivers, and now and then a face, or a hand, pushes up just
 *     under it and sinks back (swell(...)). Pale green glints wake and go out in it.
 *   - Burst: ribbons of sand wind out of the upper body round the frame and down into the heap, and a thin thread holds
 *     every free shard.
 *   - At the end: cracks of ember open in the heap, ash and sparks rise off it.
 * Plain Java, no game classes. Units, axes and the texture as HourglassShape says.
 */
public final class HourglassSand {

    /**
     * Grey sand, 128 x 64 grains, there twice one above the other so that a window of it can slide down: as it lies open
     * to the light, and paler, for its sides, which the game's lights from above hardly reach.
     */
    static final QuadMesh.Rect SAND = QuadMesh.rect(0, 128, 128, 128), SAND_SIDE = QuadMesh.rect(128, 128, 128, 128);
    private static final float SAND_PERIOD = 64;
    /** Cracks of ember over the heap: burning, and glowing low. */
    static final QuadMesh.Rect EMBER = QuadMesh.rect(0, 48, 128, 32), EMBER_LOW = QuadMesh.rect(0, 80, 128, 32);
    /** The falling thread and the ribbons (grains with gaps), each twice one above the other. */
    static final QuadMesh.Rect STREAM = QuadMesh.rect(128, 64, 16, 64), RIBBON = QuadMesh.rect(144, 64, 16, 64);
    private static final float STREAM_PERIOD = 32;
    static final QuadMesh.Rect FACE = QuadMesh.rect(192, 44, 20, 20), HAND = QuadMesh.rect(112, 112, 16, 16);
    static final QuadMesh.Rect GLINT = QuadMesh.rect(96, 112, 8, 8), GRAIN = QuadMesh.rect(104, 112, 8, 8),
            ASH = QuadMesh.rect(96, 120, 8, 8), SPARK = QuadMesh.rect(104, 120, 8, 8);

    /** Faces round the sand. */
    private static final int SIDES = 20;
    /** How wide one of them is at radius 1. */
    private static final float WIDE = (float) (2 * Math.PI / SIDES);
    /** Grains of the texture to a pixel. */
    private static final float DENSITY = 9;
    /** How far the sand keeps off the glass's inner skin (pixels); everything that moves on it stays within this. */
    public static final float GAP = .17f;
    /** The sand's surface when the upper bulb is full, and the floor the heap lies on (height from the neck). */
    public static final float FULL_TO = 3.12f, FLOOR = 3.95f;
    /** The heap's slope (rise over run), as loose sand lies. */
    public static final float SLOPE = .60f;
    /** What the lower bulb holds when the upper one is full, and how much of a full bulb it gains until that is empty. */
    public static final float HEAP_BASE = .15f, HEAP_GAIN = .85f;
    /** How deep the funnel in the upper surface is (pixels), and the shiver of the sand's skin: whole, and burst. */
    private static final float FUNNEL = .62f, SHIVER = .022f, SHIVER_FREE = .06f;
    /** How fast grains creep down the sand for each pixel the thread falls. */
    private static final float CREEP = .04f;
    /** The falling thread's radius (pixels): in whole glass, and burst. */
    private static final float THREAD = .13f, THREAD_FREE = .24f;
    /** A swell comes this often and takes this long to rise and sink (ticks); how high it stands (pixels). */
    static final float SWELL_EVERY = 260, SWELL_LASTS = 90, SWELL_HIGH = .11f;
    /** Glints alive at once, and how long each lives (ticks). */
    private static final int GLINTS = 12;
    private static final float GLINT_LIFE = 34;
    /** Flakes of ash and sparks in the air at the height of the end. */
    private static final int FLAKES = 26;

    private HourglassSand() {}

    // ---- how much sand is where

    /** The sand's radius against the glass at this height from the neck. */
    public static float wall(float height) {
        return Math.max(.14f, HourglassGlass.radius(height) - HourglassGlass.THICKNESS - GAP);
    }

    private static final int STEPS = 160;
    /** VOLUME[i]: what a bulb holds from the neck up to FLOOR * i / STEPS. */
    private static final float[] VOLUME = new float[STEPS + 1];
    /** HEAP[i]: what a heap holds whose peak is FLOOR * i / STEPS from the neck. */
    private static final float[] HEAP = new float[STEPS + 1];
    private static final float FULL_VOLUME;

    static {
        float step = FLOOR / STEPS;
        for (int i = 1; i <= STEPS; i++) {
            float r = wall(step * (i - .5f));
            VOLUME[i] = VOLUME[i - 1] + (float) Math.PI * r * r * step;
        }
        FULL_VOLUME = volumeTo(FULL_TO);
        for (int i = 0; i <= STEPS; i++)
            for (int j = i; j < STEPS; j++) {
                float r = Math.min(wall(step * (j + .5f)), step * (j + .5f - i) / SLOPE);
                HEAP[i] += (float) Math.PI * r * r * step;
            }
    }

    private static float volumeTo(float height) {
        float at = Math.max(0, Math.min(STEPS - .001f, height / FLOOR * STEPS));
        return mix(VOLUME[(int) at], VOLUME[(int) at + 1], at - (int) at);
    }

    /** How far above the neck the sand stands at the glass, at this level (0..1 of its full height). */
    public static float surface(float level) {
        return FULL_TO * Math.max(0, Math.min(1, level));
    }

    /** How far below the neck the heap's peak is, at this level: all that has left the upper bulb lies in the lower one. */
    public static float peak(float level) {
        float want = HEAP_BASE * FULL_VOLUME + HEAP_GAIN * (FULL_VOLUME - volumeTo(surface(level)));
        for (int i = STEPS - 1; i >= 0; i--)
            if (HEAP[i] >= want) return FLOOR / STEPS * (i + 1 - (want - HEAP[i + 1]) / Math.max(1.0E-6f, HEAP[i] - HEAP[i + 1]));
        return 0;
    }

    // ---- drawing

    /** All of the sand at 'age'. */
    static void sand(QuadMesh lit, QuadMesh glow, Place place, float age, Look look) {
        float free = Math.min(1, look.burst()), shiver = mix(SHIVER, SHIVER_FREE, free) * (1 + .5f * Math.min(1, look.flow() - 1));
        float creep = wrap(look.fallen() * CREEP * DENSITY, SAND_PERIOD);
        Body body = new Body(lit, glow, place, age, shiver, creep, look.ember());
        float surface = surface(look.level()), peak = peak(look.level());
        boolean above = look.level() > .004f;
        if (above) upper(body, surface);
        heap(body, peak);
        if (above || look.flow() > 1.5f) {
            thread(lit, place, age, look, free, above ? -.15f : -.25f, peak + .12f);
            grains(lit, place, age, look, free, peak);
        }
        swell(body, surface, peak, above, free);
        glints(body, surface, peak, above);
        if (free > .02f) {
            ribbons(lit, glow, place, age, look, free, above ? surface : .6f, peak);
            tethers(lit, place, age, look);
        }
        if (look.ash() > .01f) ash(lit, glow, place, age, look.ash(), peak);
    }

    /** What the sand's surfaces are drawn with. */
    private record Body(QuadMesh lit, QuadMesh glow, Place place, float age, float shiver, float creep, float ember) {

        /** The skin's small unrest at a point of it. */
        float stir(double angle, float along) {
            return shiver * (float) (Math.sin(3 * angle + along * 4.1 + age * .071) * .6
                    + Math.sin(5 * angle - along * 6.3 - age * .113) * .4);
        }

        /**
         * A face of sand skin, the 'side'th round, 'wide' pixels across at its widest, with 'behind' pixels of skin above
         * it down the slope. Its grains keep their size however small the face is.
         */
        void skin(QuadMesh.Rect sand, float[] a, float[] b, float[] c, float[] d, int side, float wide, float behind, float height,
                  float fx, float fy, float fz) {
            float du = Math.min(sand.width() / SIDES, wide * DENSITY);
            float row = wrap(behind * DENSITY - creep, SAND_PERIOD);
            float dv = Math.min(SAND_PERIOD, height * DENSITY);
            place.quad(lit, QuadMesh.rect(sand.u() + du * side, sand.v() + row, du, dv), a, b, c, d, fx, fy, fz);
        }

        /** The ember cracks over a face of the heap: each face burns and dims by itself. */
        void burn(float[] a, float[] b, float[] c, float[] d, int side, float v0, float v1, int seed, float fx, float fy, float fz) {
            float heat = ember * (.72f + .5f * (float) Math.sin(age * .06f + chance(seed) * 6.28f));
            if (heat < .12f) return;
            QuadMesh.Rect zone = heat > .55f ? EMBER : EMBER_LOW;
            float du = zone.width() / SIDES;
            v0 = Math.min(v0, .99f);
            v1 = Math.min(v1, 1);
            QuadMesh.Rect rect = QuadMesh.rect(zone.u() + du * side, zone.v() + zone.height() * v0, du, zone.height() * (v1 - v0));
            float n = .012f / (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
            float[] by = {fx * n, fy * n, fz * n};
            a = plus(a, by);
            b = plus(b, by);
            c = plus(c, by);
            d = plus(d, by);
            place.quad(lit, rect, a, b, c, d, fx, fy, fz);
            place.quad(glow, rect, plus(a, by), plus(b, by), plus(c, by), plus(d, by), fx, fy, fz);
        }
    }

    private static float[] plus(float[] p, float[] by) {
        return new float[]{p[0] + by[0], p[1] + by[1], p[2] + by[2]};
    }

    private static double angle(int j) {
        return 2 * Math.PI * (j % SIDES) / SIDES;
    }

    private static final float[] UPPER_RINGS = {1, .74f, .44f, .16f};

    /** The upper body: its surface with the funnel, then its sides down to the neck. */
    private static void upper(Body body, float surface) {
        float edge = wall(surface), funnel = Math.min(FUNNEL, surface * .55f);
        float[][] rings = new float[UPPER_RINGS.length][2];
        for (int i = 0; i < rings.length; i++) {
            float f = UPPER_RINGS[i];
            rings[i] = new float[]{edge * f, -surface + funnel * (1 - f) * (1 - f) + (i == 0 ? .06f : 0)};
        }
        float behind = 0;
        for (int i = 0; i < rings.length; i++) {
            float[] p = rings[i], q = i + 1 < rings.length ? rings[i + 1] : new float[]{0, -surface + funnel * 1.25f};
            float run = (float) Math.hypot(p[0] - q[0], p[1] - q[1]), up = p[0] - q[0], in = q[1] - p[1];
            for (int j = 0; j < SIDES; j++) {
                double a = angle(j), b = angle(j + 1), mid = 2 * Math.PI * (j + .5) / SIDES;
                body.skin(SAND, top(body, a, p, i > 0), top(body, b, p, i > 0), top(body, b, q, true), top(body, a, q, true),
                        j, p[0] * WIDE, behind, run,
                        -in * (float) Math.cos(mid), -up, -in * (float) Math.sin(mid));
            }
            behind += run;
        }
        side(body, -surface + .06f, -.12f, 7, 0);
    }

    private static float[] top(Body body, double angle, float[] ring, boolean stirs) {
        float y = ring[1] + (stirs ? body.stir(angle, ring[0]) : 0);
        return round(angle, ring[0], y);
    }

    /** The sand's side against the glass, from y0 down to y1, in 'rows' rows; 'behind' pixels of skin lie above it. */
    private static void side(Body body, float y0, float y1, int rows, float behind) {
        for (int i = 0; i < rows; i++) {
            float ya = mix(y0, y1, i / (float) rows), yb = mix(y0, y1, (i + 1) / (float) rows);
            float ra = wall(ya), rb = wall(yb), height = (float) Math.hypot(ra - rb, yb - ya);
            for (int j = 0; j < SIDES; j++) {
                double a = angle(j), b = angle(j + 1), mid = 2 * Math.PI * (j + .5) / SIDES;
                body.skin(SAND_SIDE, pressed(body, a, ra, ya, i > 0), pressed(body, b, ra, ya, i > 0), pressed(body, b, rb, yb, true),
                        pressed(body, a, rb, yb, true), j, Math.max(ra, rb) * WIDE, behind, height,
                        (yb - ya) * (float) Math.cos(mid), ra - rb, (yb - ya) * (float) Math.sin(mid));
            }
            behind += height;
        }
    }

    private static float[] pressed(Body body, double angle, float r, float y, boolean stirs) {
        return round(angle, stirs ? r + body.stir(angle, y) : r, y);
    }

    /** Where the heap whose peak is at 'peak' meets the glass (or the floor). */
    static float shore(float peak) {
        float y = peak;
        while (y < FLOOR && (y - peak) / SLOPE < wall(y)) y += .02f;
        return Math.min(FLOOR, y);
    }

    private static final float[] HEAP_RINGS = {0, .13f, .36f, .66f, 1};

    private static void heap(Body body, float peak) {
        float shore = shore(peak), edge = Math.min(wall(shore), (shore - peak) / SLOPE), behind = 0;
        float total = (float) Math.hypot(edge, shore - peak) + Math.max(0, FLOOR - shore);
        for (int i = 0; i + 1 < HEAP_RINGS.length; i++) {
            float[] p = slope(HEAP_RINGS[i], edge, peak), q = slope(HEAP_RINGS[i + 1], edge, peak);
            float run = (float) Math.hypot(q[0] - p[0], q[1] - p[1]);
            for (int j = 0; j < SIDES; j++) {
                double a = angle(j), b = angle(j + 1), mid = 2 * Math.PI * (j + .5) / SIDES;
                boolean last = i + 2 == HEAP_RINGS.length;
                float[] pa = top(body, a, p, i > 0), pb = top(body, b, p, i > 0), qb = top(body, b, q, !last), qa = top(body, a, q, !last);
                float fx = (q[1] - p[1]) * (float) Math.cos(mid), fy = p[0] - q[0], fz = (q[1] - p[1]) * (float) Math.sin(mid);
                body.skin(SAND, pa, pb, qb, qa, j, q[0] * WIDE, behind, run, fx, fy, fz);
                if (body.ember() > .02f)
                    body.burn(pa, pb, qb, qa, j, behind / total, (behind + run) / total, 31 * i + j, fx, fy, fz);
            }
            behind += run;
        }
        if (shore > FLOOR - .05f) return;
        int rows = Math.max(1, Math.round((FLOOR - shore) / .62f));
        side(body, shore, FLOOR, rows, behind);
        if (body.ember() <= .02f) return;
        for (int i = 0; i < rows; i++) {
            float ya = mix(shore, FLOOR, i / (float) rows), yb = mix(shore, FLOOR, (i + 1) / (float) rows);
            float ra = wall(ya), rb = wall(yb);
            for (int j = 0; j < SIDES; j++) {
                double a = angle(j), b = angle(j + 1), mid = 2 * Math.PI * (j + .5) / SIDES;
                body.burn(pressed(body, a, ra, ya, i > 0), pressed(body, b, ra, ya, i > 0), pressed(body, b, rb, yb, true),
                        pressed(body, a, rb, yb, true), j, (behind + ya - shore) / total, (behind + yb - shore) / total, 331 + 31 * i + j,
                        (yb - ya) * (float) Math.cos(mid), ra - rb, (yb - ya) * (float) Math.sin(mid));
            }
        }
    }

    /** The heap's slope 'f' of the way from its rounded peak to its edge: radius, height. */
    private static float[] slope(float f, float edge, float peak) {
        float r = f * edge;
        return new float[]{r, peak + SLOPE * ((float) Math.sqrt(r * r + .02f) - .14f * (1 - f))};
    }

    /** The falling thread from y0 down to y1: two crossed bands of grains, dense in the middle, so it never reads as a rod. */
    private static void thread(QuadMesh lit, Place place, float age, Look look, float free, float y0, float y1) {
        int rows = Math.max(1, Math.round((y1 - y0) / .7f));
        float wide = mix(THREAD, THREAD_FREE, free) * (1 + .25f * Math.min(2, Math.max(0, look.flow() - 1)));
        float slide = wrap(look.fallen() * 5, STREAM_PERIOD), high = (y1 - y0) / rows;
        for (int band = 0; band < 2; band++) {
            double turn = .4 + band * Math.PI / 2;
            float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
            float[][] left = new float[rows + 1][], right = new float[rows + 1][];
            for (int i = 0; i <= rows; i++) {
                float y = y0 + high * i, w = wide * (1.15f - .3f * i / rows) * (1 + .12f * (float) Math.sin(i * 2.3 + band + age * .11));
                float[] by = sway(y, y0, age, free);
                left[i] = new float[]{by[0] - c * w, y, by[2] - s * w};
                right[i] = new float[]{by[0] + c * w, y, by[2] + s * w};
            }
            strip(lit, place, STREAM, left, right, slide + 11 * band, high * 8);
        }
    }

    private static float[] sway(float y, float y0, float age, float free) {
        float s = (.012f + .05f * free) * Math.min(1.5f, y - y0);
        return new float[]{s * (float) Math.sin(age * .09f - y * 1.7f), 0, s * (float) Math.cos(age * .07f - y * 1.3f)};
    }

    /** Single grains: some fall beside the thread, some spring off the peak where it lands. */
    private static void grains(QuadMesh lit, Place place, float age, Look look, float free, float peak) {
        float fall = peak + .1f;
        int beside = 5, spring = 7;
        for (int i = 0; i < beside; i++) {
            float at = wrap(look.fallen() * .16f + i * fall / beside + chance(i) * .4f, fall);
            double angle = chance(i + 9) * 6.28 + Math.floor((look.fallen() * .16f + i * fall / beside) / fall) * 2.4;
            float r = (.10f + .12f * chance(i + 20)) * (1 + 1.4f * free) * smooth(0, .8f, at);
            speck(lit, GRAIN, place, round(angle, r, at), .045f);
        }
        for (int i = 0; i < spring; i++) {
            float t = wrap(look.fallen() * .055f + chance(i + 40), 1);
            double angle = chance(i + 50) * 6.28 + i;
            float r = (.18f + .34f * chance(i + 60)) * t * (1 + free);
            float y = peak + SLOPE * r - (.42f + .3f * chance(i + 70)) * 4 * t * (1 - t) * .6f;
            speck(lit, GRAIN, place, round(angle, r + .05f, y), .042f);
        }
    }

    /** A tiny flat grain seen from every side: two crossed squares. */
    private static void speck(QuadMesh mesh, QuadMesh.Rect rect, Place place, float[] p, float s) {
        for (int k = 0; k < 2; k++) {
            float x = k == 0 ? s : s * .55f, z = k == 0 ? s * .55f : -s;
            place.both(mesh, rect, new float[]{p[0] - x, p[1] - s, p[2] - z}, new float[]{p[0] + x, p[1] - s, p[2] + z},
                    new float[]{p[0] + x, p[1] + s, p[2] + z}, new float[]{p[0] - x, p[1] + s, p[2] - z});
        }
    }

    /**
     * Something under the sand: a face (on the heap) or a hand (against the glass above) that pushes up from below the
     * skin, stands a hair proud of it and sinks again. Only what stands higher than the sand shows, so it comes up brow
     * first. Each comes up somewhere else round the front.
     */
    private static void swell(Body body, float surface, float peak, boolean above, float free) {
        float every = mix(SWELL_EVERY, SWELL_EVERY * .75f, free);
        for (int which = 0; which < 2; which++) {
            float clock = body.age() / every + which * .5f;
            int turn = (int) Math.floor(clock);
            float t = (clock - turn) * every / SWELL_LASTS;
            if (t <= 0 || t >= 1) continue;
            boolean hand = which == 0 && above && surface > 1.7f;
            float shore = shore(peak);
            // the middle of it: height from the neck and angle
            double angle = Math.toRadians(-90 + 70 * (chance(turn * 2 + which) - .5f));
            float rise = SWELL_HIGH * (1 + .5f * free) * (float) Math.sin(Math.PI * smooth(0, 1, t));
            float tall = hand ? 1.45f : 1.6f, wide = hand ? 1.25f : 1.35f;
            if (hand) press(body, HAND, -Math.min(surface - .75f, 2.15f), -1, angle, wide, tall, rise);
            else if (FLOOR - shore > 1.1f) press(body, FACE, Math.min(FLOOR - .85f, shore + .8f), 1, angle, wide, tall, rise);
            else if (above && surface > 1.7f) press(body, FACE, -Math.min(surface - .8f, 2.2f), -1, angle, wide, tall, rise);
        }
    }

    private static final int PRESS_ACROSS = 6, PRESS_ALONG = 6;
    /** How far under the skin the patch's rim lies (pixels). */
    private static final float UNDER = .055f;

    /** A patch of the sand's side round (y, angle), 'wide' by 'tall' pixels, bulging 'rise' at its middle. */
    private static void press(Body body, QuadMesh.Rect rect, float y, int side, double angle, float wide, float tall, float rise) {
        float du = rect.width() / PRESS_ACROSS, dv = rect.height() / PRESS_ALONG;
        float[][][] p = new float[PRESS_ALONG + 1][PRESS_ACROSS + 1][];
        for (int i = 0; i <= PRESS_ALONG; i++)
            for (int j = 0; j <= PRESS_ACROSS; j++) {
                float v = i / (float) PRESS_ALONG * 2 - 1, u = j / (float) PRESS_ACROSS * 2 - 1;
                float bump = (float) (Math.cos(u * Math.PI / 2) * Math.cos(v * Math.PI / 2));
                float at = y + v * tall / 2;
                float r = wall(at) - UNDER + (rise + UNDER) * (float) Math.pow(bump, .45) * Math.min(1, rise / .03f);
                p[i][j] = round(angle + u * wide / 2 / Math.max(.6f, wall(y)), r, at);
            }
        for (int i = 0; i < PRESS_ALONG; i++)
            for (int j = 0; j < PRESS_ACROSS; j++) {
                float[] a = p[i][j], c = p[i + 1][j + 1];
                body.place().quad(body.lit(), QuadMesh.rect(rect.u() + du * j, rect.v() + dv * i, du, dv), a, p[i][j + 1], c, p[i + 1][j],
                        a[0] + c[0], 0, a[2] + c[2]);
            }
    }

    /** The sick little lights in the sand: each wakes somewhere on its side, brightens and goes out. */
    private static void glints(Body body, float surface, float peak, boolean above) {
        float shore = shore(peak);
        for (int i = 0; i < GLINTS; i++) {
            float clock = body.age() / GLINT_LIFE + chance(i + 90);
            int turn = (int) Math.floor(clock);
            float t = clock - turn, size = .085f * (float) Math.sin(Math.PI * t);
            int seed = i * 131 + turn * 17;
            double angle = chance(seed) * 2 * Math.PI;
            boolean up = above && chance(seed + 1) < .55f;
            float y = up ? -mix(.4f, surface - .15f, chance(seed + 2)) : mix(Math.min(shore, FLOOR - .1f), FLOOR - .05f, chance(seed + 2));
            float r = wall(y) + .05f, c = (float) Math.cos(angle), s = (float) Math.sin(angle);
            float[] m = {r * c, y, r * s};
            float[] a = {m[0] + s * size, y - size, m[2] - c * size}, b = {m[0] - s * size, y - size, m[2] + c * size};
            float[] d = {m[0] + s * size, y + size, m[2] - c * size}, e = {m[0] - s * size, y + size, m[2] + c * size};
            body.place().quad(body.lit(), GLINT, a, b, e, d, c, 0, s);
            body.place().quad(body.glow(), GLINT, a, b, e, d, c, 0, s);
        }
    }

    // ---- once the glass is broken

    /** The ribbons: where round the axis each starts (degrees), how far it winds, how wide it is, how far out it goes. */
    private static final float[][] RIBBONS = {{200, 400, 1.15f, 3.75f}, {20, 330, .85f, 3.45f}, {110, -290, .42f, 4.05f}};
    private static final int RIBBON_STEPS = 26;

    /** The sand that winds out of the upper body, round the frame and down into the heap. */
    private static void ribbons(QuadMesh lit, QuadMesh glow, Place place, float age, Look look, float free, float surface,
                                float peak) {
        float slide = wrap(look.fallen() * 3, STREAM_PERIOD);
        for (int n = 0; n < RIBBONS.length; n++) {
            float[] ribbon = RIBBONS[n];
            float[][] left = new float[RIBBON_STEPS + 1][], right = new float[RIBBON_STEPS + 1][];
            float turned = wrap(age * .35f, 360) * (n == 2 ? -1 : 1);   // the whole ribbon goes slowly round
            for (int i = 0; i <= RIBBON_STEPS; i++) {
                float t = i / (float) RIBBON_STEPS;
                double angle = Math.toRadians(ribbon[0] + ribbon[1] * t + 9 * Math.sin(age * .021 + n * 2) + turned);
                float swing = (float) Math.sin(Math.PI * smooth(0, 1, t));
                float y0 = -Math.max(.5f, surface * .72f), y1 = Math.min(FLOOR - .2f, peak + 1.1f);
                float y = mix(y0, y1, t) + (float) Math.sin(2 * Math.PI * t) * -1.1f + .16f * (float) Math.sin(age * .05f + t * 9 + n);
                float inner = mix(wall(y0), wall(y1), t) * .9f;
                float outer = ribbon[3] * mix(.8f, 1, free) + .14f * (float) Math.sin(age * .037f + t * 11 + n * 3);
                float r = mix(inner, outer, (float) Math.pow(swing, .6));
                float width = ribbon[2] * free * (.25f + .75f * swing) * (.8f + .3f * (float) Math.sin(t * 17 + n + age * .03f)) / 2;
                // it twists as it goes, so it is a broad band here and a thin line there, from any side
                double twist = t * 5.2 + n * 1.3 + age * .013;
                float up = (float) Math.cos(twist), out = (float) Math.sin(twist) * .8f;
                float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
                left[i] = new float[]{(r - out * width) * c, y - up * width, (r - out * width) * s};
                right[i] = new float[]{(r + out * width) * c, y + up * width, (r + out * width) * s};
            }
            strip(lit, place, RIBBON, left, right, slide + 7 * n, 10);
            for (int i = 0; look.ash() > .01f && i < 5; i++) {   // sparks carried down it while the end runs
                float t = wrap(look.fallen() * .006f + i / 5f + n * .07f, 1) * RIBBON_STEPS;
                float[] at = left[(int) t], on = right[Math.min(RIBBON_STEPS, (int) t + 1)];
                float in = t - (int) t;
                float[] spot = {mix(at[0], on[0], in), mix(at[1], on[1], in), mix(at[2], on[2], in)};
                speck(glow, SPARK, place, spot, .11f * look.ash());
            }
        }
    }

    /** A band between two lines of points, both sides, its texture sliding along it. */
    private static void strip(QuadMesh lit, Place place, QuadMesh.Rect zone, float[][] left, float[][] right, float slide,
                              float grains) {
        for (int i = 0; i + 1 < left.length; i++) {
            float v = zone.v() + wrap(i * grains - slide, STREAM_PERIOD);
            place.both(lit, QuadMesh.rect(zone.u(), v, zone.width(), grains), left[i], right[i], right[i + 1], left[i + 1]);
        }
    }

    /** A thread of sand from the column to every free shard, sagging a little: what holds them in the air. */
    private static void tethers(QuadMesh lit, Place place, float age, Look look) {
        float slide = wrap(look.fallen() * 1.2f, STREAM_PERIOD), free = Math.min(1, look.burst());
        int steps = 4;
        for (int n = 0; n < HourglassGlass.count(); n++) {
            if (!HourglassGlass.free(n) || n % 2 == 1) continue;
            float[] to = HourglassGlass.middleOf(n, age, look.burst());
            float from = Math.signum(to[1]) * Math.max(.3f, Math.abs(to[1]) - .5f), inner = Math.min(wall(from), .5f);
            float length = (float) Math.hypot(to[0], to[2]);
            float c = to[0] / Math.max(.01f, length), s = to[2] / Math.max(.01f, length);
            float[][] left = new float[steps + 1][], right = new float[steps + 1][];
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps, r = mix(inner, length, t);
                float y = mix(from, to[1], t) + .22f * (float) Math.sin(Math.PI * t);
                double turn = .5 * Math.sin(Math.PI * t) * Math.sin(age * .02 + n);
                float w = .055f * free * (1.3f - .7f * t);
                float cc = (float) (c * Math.cos(turn) - s * Math.sin(turn)), ss = (float) (s * Math.cos(turn) + c * Math.sin(turn));
                left[i] = new float[]{r * cc - ss * w, y - w, r * ss + cc * w};
                right[i] = new float[]{r * cc + ss * w, y + w, r * ss - cc * w};
            }
            strip(lit, place, RIBBON, left, right, slide + 5 * n, 8);
        }
    }

    /** Ash and sparks rising off the heap, round and past the frame. */
    private static void ash(QuadMesh lit, QuadMesh glow, Place place, float age, float strength, float peak) {
        int count = Math.round(FLAKES * strength);
        for (int i = 0; i < count; i++) {
            float speed = .010f + .008f * chance(i + 200), clock = age * speed + chance(i + 210);
            float t = clock - (float) Math.floor(clock);
            int seed = i + 37 * (int) Math.floor(clock);
            double angle = chance(seed + 220) * 6.28 + t * 3.1 * (chance(seed + 230) < .5f ? 1 : -1);
            float r = mix(.8f + 1.2f * chance(seed + 240), 2.6f + 1.6f * chance(seed + 250), smooth(0, .5f, t));
            float y = mix(peak + .9f, -6.6f, t) + .2f * (float) Math.sin(age * .07f + i);
            float size = (.09f + .10f * chance(seed + 260)) * (float) Math.sin(Math.PI * Math.min(1, t * 1.04f));
            boolean spark = i % 5 < 2;
            speck(spark ? glow : lit, spark ? SPARK : ASH, place, round(angle, r, y), size);
        }
    }
}
