package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.client.fate_spindle.SpindlePen.Dye;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Face;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Look;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.List;

import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.chance;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.mix;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.smooth;

/**
 * The eye at the Fate Spindle's head: an almond of violin wood in a silver frame.
 *   - The frame: a bevelled silver almond on two scrolls that curl like a violin's, with the little hook of a real spindle on
 *     top. It never changes. On the back a second eye is carved into the wood, shut; that one never opens.
 *   - The lids: two carved shells over the ball, each with its fold and its lip, a line of silver let into the upper one's edge. They are the same faces shut and open:
 *     they slide back into the frame and bunch up there.
 *   - The stitches: the spindle's own thread through both lids. As the lids part each one is drawn tight, tears at its own moment
 *     and hangs from them after that; so an open eye has lashes of torn thread.
 *   - The ball and the iris: the iris lies on the ball as a patch of its own, so it can look about without the ball's
 *     texture smearing. It has four faces, one for each woman who leads and one for none, and changes from one to
 *     the next only behind closed lids: whenever the lead changes, the eye blinks.
 * Plain Java, no game classes. Units, axes and the texture as SpindleShape says.
 */
final class SpindleEye {

    static final QuadMesh.Rect BACK = QuadMesh.rect(32, 48, 96, 48), LID = QuadMesh.rect(128, 48, 64, 40), LID_LOW = QuadMesh.rect(192, 48, 64, 32),
            LIP = QuadMesh.rect(192, 80, 64, 8), BALL = QuadMesh.rect(32, 96, 64, 40), BALL_LIGHT = QuadMesh.rect(72, 144, 64, 40),
            FRAME = QuadMesh.rect(128, 120, 128, 18),
            GLINT = QuadMesh.rect(112, 112, 16, 16);
    /** The iris: nobody leads, the Gatherer, the Weaver, the Judge. */
    static final QuadMesh.Rect[] IRIS = {QuadMesh.rect(128, 88, 32, 32), QuadMesh.rect(160, 88, 32, 32), QuadMesh.rect(192, 88, 32, 32),
            QuadMesh.rect(224, 88, 32, 32)};

    /** The middle of the eye (y). */
    public static final float EYE_Y = -5.42f;
    /** The almond the frame leaves open, and its outside: half its width, half its height. */
    static final float OPEN_W = 2.72f, OPEN_H = 1.62f, FRAME_W = 3.52f, FRAME_H = 2.20f;
    /** The almond's shape: 1 - |u| ^ this; higher is fuller. */
    private static final double ALMOND = 2.25;
    /** How far the shut lids' seam hangs down in the middle (pixels), as a sleeping eye's does. */
    private static final float SEAM = .90f;
    /** How far each lid draws back when it opens, as a share of its half of the almond. */
    private static final float UPPER_OPEN = .67f, LOWER_OPEN = .76f;
    /** The iris: its radius, and how far it can look aside and up or down (pixels). */
    static final float IRIS_RADIUS = 1.26f, LOOK_ASIDE = .70f, LOOK_UP = .26f;

    /** Faces across a lid, and along it; round the frame (each half); of the ball. */
    private static final int ACROSS = 14, ALONG = 6, FRAME_ALONG = 16, BALL_X = 12, BALL_Y = 7, IRIS_CELLS = 5;

    private SpindleEye() {}

    // ---- the shapes everything is fitted to

    /** Half the height of an almond half 'h' high at u (-1 .. 1 across). */
    private static float almond(float h, float u) {
        return h * (float) Math.max(0, 1 - Math.pow(Math.abs(u), ALMOND));
    }

    /** How far the ball bulges at (x, y from the eye's middle): 1 in the middle, 0 at the rim. */
    private static float bulge(float x, float y) {
        return Math.max(0, 1 - x * x / (2.98f * 2.98f) - y * y / (1.86f * 1.86f));
    }

    private static float ball(float x, float y) {
        return -(.20f + .72f * bulge(x, y));
    }

    private static float lid(float x, float y) {
        return -(.44f + .72f * bulge(x, y));
    }

