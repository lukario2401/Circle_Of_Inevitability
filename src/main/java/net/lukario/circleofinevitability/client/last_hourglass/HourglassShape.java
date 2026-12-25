package net.lukario.circleofinevitability.client.last_hourglass;

import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * The Last Hourglass as faces, in model pixels (16 to a block, y down, front -z, as HandGear shapes are). Plain Java, no
 * game classes, so tools/tests/LastHourglassShapeTest can check it and tools/model_gen/last_hourglass/preview.py can
 * draw it without the game.
 *
 * What it is: an hourglass turned on a lathe, about eleven pixels tall and six and a half wide, in four parts:
 *   - The frame (here): two stepped, bevelled discs of corroded bronze with a worn clock face on their outer sides and
 *     bites eaten out of their rims, three twisted posts, a thin ring round the neck held by struts. The left post is
 *     eaten through in the middle and a crumb of it hangs in the gap.
 *   - The glass (HourglassGlass): two bulbs made of curved shards that fit together exactly. Whole, the seams between
 *     them are its cracks; broken, the same shards hang apart in the air.
 *   - The sand (HourglassSand): grey and alive, sinking in the upper bulb, falling, heaping up in the lower one; once
 *     the glass is broken, ribbons of it wind round the frame and hold the shards.
 *   - How it changes (HourglassMotion): eases from one look to the next, for each holder.
 * hourglass(...) writes everything lit by the world into 'lit' and what shines by itself (the cracks, the glass's sheen,
 * the glints in the sand, embers) into 'glow', drawn full bright. HandGear draws 'glow' after 'lit', so a glow behind
 * glass may be hidden by it: whatever glows inside the bulbs is also painted into 'lit'.
 *
 * Its own space: the middle of the neck is the origin, the axis is y, the upper bulb is -y. The sand falls along +y
 * whichever way the hand is turned. Angles go round the axis from +x toward +z, so the front (-z) is at -90 degrees.
 *
 * The texture is textures/item/last_hourglass_model.png (256 x 256), painted by
 * tools/model_gen/last_hourglass/hourglass.py; the zones below must match its ZONES.
 */
public final class HourglassShape {

    public static final int TEXTURE_WIDTH = 256, TEXTURE_HEIGHT = 256;

    // the frame's zones; HourglassGlass and HourglassSand hold their own
    static final QuadMesh.Rect CLOCK = QuadMesh.rect(0, 0, 128, 24), RIM = QuadMesh.rect(0, 24, 128, 24),
            POST = QuadMesh.rect(240, 64, 16, 64), KNOB = QuadMesh.rect(0, 112, 32, 16), RING = QuadMesh.rect(32, 112, 32, 8),
            BREAK = QuadMesh.rect(32, 120, 16, 8);

    /** Half the height of the whole hourglass (pixels, in its own space). */
    public static final float HALF_HEIGHT = 5.4f;
    /** The discs' widest radius, and how far from the axis the posts stand. */
    public static final float DISC_RADIUS = 3.42f, POST_RADIUS = 2.74f;
    /** Faces round a disc. */
    public static final int DISC_SIDES = 24;
    /** Where the three posts stand (degrees round the axis): the back one in the hand, two at the front corners. */
    static final float[] POST_ANGLES = {90, -30, 210};
    /** The post that is eaten through (index into POST_ANGLES), and where its two broken ends stop. */
    static final int BROKEN_POST = 2;
    static final float BREAK_TOP = -1.15f, BREAK_BOTTOM = .95f;
    /** Where the posts run between the discs (half their length). */
    static final float POST_HALF = 4.36f;

    /**
     * How the hourglass looks this frame. 'level' 0..1: how high the sand still stands above. 'burst': 0 the glass is whole, 1 its
     * shards hang apart (a little over 1 for a moment as it bursts). 'ember' 0..1: how much the heap below burns.
     * 'flow': how fast the sand falls (1 calm). 'ash' 0..1: how much ash rises. 'fallen': how far the sand has fallen in
     * all (pixels), so that a change of speed never makes it jump.
     */
    public record Look(float level, float burst, float ember, float flow, float ash, float fallen) {
        /** Whole, nearly full, calm. */
        public static final Look SEALED = new Look(HourglassMotion.SEALED_LEVEL, 0, 0, 1, 0, 0);

        public Look {
            level = clean(level, 0, 1);
            burst = clean(burst, 0, 1.4f);
            ember = clean(ember, 0, 1);
            flow = clean(flow, 0, 8);
            ash = clean(ash, 0, 1);
            fallen = Float.isFinite(fallen) ? fallen : 0;
        }