    // ---- the frame and the back, never changing

    /** The frame's section from its inside, over the front, to the back: share of the way out, z. */
    private static final float[][] SECTION = {{0, -.10f}, {.02f, -.56f}, {.34f, -.86f}, {.62f, -.86f}, {1, -.44f}, {1, .40f}, {.62f, .66f}, {.34f, .66f}, {0, .50f}};
    /** What each face of the section is painted with: from this row of FRAME, so many rows on (SIDE for the outside). The back wears the same cord. */
    private static final float[][] ROWS = {{0, 4}, {4, 5}, {9, 4}, {13, 5}, {0, 8}, {18, -5}, {13, -4}, {9, -5}};
    /** The frame's outside: two raised edges, and drops of river blue inlaid between them. */
    private static final QuadMesh.Rect SIDE = QuadMesh.rect(72, 184, 64, 8);
    private static final int OUTSIDE = 4;

    /** The faces of the frame, its scrolls, its hook and the carved back. */
    static void frame(List<Face> faces) {
        int n = FRAME_ALONG;
        for (int half = -1; half <= 1; half += 2)
            for (int i = 0; i < n; i++) {
                float u0 = -1 + 2f * i / n, u1 = -1 + 2f * (i + 1) / n;
                for (int k = 0; k + 1 < SECTION.length; k++) {
                    float[] p = SECTION[k], q = SECTION[k + 1];
                    float[] a = rim(u0, half, p), b = rim(u1, half, p), c = rim(u1, half, q), d = rim(u0, half, q);
                    // which way it looks: out from the middle of the frame's own section
                    float mx = (rim(u0, half, .5f)[0] + rim(u1, half, .5f)[0]) / 2, my = (rim(u0, half, .5f)[1] + rim(u1, half, .5f)[1]) / 2;
                    float fx = (a[0] + b[0] + c[0] + d[0]) / 4 - mx, fy = (a[1] + b[1] + c[1] + d[1]) / 4 - my, fz = (p[1] + q[1]) / 2 + .1f;
                    float du = FRAME.width() / 2 / n, u = FRAME.u() + (half > 0 ? FRAME.width() / 2 : 0) + du * i;
                    QuadMesh.Rect rect = k == OUTSIDE ? half < 0 ? QuadMesh.rect(SIDE.u() + du * i, SIDE.v() + SIDE.height(), du, -SIDE.height())
                            : QuadMesh.rect(SIDE.u() + du * i, SIDE.v(), du, SIDE.height()) : QuadMesh.rect(u, FRAME.v() + ROWS[k][0], du, ROWS[k][1]);
                    faces.add(new Face(a, b, c, d, rect, fx, fy, fz));
                }
            }
        back(faces);
        SpindlePen pen = SpindlePen.keeping(faces, Look.SEALED, true);
        for (int side = -1; side <= 1; side += 2) scroll(pen, side);
        hook(pen);
    }

    /** A point of the frame's section at u across, on its upper (half -1) or lower (1) half. */
    private static float[] rim(float u, int half, float[] section) {
        float[] p = rim(u, half, section[0]);
        p[2] = section[1];
        return p;
    }

    private static float[] rim(float u, int half, float out) {
        float w = mix(OPEN_W, FRAME_W, out), h = mix(OPEN_H, FRAME_H, out);
        return new float[]{w * u, EYE_Y + half * almond(h, u), 0};
    }

    /** The wood behind: a shallow dome with the eye that never opens carved in it. */
    private static void back(List<Face> faces) {
        int rows = 6;
        for (int i = 0; i < ACROSS; i++)
            for (int j = 0; j < rows; j++) {
                float u0 = -1 + 2f * i / ACROSS, u1 = -1 + 2f * (i + 1) / ACROSS, v0 = j / (float) rows, v1 = (j + 1) / (float) rows;
                // seen from behind, so its left is at +x
                QuadMesh.Rect rect = QuadMesh.rect(BACK.u() + BACK.width() * (1 - (u1 + 1) / 2), BACK.v() + BACK.height() * v0, BACK.width() / ACROSS,
                        BACK.height() / rows);
                faces.add(new Face(behind(u1, v0), behind(u0, v0), behind(u0, v1), behind(u1, v1), rect, 0, 0, 1));
            }
    }