        private static float clean(float value, float low, float high) {
            return Float.isNaN(value) ? low : Math.max(low, Math.min(high, value));
        }
    }

    private HourglassShape() {}

    /** The whole hourglass as it looks at 'age' (ticks), put where 'place' says. */
    public static void hourglass(QuadMesh lit, QuadMesh glow, Place place, float age, Look look) {
        if (look == null) look = Look.SEALED;
        for (Face face : FRAME) face.draw(lit, place);
        crumb(lit, place, age);
        HourglassSand.sand(lit, glow, place, age, look);
        HourglassGlass.glass(lit, glow, place, age, look);
    }

    // ---- the frame, built once

    /** One face in the hourglass's own space, looking toward (fx, fy, fz). */
    record Face(float[] a, float[] b, float[] c, float[] d, QuadMesh.Rect rect, float fx, float fy, float fz) {
        void draw(QuadMesh mesh, Place place) {
            place.quad(mesh, rect, a, b, c, d, fx, fy, fz);
        }
    }

    /**
     * A disc's outline from the lip that grips the glass, out over its two steps to the rim: radius, height from the
     * neck, and the row of RIM it is painted with there. The faces between two points are one band round the disc.
     */
    private static final float[][] DISC_SIDE = {
            {1.60f, 3.82f, 0}, {1.94f, 3.82f, 2}, {2.08f, 3.98f, 3}, {1.98f, 4.34f, 6},
            {3.02f, 4.34f, 12}, {3.16f, 4.46f, 13}, {3.16f, 4.66f, 15},
            {3.28f, 4.70f, 16}, {3.42f, 4.84f, 17}, {3.42f, 5.06f, 20}, {3.24f, 5.22f, 21}};
    /** The outer face of a disc from the rim to the middle: a raised ring of hour ticks, a sunken dial, a worn boss. */
    private static final float[][] DISC_FACE = {
            {3.24f, 5.22f, 0}, {2.36f, 5.22f, 7}, {2.24f, 5.08f, 8}, {.78f, 5.08f, 18}, {.62f, 5.28f, 20}, {0, 5.40f, 24}};
    /**
     * Where a piece is broken out of each disc's rim, clean through: from and to (degrees round the axis) and how deep
     * (pixels): the lower disc, the upper disc (over the broken post).
     */
    private static final float[][] BITES = {{-62, -36, .50f}, {196, 226, .56f}};
    /** The ring round the neck: radius, height, row of RING. */
    private static final float[][] NECK_RING = {
            {.62f, -.18f, 0}, {.80f, -.22f, 1}, {.90f, -.10f, 3}, {.90f, .10f, 5}, {.80f, .22f, 7}, {.62f, .18f, 8}};
    /** The swelling in the middle of a sound post, and the cup it stands in at each end (y grows toward the disc). */
    private static final float[][] KNUCKLE = {
            {.22f, -.46f, 0}, {.38f, -.32f, 4}, {.44f, -.11f, 7}, {.44f, .11f, 9}, {.38f, .32f, 12}, {.22f, .46f, 16}};
    private static final float[][] CUP = {{.24f, -.46f, 0}, {.36f, -.34f, 5}, {.38f, -.08f, 11}, {.42f, 0, 16}};

    private static List<Face> frame() {
        List<Face> faces = new ArrayList<>();
        for (int s = -1; s <= 1; s += 2) {
            float[] bite = BITES[s > 0 ? 0 : 1];
            turned(faces, RIM, DISC_SIDE, DISC_SIDES, 0, 0, 0, s, bite);
            turned(faces, CLOCK, DISC_FACE, DISC_SIDES, 0, 0, 0, s, bite);
        }
        turned(faces, RING, NECK_RING, 16, 0, 0, 0, 1, null);
        for (int i = 0; i < POST_ANGLES.length; i++) {
            double angle = Math.toRadians(POST_ANGLES[i]);
            float x = POST_RADIUS * (float) Math.cos(angle), z = POST_RADIUS * (float) Math.sin(angle);
            for (int s = -1; s <= 1; s += 2) turned(faces, KNOB, CUP, 8, x, s * POST_HALF, z, s, null);
            if (i == BROKEN_POST) {
                rod(faces, x, z, -POST_HALF, BREAK_TOP, 5, 1);
                rod(faces, x, z, BREAK_BOTTOM, POST_HALF, 5, -1);
                strut(faces, angle, .84f, 1.45f, true);
            } else {
                rod(faces, x, z, -POST_HALF, POST_HALF, 12, 0);
                turned(faces, KNOB, KNUCKLE, 8, x, 0, z, 1, null);
                strut(faces, angle, .84f, POST_RADIUS - .36f, false);
            }
        }
        return List.copyOf(faces);
    }