    private static float[] behind(float u, float v) {
        float y = almond(OPEN_H + .06f, u) * (v * 2 - 1), x = u * (OPEN_W + .06f);
        return new float[]{x, EYE_Y + y, .48f + .42f * bulge(x, y)};
    }

    private static final Dye[] METAL = {new Dye(144, 192, 8, false)};

    /** One of the two silver scrolls the eye rests on: out of the collar, along under the frame, and round into itself. */
    private static void scroll(SpindlePen pen, int side) {
        int rise = 5, turn = 11, n = rise + turn;
        float cx = 1.92f, cy = -2.86f, r0 = .62f;
        for (int i = 0; i <= n; i++) {
            float x, y;
            if (i < rise) {                                     // from the collar's side up to where the curl begins
                float t = i / (float) rise;
                x = mix(.62f, cx + .10f, t) + .10f * (float) Math.sin(Math.PI * t);
                y = mix(-3.06f, cy - r0, (float) Math.pow(t, .8)) - .10f * (float) Math.sin(Math.PI * t);
            } else {                                            // the curl: a turn and a half, growing small
                float t = (i - rise) / (float) turn;
                double angle = -Math.PI / 2 + t * 2.7 * Math.PI;
                float r = r0 * (1 - .74f * t);
                x = cx + .10f * (1 - t) + r * (float) Math.cos(angle);
                y = cy + r * (float) Math.sin(angle);
            }
            pen.line[i][0] = side * x;
            pen.line[i][1] = y;
            pen.line[i][2] = 0;
            pen.wide[i] = i < rise ? mix(.25f, .19f, i / (float) rise) : mix(.19f, .10f, (i - rise) / (float) turn);
            pen.dye[i] = 0;
        }
        pen.wide[n] = .15f;                                     // it ends in a bead
        pen.cord(n + 1, METAL, 0);
    }