    /**
     * A shape turned on a lathe round the vertical through (cx, cy, cz): 'outline' lists {radius, height, texture row}
     * so that the solid lies to the left of the way it runs (its faces look right), 'side' -1 turns it upside down.
     * 'rect' wraps once round it. 'bite' (or null) is a piece broken out of its rim, as in BITES.
     */
    static void turned(List<Face> faces, QuadMesh.Rect rect, float[][] outline, int sides, float cx, float cy, float cz,
                       int side, float[] bite) {
        double[] corners = corners(sides, bite);
        for (int i = 0; i + 1 < outline.length; i++) {
            float[] p = outline[i], q = outline[i + 1];
            float out = q[1] - p[1], up = -(q[0] - p[0]);
            for (int j = 0; j < sides; j++) {
                double a = corners[j], b = corners[j + 1], mid = (a + b) / 2;
                float[] pa = onRing(p, a, cx, cy, cz, side, bite, j), pb = onRing(p, b, cx, cy, cz, side, bite, j + 1);
                float[] qa = onRing(q, a, cx, cy, cz, side, bite, j), qb = onRing(q, b, cx, cy, cz, side, bite, j + 1);
                float u = rect.u() + rect.width() * (float) (HourglassShape.wrap((float) a, (float) (2 * Math.PI)) / (2 * Math.PI));
                float du = Math.min(rect.width() * (float) ((b - a) / (2 * Math.PI)), rect.u() + rect.width() - u);
                faces.add(new Face(pa, pb, qb, qa, QuadMesh.rect(u, rect.v() + p[2], du, q[2] - p[2]),
                        out * (float) Math.cos(mid), up * side, out * (float) Math.sin(mid)));
            }
        }
    }

    /** Corners 1 to 4 of a bitten rim: down one side of the bite and up the other. */
    private static final float BITE_LEAN = .035f;

    /** The angles (radians) of a turned shape's corners: even all round, or, with a bite, four of them at its two sides. */
    private static double[] corners(int sides, float[] bite) {
        double[] at = new double[sides + 1];
        if (bite == null) {
            for (int j = 0; j <= sides; j++) at[j] = 2 * Math.PI * j / sides;
            return at;
        }
        double from = Math.toRadians(bite[0]), to = Math.toRadians(bite[1]);
        at[0] = from;
        at[1] = from + BITE_LEAN;
        at[2] = (from * .55 + to * .45);
        at[3] = to - BITE_LEAN * 3;
        for (int j = 4; j <= sides; j++) at[j] = to + (from + 2 * Math.PI - to) * (j - 4) / (sides - 4);
        return at;
    }

    private static float[] onRing(float[] point, double angle, float cx, float cy, float cz, int side, float[] bite, int corner) {
        float r = point[0];
        if (bite != null && corner >= 1 && corner <= 3)         // ragged: the middle of the bite is shallower
            r = Math.min(r, Math.max(r > 2.5f ? 2.5f : 0, DISC_RADIUS - bite[2] * (corner == 2 ? .72f : 1) - (r < 3.2f ? .1f : 0)));
        return new float[]{cx + r * (float) Math.cos(angle), cy + side * point[1], cz + r * (float) Math.sin(angle)};
    }

    /** A twisted rod's six corners: three ridges and the three hollows between them. */
    private static final float ROD_RIDGE = .30f, ROD_HOLLOW = .205f;
    /** How far a post turns along its whole length (degrees). */
    private static final float ROD_TWIST = 400;

    /** How far short of the break each corner of an eaten end stops (pixels): long splinters and deep notches. */
    private static final float[] SPLINTERS = {0, .52f, .30f, .74f, .12f, .60f};