    /** The hook the thread is led through, on top of the frame. */
    private static void hook(SpindlePen pen) {
        int n = 9;
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            double angle = Math.PI / 2 + Math.max(0, t - .28) / .72 * 1.45 * Math.PI;
            boolean stem = t < .28f;
            pen.line[i][0] = stem ? 0 : .30f - .30f * (float) Math.sin(angle);
            pen.line[i][1] = stem ? mix(EYE_Y - FRAME_H + .1f, EYE_Y - FRAME_H - .42f, t / .28f) : EYE_Y - FRAME_H - .42f + .34f * (float) Math.cos(angle);
            pen.line[i][2] = 0;
            pen.wide[i] = mix(.20f, .07f, t);
            pen.dye[i] = 0;
        }
        pen.cord(n + 1, METAL, 9);
    }

    // ---- the lids

    /** How far the lids are apart this frame (0 .. 1.2): how open the eye is, but for its blinking. */
    static float apart(Look look, float age) {
        float open = look.open();
        if (open <= 0) return 0;
        float shut = Math.max(Math.max(passing(look.gather()), passing(look.weave())), passing(look.judge()));
        return open * (1 - Math.max(shut, blink(age) * Math.min(1, open)));
    }

    /** 1 at the moment a woman's lead is half come or half gone: the eye is shut while its iris changes. */
    private static float passing(float lead) {
        float t = 4 * lead * (1 - lead);
        return smooth(.45f, .96f, t);
    }

    /** A blink now and then: 0 open .. 1 shut. */
    static final float BLINK_EVERY = 130, BLINK_LASTS = 7;

    static float blink(float age) {
        int turn = (int) Math.floor(age / BLINK_EVERY);
        float t = (age - turn * BLINK_EVERY - BLINK_EVERY * (.35f + .5f * chance(turn + 5000))) / BLINK_LASTS;
        return t <= 0 || t >= 1 ? 0 : smooth(0, .35f, t) * (1 - smooth(.5f, 1, t));
    }

    private static float seam(float u) {
        return SEAM * (1 - u * u) * (1 - .25f * u * u);
    }

    /** Where the edge of the upper (half -1) or lower (1) lid is at u, from the eye's middle. */
    private static float edge(float u, int half, float apart, float gazeY) {
        float wide = almond(OPEN_H, u);
        float drawn = half * wide * (half < 0 ? UPPER_OPEN : LOWER_OPEN) + .16f * gazeY * (1 - u * u);
        return mix(seam(u), drawn, apart);
    }

    /** The lid's carving from the frame (0) to its edge (1): share of the way, how far it stands proud. */
    private static final float[][] FOLDS = {{0, 0}, {.15f, .09f}, {.27f, -.04f}, {.42f, .06f}, {.68f, .10f}, {.92f, .11f}, {1, .05f}};

    /** How high the ball's front stands under a shut lid: you can see it look about under there. */
    private static final float UNDER = .16f, UNDER_WIDE = .85f;

    private static float[] onLid(Look look, float u, int half, float apart, int row) {
        float gazeY = look.gazeY();
        float along = FOLDS[row][0], top = half * almond(OPEN_H, u), y = mix(top, edge(u, half, apart, gazeY), along), x = u * OPEN_W;
        float proud = FOLDS[row][1] * (1 - Math.abs(u) * .8f) * (1 + .9f * Math.min(1, apart)) + (half < 0 ? .05f * along * (1 - u * u) : 0);
        float dx = x - look.gazeX() * LOOK_ASIDE, dy = y - gazeY * LOOK_UP;
        proud += UNDER * (1 - Math.min(1, apart)) * (float) Math.exp(-(dx * dx + dy * dy) / UNDER_WIDE);
        return new float[]{x, EYE_Y + y, lid(x, y) - proud};
    }

    // ---- drawing

    static void eye(SpindlePen pen) {
        Look look = pen.look;
        float apart = apart(look, pen.age);
        if (apart > .004f) {
            ball(pen);
            iris(pen);
        }
        lids(pen, apart);
        if (pen.fine) stitches(pen, apart);
    }

    /**
     * How far over the ball its light, the iris, the iris's light and the wet spot lie (pixels): each under the lids, and further apart
     * from far off, where the game can no longer tell which of two things so close is in front.
     */
    private static final float LIGHT = .015f, IRIS_AT = .03f, IRIS_LIGHT = .045f, WET = .07f, FAR_OFF = 3;

    private static float over(SpindlePen pen, float by) {
        return pen.fine ? by : by * FAR_OFF;
    }

    private static void ball(SpindlePen pen) {
        float light = over(pen, LIGHT);
        for (int i = 0; i < BALL_X; i++)
            for (int j = 0; j < BALL_Y; j++) {
                float x0 = OPEN_W * (2f * i / BALL_X - 1), x1 = OPEN_W * (2f * (i + 1) / BALL_X - 1);
                float y0 = OPEN_H * (2f * j / BALL_Y - 1), y1 = OPEN_H * (2f * (j + 1) / BALL_Y - 1);
                // corners the frame doesn't hide are left out
                float near = Math.min(Math.abs(x0), Math.abs(x1)) / OPEN_W, low = Math.min(Math.abs(y0), Math.abs(y1));
                if (y0 * y1 > 0 && low > almond(OPEN_H, near)) continue;
                pen.quad(pen.lit, cell(BALL, i, j), onBall(x0, y0, 0), onBall(x1, y0, 0), onBall(x1, y1, 0), onBall(x0, y1, 0), 0, 0, -1);
                // the moon is in it: it can be seen in the dark
                pen.quad(pen.glow, cell(BALL_LIGHT, i, j), onBall(x0, y0, light), onBall(x1, y0, light), onBall(x1, y1, light), onBall(x0, y1, light), 0, 0, -1);
            }
    }

    private static QuadMesh.Rect cell(QuadMesh.Rect zone, int i, int j) {
        return QuadMesh.rect(zone.u() + zone.width() * i / BALL_X, zone.v() + zone.height() * j / BALL_Y, zone.width() / BALL_X, zone.height() / BALL_Y);
    }

    private static float[] onBall(float x, float y, float out) {
        return new float[]{x, EYE_Y + y, ball(x, y) - out};
    }

    /** Which face the iris shows: 0 nobody's, 1 the Gatherer's, 2 the Weaver's, 3 the Judge's. */
    static int iris(Look look) {
        return look.gather() > .5f ? 1 : look.weave() > .5f ? 2 : look.judge() > .5f ? 3 : 0;
    }

    private static void iris(SpindlePen pen) {
        QuadMesh.Rect zone = IRIS[iris(pen.look)];
        float cx = pen.look.gazeX() * LOOK_ASIDE, cy = pen.look.gazeY() * LOOK_UP, cell = 2 * IRIS_RADIUS / IRIS_CELLS, spot = zone.width() / IRIS_CELLS;
        float at = over(pen, IRIS_AT), light = over(pen, IRIS_LIGHT), wet = over(pen, WET);
        for (int i = 0; i < IRIS_CELLS; i++)
            for (int j = 0; j < IRIS_CELLS; j++) {
                float x0 = cx - IRIS_RADIUS + cell * i, y0 = cy - IRIS_RADIUS + cell * j, x1 = x0 + cell, y1 = y0 + cell;
                QuadMesh.Rect rect = QuadMesh.rect(zone.u() + spot * i, zone.v() + spot * j, spot, spot);
                // painted into both: in 'lit' it covers the white, in 'glow' it shines
                pen.quad(pen.lit, rect, onBall(x0, y0, at), onBall(x1, y0, at), onBall(x1, y1, at), onBall(x0, y1, at), 0, 0, -1);
                pen.quad(pen.glow, rect, onBall(x0, y0, light), onBall(x1, y0, light), onBall(x1, y1, light), onBall(x0, y1, light), 0, 0, -1);
            }
        // a wet light on it that stays where it is while the eye moves
        float s = .30f, x = -.42f + cx * .35f, y = -.42f + cy * .35f;
        pen.quad(pen.glow, GLINT, onBall(x - s, y - s, wet), onBall(x + s, y - s, wet), onBall(x + s, y + s, wet), onBall(x - s, y + s, wet), 0, 0, -1);
    }

    private static void lids(SpindlePen pen, float apart) {
        for (int half = -1; half <= 1; half += 2) {
            QuadMesh.Rect zone = half < 0 ? LID : LID_LOW;
            float[][] row = null;
            for (int j = 0; j <= ALONG; j++) {
                float[][] next = new float[ACROSS + 1][];
                for (int i = 0; i <= ACROSS; i++) next[i] = onLid(pen.look, -1 + 2f * i / ACROSS, half, apart, j);
                if (row != null) {
                    float v0 = FOLDS[j - 1][0], v1 = FOLDS[j][0], du = zone.width() / ACROSS;
                    for (int i = 0; i < ACROSS; i++)
                        pen.quad(pen.lit, QuadMesh.rect(zone.u() + du * i, zone.v() + zone.height() * v0, du, zone.height() * (v1 - v0)),
                                row[i], row[i + 1], next[i + 1], next[i], 0, 0, -1);
                }
                row = next;
            }
            // the lip: from the lid's edge back to the ball
            for (int i = 0; i < ACROSS; i++) {
                float[] a = row[i], b = row[i + 1];
                float[] c = {b[0], b[1], ball(b[0], b[1] - EYE_Y) + .05f}, d = {a[0], a[1], ball(a[0], a[1] - EYE_Y) + .05f};
                pen.quad(pen.lit, QuadMesh.rect(LIP.u() + LIP.width() * i / ACROSS, LIP.v(), LIP.width() / ACROSS, LIP.height()), a, b, c, d,
                        0, -half, 0);
            }
        }
    }

    // ---- the stitches

    private static final int STITCHES = 7, STITCH_POINTS = 6;
    private static final Dye[] THREAD = {new Dye(24, 192, 8, false)}, TORN = {new Dye(72, 192, 8, true)};
    /** How thick a stitch is, how far over and under the seam it goes, and how far its ends spread, as lashes do. */
    private static final float STITCH_WIDE = .088f, STITCH_UP = .20f, STITCH_DOWN = .46f, STITCH_SPREAD = .30f;

    /** How open the eye is when stitch 'i' tears: the middle ones first. */
    static float tears(int i) {
        return .10f + .035f * Math.abs(i - STITCHES / 2) + .05f * chance(i + 700);
    }

    private static void stitches(SpindlePen pen, float apart) {
        float torn = pen.look.open(), gaze = pen.look.gazeY();     // a blink doesn't mend them
        for (int i = 0; i < STITCHES; i++) {
            float u = -.74f + 1.48f * i / (STITCHES - 1), low = u + STITCH_SPREAD * u;
            float up = u + .04f * (chance(i + 710) - .5f), at = tears(i), hang = smooth(at, at + .22f, torn);
            float[] from = anchor(up, -1, apart, gaze, STITCH_UP), to = anchor(low, 1, apart, gaze, STITCH_DOWN + .12f * (chance(i + 740) - .5f));
            if (hang <= 0) {
                // whole: over the seam, drawn flat as the lids part
                float strain = smooth(0, at, torn);
                for (int k = 0; k < STITCH_POINTS; k++) {
                    float t = k / (STITCH_POINTS - 1f), high = (float) Math.sin(Math.PI * t);
                    for (int n = 0; n < 3; n++) pen.line[k][n] = mix(from[n], to[n], t);
                    pen.line[k][2] -= .04f + (.15f - .07f * strain) * high;
                    pen.wide[k] = STITCH_WIDE * (k == 0 ? .8f : 1.15f - .75f * t * t) * (1 - .2f * strain * high);
                    pen.dye[k] = 0;
                }
                pen.cord(STITCH_POINTS, THREAD, 5 * i);
                continue;
            }
            // torn: the longer end curls up from the upper lid, the shorter one hangs from the lower
            lash(pen, from, -1, mix(.34f, .74f + .26f * chance(i + 720), hang), u, hang, i);
            lash(pen, to, 1, mix(.45f, .22f + .12f * chance(i + 730), hang), u, hang, i + 20);
        }
    }

    /** Where a stitch goes into a lid: so far from the seam, on the lid as it lies now. */
    private static float[] anchor(float u, int half, float apart, float gaze, float off) {
        u = Math.max(-.97f, Math.min(.97f, u));
        float shut = edge(u, half, 0, 0), frame = half * almond(OPEN_H, u), room = Math.abs(frame - shut);
        float share = Math.min(.8f, off / Math.max(.05f, room));    // the thread goes through the wood: it keeps its place on the lid
        float y = mix(edge(u, half, apart, gaze), frame, share), x = u * OPEN_W;
        return new float[]{x, EYE_Y + y, lid(x, y) - .09f - .05f * Math.min(1, apart)};
    }

    /** A torn end, as a lash: out from the lid first, then away from the eye. 'curl' 0..1: how far it has curled. */
    private static void lash(SpindlePen pen, float[] from, int half, float length, float u, float curl, int seed) {
        float sway = .12f * (float) Math.sin(pen.age * .05f + seed * 1.7f);
        for (int k = 0; k < STITCH_POINTS; k++) {
            float t = k / (STITCH_POINTS - 1f);
            pen.line[k][0] = from[0] + (u * .60f + sway * t) * length * t;
            pen.line[k][1] = from[1] + half * length * (1.02f * t * t * curl - .30f * t * (1 - .4f * curl));
            pen.line[k][2] = from[2] - length * (.80f * t - .25f * t * t);
            pen.wide[k] = STITCH_WIDE * (1.05f - .80f * t);
            pen.dye[k] = 0;
        }
        pen.cord(STITCH_POINTS, curl > .5f ? TORN : THREAD, seed * 3);      // loose thread shines
    }
}