    /**
     * A twisted, fluted post round the vertical through (x, z) from y0 down to y1 in 'rows' rows. 'eaten' 1: its lower end
     * is eaten through, -1: its upper end, 0: neither. An eaten end grows thin and stops in splinters round a hollow.
     */
    private static void rod(List<Face> faces, float x, float z, float y0, float y1, int rows, int eaten) {
        float[][][] ring = new float[rows + 1][6][];
        for (int i = 0; i <= rows; i++) {
            float t = i / (float) rows, y = y0 + (y1 - y0) * t;
            int fromEnd = eaten > 0 ? rows - i : eaten < 0 ? i : rows;
            float size = fromEnd == 0 ? .70f : fromEnd == 1 ? .86f : 1;
            for (int k = 0; k < 6; k++) {
                float at = fromEnd == 0 ? y - eaten * SPLINTERS[k] : y;
                double angle = Math.toRadians(ROD_TWIST * (at + POST_HALF) / (2 * POST_HALF)) + k * Math.PI / 3;
                float r = (k % 2 == 0 ? ROD_RIDGE : ROD_HOLLOW) * size;
                ring[i][k] = new float[]{x + r * (float) Math.cos(angle), at, z + r * (float) Math.sin(angle)};
            }
        }
        float high = POST.height() * (y1 - y0) / rows / (2 * POST_HALF);
        for (int i = 0; i < rows; i++) {
            float v = POST.v() + POST.height() * (y0 + (y1 - y0) * i / rows + POST_HALF) / (2 * POST_HALF);
            for (int k = 0; k < 6; k++) {
                float[] a = ring[i][k], b = ring[i][(k + 1) % 6], c = ring[i + 1][(k + 1) % 6], d = ring[i + 1][k];
                // the ridge is the zone's left edge, the hollow its right
                QuadMesh.Rect rect = k % 2 == 0 ? QuadMesh.rect(POST.u(), v, POST.width(), high)
                        : QuadMesh.rect(POST.u() + POST.width(), v, -POST.width(), high);
                faces.add(new Face(a, b, c, d, rect, (a[0] + b[0] + c[0] + d[0]) / 4 - x, 0, (a[2] + b[2] + c[2] + d[2]) / 4 - z));
            }
        }
        if (eaten == 0) return;
        float[][] end = ring[eaten > 0 ? rows : 0];
        float[] deep = {x, (eaten > 0 ? y1 : y0) - eaten * .8f, z};
        for (int k = 0; k < 6; k++) faces.add(new Face(end[k], end[(k + 1) % 6], deep, deep, BREAK, 0, eaten, 0));
    }

    /** A square strut from the neck ring out toward a post; 'broken': it stops short in a point. */
    private static void strut(List<Face> faces, double angle, float from, float to, boolean broken) {
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle), w = .12f, e = broken ? .02f : .09f;
        for (int k = 0; k < 4; k++) {
            // the four corners round the strut: (across, up)
            float a0 = k == 0 || k == 3 ? -1 : 1, u0 = k < 2 ? -1 : 1, a1 = k == 0 || k == 1 ? 1 : -1, u1 = k == 0 || k == 3 ? -1 : 1;
            float na = (a0 + a1) / 2, nu = (u0 + u1) / 2;
            faces.add(new Face(alongStrut(c, s, from, a0 * w, u0 * w), alongStrut(c, s, to, a0 * e, u0 * e),
                    alongStrut(c, s, to, a1 * e, u1 * e), alongStrut(c, s, from, a1 * w, u1 * w),
                    QuadMesh.rect(RING.u() + 8 * k, RING.v() + 2, 8, 4), -s * na, nu, c * na));
        }
    }

    private static float[] alongStrut(float c, float s, float r, float across, float up) {
        return new float[]{c * r - s * across, up, s * r + c * across};
    }

    // after every table it is built from
    private static final List<Face> FRAME = frame();

    /** The crumb of the broken post, turning slowly in the gap it left. */
    private static void crumb(QuadMesh lit, Place place, float age) {
        double angle = Math.toRadians(POST_ANGLES[BROKEN_POST]);
        float x = POST_RADIUS * (float) Math.cos(angle), z = POST_RADIUS * (float) Math.sin(angle);
        for (int i = 0; i < 2; i++) {
            float size = i == 0 ? .17f : .09f, y = (i == 0 ? -.28f : .36f) + .07f * (float) Math.sin(age * .05f + i * 2);
            float[] turn = Turn.axisAngle(.4f, 1, .3f - i, age * (i == 0 ? 1.1f : -1.7f));
            float ox = x + (i == 0 ? .04f : -.07f), oz = z - .03f;
            // an uneven lump: eight corners, some of them pulled in
            float[][] p = new float[8][];
            for (int k = 0; k < 8; k++) {
                float pull = k % 3 == 0 ? .7f : 1.1f;
                p[k] = Turn.apply(turn, ((k & 1) * 2 - 1) * size * pull, ((k >> 1 & 1) * 2 - 1) * size * 1.3f,
                        ((k >> 2) * 2 - 1) * size * pull);
                p[k][0] += ox;
                p[k][1] += y;
                p[k][2] += oz;
            }
            for (int[] f : LUMP) {
                float nx = 0, ny = 0, nz = 0;
                for (int k = 0; k < 4; k++) {
                    nx += p[f[k]][0] / 4;
                    ny += p[f[k]][1] / 4;
                    nz += p[f[k]][2] / 4;
                }
                place.quad(lit, BREAK, p[f[0]], p[f[1]], p[f[2]], p[f[3]], nx - ox, ny - y, nz - oz);
            }
        }
    }

    private static final int[][] LUMP = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};

    // ---- small maths shared by the three parts

    /** A point at 'angle' (radians) round the axis, 'r' out, 'y' down. */
    static float[] round(double angle, float r, float y) {
        return new float[]{r * (float) Math.cos(angle), y, r * (float) Math.sin(angle)};
    }

    /** A steady number in 0..1 for 'n': the same every time, unrelated for neighbours. */
    static float chance(int n) {
        int h = n * 0x27D4EB2D;
        h = (h ^ h >>> 15) * 0x85EBCA6B;
        h = (h ^ h >>> 13) * 0xC2B2AE35;
        return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0x1000000;
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** 0 below 'a', 1 above 'b', smooth between. */
    static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** x modulo 'period', never negative. */
    static float wrap(float x, float period) {
        float m = x % period;
        return m < 0 ? m + period : m;
    }

    /** Small 3 x 3 turn helpers (row major; a point p goes to M p), the same maths as the die's and the sphere's. */
    static final class Turn {
        private Turn() {}

        /** A turn of 'degrees' about the axis (ax, ay, az) (need not be unit length), right-handed. */
        static float[] axisAngle(float ax, float ay, float az, float degrees) {
            float length = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            if (!(length > 1.0E-6f)) return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
            ax /= length;
            ay /= length;
            az /= length;
            double a = Math.toRadians(degrees);
            float c = (float) Math.cos(a), s = (float) Math.sin(a), t = 1 - c;
            return new float[]{
                    t * ax * ax + c, t * ax * ay - s * az, t * ax * az + s * ay,
                    t * ax * ay + s * az, t * ay * ay + c, t * ay * az - s * ax,
                    t * ax * az - s * ay, t * ay * az + s * ax, t * az * az + c};
        }

        /** The turn 'b' first, then 'a' (the matrix a * b). */
        static float[] mul(float[] a, float[] b) {
            float[] m = new float[9];
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 3; c++)
                    m[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
            return m;
        }

        /** The turn that undoes 'm' (a turn's inverse is its transpose). */
        static float[] back(float[] m) {
            return new float[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
        }

        static float[] apply(float[] m, float x, float y, float z) {
            return new float[]{m[0] * x + m[1] * y + m[2] * z, m[3] * x + m[4] * y + m[5] * z, m[6] * x + m[7] * y + m[8] * z};
        }
    }

    /**
     * Where the hourglass is: its own space turned by 'turn', made 'scale' times as big and moved to (x, y, z), then, for
     * a left arm, mirrored left to right ('mirror').
     */
    public record Place(float[] turn, float x, float y, float z, float scale, boolean mirror) {

        /** Standing at the origin at its own size (tests and previews). */
        public static Place still() {
            return new Place(new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1}, 0, 0, 0, 1, false);
        }

        float[] at(float[] p) {
            float px = (turn[0] * p[0] + turn[1] * p[1] + turn[2] * p[2]) * scale + x;
            float py = (turn[3] * p[0] + turn[4] * p[1] + turn[5] * p[2]) * scale + y;
            float pz = (turn[6] * p[0] + turn[7] * p[1] + turn[8] * p[2]) * scale + z;
            return new float[]{mirror ? -px : px, py, pz};
        }

        /** A face from corners in the hourglass's own space, seen from the side (fx, fy, fz) points to. */
        void quad(QuadMesh mesh, QuadMesh.Rect rect, float[] a, float[] b, float[] c, float[] d, float fx, float fy, float fz) {
            float[] f = Turn.apply(turn, fx, fy, fz);
            mesh.quad(at(a), at(b), at(c), at(d), rect, mirror ? -f[0] : f[0], f[1], f[2]);
        }

        /** The same face seen from both sides. */
        void both(QuadMesh mesh, QuadMesh.Rect rect, float[] a, float[] b, float[] c, float[] d) {
            float ex = c[0] - a[0], ey = c[1] - a[1], ez = c[2] - a[2], gx = d[0] - b[0], gy = d[1] - b[1], gz = d[2] - b[2];
            float nx = ey * gz - ez * gy, ny = ez * gx - ex * gz, nz = ex * gy - ey * gx;
            quad(mesh, rect, a, b, c, d, nx, ny, nz);
            quad(mesh, rect, a, b, c, d, -nx, -ny, -nz);
        }
    }

    // ---- in the hand

    /** How big it is on the arm of someone you look at (a share of its own size: 10 pixels tall). */
    public static final float THIRD_PERSON_SCALE = .93f;
    /**
     * Where its middle sits in the arm's pixels in third person: level with the fingers, a little to the outer side (so
     * that it shows past the arm from behind too), and in front of them, so that the back post runs through the fist.
     */
    public static final float HAND_OUT = .9f, HAND_Y = 8.9f, HAND_Z = -4.45f;
    /** An arm holding something is raised this far forward by the game (degrees); the hourglass is turned back upright. */
    public static final float ARM_RAISE = 18;

    /**
     * Where its middle is in your own view (blocks from your eye: right, up, toward you), its size there (a share of its
     * own) and how it is turned: about the vertical toward the middle of the screen, and its top tipped toward you.
     */
    public static final float VIEW_X = .62f, VIEW_Y = -.385f, VIEW_Z = -1.05f, VIEW_SCALE = .84f, VIEW_YAW = -24, VIEW_TIP = 6;

    /**
     * Where the hourglass sits in the pixels of the arm that holds it (HandGear: y down, the hand is the bottom of the
     * arm, front -z): held by its middle, standing upright. A left arm's is the mirror of a right arm's.
     */
    public static Place inHand(boolean rightArm, boolean slim, boolean firstPerson, float age) {
        if (firstPerson) return inView(rightArm, slim, age);
        float x = (slim ? -.5f : -1) - HAND_OUT;
        return new Place(Turn.axisAngle(1, 0, 0, ARM_RAISE), x, HAND_Y, HAND_Z, THIRD_PERSON_SCALE, !rightArm);
    }

    /**
     * As inHand, in your own view. HandGear draws the arm there with the game's own first-person turns (HandGear's
     * armTransform); this undoes them for an arm at rest, so the hourglass stands upright where VIEW_X.. say, and a swing
     * still carries it along.
     */
    private static Place inView(boolean rightArm, boolean slim, float age) {
        // the arm's turn and place at rest, as armTransform and the arm part's own pose put them (right arm, in blocks)
        float[] turn = Turn.axisAngle(0, 1, 0, 45);
        float[] at = {.64f, -.6f, -.72f};
        move(at, turn, -1, 3.6f, 3.5f);
        turn = Turn.mul(turn, Turn.axisAngle(0, 0, 1, 120));
        turn = Turn.mul(turn, Turn.axisAngle(1, 0, 0, 200));
        turn = Turn.mul(turn, Turn.axisAngle(0, 1, 0, -135));
        move(at, turn, 5.6f, 0, 0);
        move(at, turn, -5 / 16f, (slim ? 2.5f : 2f) / 16f, 0);
        turn = Turn.mul(turn, Turn.axisAngle(0, 0, 1, (float) Math.toDegrees(.1)));

        // upright in the view: its y down becomes the view's y up, its front looks at you
        float[] stand = Turn.mul(Turn.axisAngle(1, 0, 0, VIEW_TIP),
                Turn.mul(Turn.axisAngle(0, 1, 0, VIEW_YAW), Turn.axisAngle(1, 0, 0, 180)));
        float bob = .10f * (float) Math.sin(age * .045f);
        float[] back = Turn.back(turn);
        float[] p = Turn.apply(back, (VIEW_X - at[0]) * 16, (VIEW_Y - at[1]) * 16 + bob, (VIEW_Z - at[2]) * 16);
        return new Place(Turn.mul(back, stand), p[0], p[1], p[2], VIEW_SCALE, !rightArm);
    }

    private static void move(float[] at, float[] turn, float x, float y, float z) {
        float[] by = Turn.apply(turn, x, y, z);
        for (int i = 0; i < 3; i++) at[i] += by[i];
    }
}
