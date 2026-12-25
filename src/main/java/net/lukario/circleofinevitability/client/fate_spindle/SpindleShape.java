package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.client.uniqueness.HandPlace;
import net.lukario.circleofinevitability.client.uniqueness.HandPlace.Turn;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * The Fate Spindle as faces, in model pixels (16 to a block, y down, front -z, as HandGear shapes are). Plain Java, no game
 * classes, so tools/tests/FateSpindleShapeTest can check it and tools/model_gen/fate_spindle/preview.py can draw it
 * without the game.
 *
 * What it is: a drop spindle, twenty pixels tall. From the top:
 *   - The eye (SpindleEye): an almond eye carved of violin wood in a frame of silver, on two silver scrolls. Its lids are
 *     sewn shut with the spindle's own thread; unsealed, the stitches tear and the lids open on a moonlit iris.
 *   - The shaft (here): slim, a little crooked, dark violin wood between silver ferrules. The hand holds it under the eye.
 *   - The cop and the threads (SpindleThread): pale thread wound over itself at a slant, every strand its own; unsealed they
 *     come loose and float as if under water. What each of the three women does to them is there too.
 *   - The whorl (here): a turned disc with a silver rim and eight pins, which turns by itself once the eye is open.
 *   - The tip (here): a spike of near-black iron; while the Judge leads it is drawn out into a blade.
 *   - How it changes (SpindleMotion): eases from one look to the next, for each holder.
 * spindle(...) writes everything lit by the world into 'lit' and what shines by itself (the iris, loose threads, glints)
 * into 'glow', drawn full bright after it. Everything in 'lit' is solid (its texture is there or not, never half), so the
 * game has nothing to sort wrong.
 *
 * Its own space: the middle of the grip is the origin, the axis is y, the eye is up (-y) and looks to the front (-z). Angles go
 * round the axis from +x toward +z, so the front is at -90 degrees; the outer side, away from the holder, is at 180.
 *
 * The texture is textures/item/fate_spindle_model.png (256 x 256), painted by
 * tools/model_gen/fate_spindle/spindle.py; the zones below must match its ZONES.
 */
public final class SpindleShape {

    public static final int TEXTURE_WIDTH = 256, TEXTURE_HEIGHT = 256;

    // the body's zones; SpindleEye and SpindleThread hold their own
    static final QuadMesh.Rect COP = QuadMesh.rect(0, 0, 128, 48), WHORL = QuadMesh.rect(128, 0, 128, 48),
            SHAFT = QuadMesh.rect(0, 48, 32, 96), SILVER = QuadMesh.rect(96, 96, 32, 16), STUD = QuadMesh.rect(96, 112, 8, 8),
            IRON = QuadMesh.rect(0, 144, 32, 48), EDGE_RED = QuadMesh.rect(32, 144, 8, 48), EDGE_COLD = QuadMesh.rect(40, 144, 8, 48);

    /** Where it begins and ends (y): the top of the hook over the eye, and the point of the iron. */
    public static final float TOP = -8.55f, POINT = 11.7f;
    /** The cop: where the thread begins and ends, and where it is thickest. */
    public static final float COP_FROM = 1.3f, COP_TO = 6.2f, COP_WIDEST = 1.98f;
    /** The whorl's widest radius, its middle, and the height its pins stand at. */
    public static final float WHORL_RADIUS = 3.05f, WHORL_Y = 6.65f;
    /** The pins round the whorl's rim: strings are tied to them while it is played. */
    static final int PINS = 8;
    /** How much of the cop's thread is left on it once the rest is loose. */
    private static final float FAT_LOOSE = .56f;
    /** How much longer the iron is as the Judge's blade, how much wider and how much flatter. */
    private static final float BLADE_LONGER = 1.9f, BLADE_WIDER = 1.05f, BLADE_FLATTER = .70f;

    /**
     * How the spindle looks this frame.
     *
     * @param open   0 the eye is sewn shut, 1 it is open (a little over 1 for a moment as it opens)
     * @param loose  0 all thread is wound on, 1 it floats free
     * @param gather 0..1: how much the Gatherer leads (drops of the river run down the threads)
     * @param weave  0..1: how much the Weaver leads (a small cloth grows off the cop)
     * @param judge  0..1: how much the Judge leads (one thread black, the iron a blade)
     * @param play   0..1: how taut the threads are drawn, as strings, while a fate is played
     * @param spun   how far the whorl has turned (degrees)
     * @param run    how far the glints and drops have run along the threads, in all (pixels), so that a change of speed never makes
     *               them jump
     * @param gazeX  where the eye looks: -1 .. 1, to its own left (-x) and right
     * @param gazeY  -1 up .. 1 down
     */
    public record Look(float open, float loose, float gather, float weave, float judge, float play, float spun, float run,
                       float gazeX, float gazeY) {
        /** Sewn shut, wound tight, at rest. */
        public static final Look SEALED = new Look(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        public Look {
            open = clean(open, 0, 1.2f);
            loose = clean(loose, 0, 1.1f);
            gather = clean(gather, 0, 1);
            weave = clean(weave, 0, 1);
            judge = clean(judge, 0, 1);
            play = clean(play, 0, 1);
            spun = Float.isFinite(spun) ? spun : 0;
            run = Float.isFinite(run) ? run : 0;
            gazeX = clean(gazeX, -1, 1);
            gazeY = clean(gazeY, -1, 1);
        }

        private static float clean(float value, float low, float high) {
            return Float.isNaN(value) ? low < 0 ? 0 : low : Math.max(low, Math.min(high, value));
        }
    }

    private SpindleShape() {}

    /** The whole spindle as it looks at 'age' (ticks), put where 'place' says, with everything on it. */
    public static void spindle(QuadMesh lit, QuadMesh glow, HandPlace place, float age, Look look) {
        spindle(lit, glow, place, age, look, true, false);
    }

    /**
     * As above. 'fine' false leaves out what can't be seen from far off (stitches, glints, blurs). 'flip' mirrors it left to
     * right in its own space: the threads that reach outward then reach to +x (your own view, where that is the outer side).
     */
    public static void spindle(QuadMesh lit, QuadMesh glow, HandPlace place, float age, Look look, boolean fine, boolean flip) {
        if (look == null) look = Look.SEALED;
        SpindlePen pen = new SpindlePen(lit, glow, place, age, look, fine, flip);
        for (Face face : BODY) face.draw(pen);
        double spun = Math.toRadians(wrap(look.spun(), 360));
        float c = (float) Math.cos(spun), s = (float) Math.sin(spun);
        for (Face face : DISC) pen.turned(lit, face, c, s);
        iron(pen);
        SpindleEye.eye(pen);
        SpindleThread.threads(pen);
    }

    // ---- the body, built once

    /** One face in the spindle's own space, looking toward (fx, fy, fz). */
    record Face(float[] a, float[] b, float[] c, float[] d, QuadMesh.Rect rect, float fx, float fy, float fz) {
        void draw(SpindlePen pen) {
            draw(pen, pen.lit);
        }

        void draw(SpindlePen pen, QuadMesh mesh) {
            pen.quad(mesh, rect, a, b, c, d, fx, fy, fz);
        }
    }

    // outlines for the lathe: radius, height, row of the zone. Down the outside of the thing, so that its faces look out

    /** The collar under the eye: two beads and a waist between them. */
    private static final float[][] COLLAR = {
            {.30f, -3.60f, 0}, {.60f, -3.52f, 1}, {.86f, -3.34f, 3}, {.86f, -3.16f, 5}, {.60f, -3.00f, 7}, {.55f, -2.74f, 9},
            {.70f, -2.62f, 11}, {.70f, -2.44f, 13}, {.52f, -2.32f, 14}, {.40f, -2.30f, 16}};
    /** A thin ring where the thread begins, so that it can't slip up the shaft. */
    private static final float[][] RING = {{.40f, .92f, 0}, {.58f, .98f, 3}, {.62f, 1.10f, 6}, {.58f, 1.22f, 10}, {.40f, 1.28f, 12}};
    /** The ferrule that holds the iron. */
    private static final float[][] FERRULE = {
            {.40f, 7.62f, 0}, {.64f, 7.68f, 1}, {.72f, 7.84f, 3}, {.62f, 8.00f, 6}, {.56f, 8.30f, 10}, {.66f, 8.42f, 12}, {.66f, 8.56f, 14},
            {.46f, 8.64f, 16}};
    /** The whorl: a sunk top with letters round it, a bead, a rim of wood with a silver cord let into it, a stepped underside. */
    private static final float[][] WHORL_SIDE = {
            {.40f, 6.04f, 0}, {1.30f, 6.16f, 6}, {1.42f, 6.24f, 7}, {2.36f, 6.27f, 15}, {2.48f, 6.13f, 16}, {2.72f, 6.12f, 18}, {2.92f, 6.24f, 20},
            {3.02f, 6.44f, 22}, {3.05f, 6.50f, 23}, {3.05f, 6.80f, 26}, {3.02f, 6.86f, 27}, {2.86f, 7.08f, 30}, {2.30f, 7.22f, 34}, {2.20f, 7.36f, 36},
            {1.30f, 7.48f, 42}, {1.16f, 7.66f, 44}, {.42f, 7.74f, 48}};
    private static final int WHORL_SIDES = 24;

    /** The shaft's corners round, and how far it wanders from the axis (pixels): it was a branch once. */
    private static final int SHAFT_SIDES = 8;
    private static final float WANDER = .055f;
    /** How many faces of the shaft's length lie in one row (pixels); the zone's rows count from the collar. */
    private static final float SHAFT_ROW = .56f, SHAFT_FROM = -2.6f, SHAFT_DENSITY = 8;

    static float shaftRadius(float y) {
        return .44f + .028f * (float) Math.sin(y * 1.9 + .8) + .016f * (float) Math.sin(y * 4.7);
    }

    private static List<Face> body() {
        List<Face> faces = new ArrayList<>();
        turned(faces, SILVER, COLLAR, 12);
        turned(faces, SILVER, RING, 10);
        turned(faces, SILVER, FERRULE, 10);
        shaft(faces, SHAFT_FROM, COP_FROM + .7f);
        shaft(faces, 7.5f, 7.9f);
        SpindleEye.frame(faces);
        return List.copyOf(faces);
    }

    private static List<Face> disc() {
        List<Face> faces = new ArrayList<>();
        turned(faces, WHORL, WHORL_SIDE, WHORL_SIDES);
        for (int i = 0; i < PINS; i++) pin(faces, 2 * Math.PI * (i + .5) / PINS);
        return List.copyOf(faces);
    }

    /** A shape turned on a lathe round the axis; 'rect' wraps once round it. */
    static void turned(List<Face> faces, QuadMesh.Rect rect, float[][] outline, int sides) {
        for (int i = 0; i + 1 < outline.length; i++) {
            float[] p = outline[i], q = outline[i + 1];
            float out = q[1] - p[1], up = p[0] - q[0], du = rect.width() / sides;
            for (int j = 0; j < sides; j++) {
                double a = 2 * Math.PI * j / sides, b = 2 * Math.PI * (j + 1) / sides, mid = (a + b) / 2;
                faces.add(new Face(round(a, p[0], p[1]), round(b, p[0], p[1]), round(b, q[0], q[1]), round(a, q[0], q[1]),
                        QuadMesh.rect(rect.u() + du * j, rect.v() + p[2], du, q[2] - p[2]),
                        out * (float) Math.cos(mid), up, out * (float) Math.sin(mid)));
            }
        }
    }

    /** The bare wood from y0 down to y1. */
    private static void shaft(List<Face> faces, float y0, float y1) {
        int rows = Math.max(1, Math.round((y1 - y0) / SHAFT_ROW));
        float high = (y1 - y0) / rows, du = SHAFT.width() / SHAFT_SIDES;
        for (int i = 0; i < rows; i++) {
            float a = y0 + high * i, b = a + high;
            for (int j = 0; j < SHAFT_SIDES; j++) {
                double mid = 2 * Math.PI * (j + .5) / SHAFT_SIDES;
                faces.add(new Face(bark(j, a), bark(j + 1, a), bark(j + 1, b), bark(j, b),
                        QuadMesh.rect(SHAFT.u() + du * j, SHAFT.v() + (a - SHAFT_FROM) * SHAFT_DENSITY, du, high * SHAFT_DENSITY),
                        (float) Math.cos(mid), 0, (float) Math.sin(mid)));
            }
        }
    }

    private static float[] bark(int j, float y) {
        double angle = 2 * Math.PI * (j % SHAFT_SIDES) / SHAFT_SIDES;
        // one side of it swells a little here, another there, as whittled wood does
        float r = shaftRadius(y) * (1 + .05f * (float) Math.sin(angle * 2 + y * 1.3));
        return new float[]{r * (float) Math.cos(angle) + WANDER * (float) Math.sin(y * .95), y,
                r * (float) Math.sin(angle) + WANDER * (float) Math.cos(y * 1.25)};
    }

    /** A silver pin on the whorl's rim. */
    private static void pin(List<Face> faces, double angle) {
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle), y = WHORL_Y, w = .13f, tall = .17f, r0 = WHORL_RADIUS - .1f, r1 = WHORL_RADIUS + .19f;
        float[][] in = new float[4][], out = new float[4][];
        for (int k = 0; k < 4; k++) {
            float across = k == 0 || k == 3 ? -w : w, up = k < 2 ? -tall : tall;
            in[k] = new float[]{c * r0 - s * across, y + up, s * r0 + c * across};
            out[k] = new float[]{c * r1 - s * across * .6f, y + up * .6f, s * r1 + c * across * .6f};
        }
        faces.add(new Face(out[0], out[1], out[2], out[3], STUD, c, 0, s));
        for (int k = 0; k < 4; k++) {
            int l = (k + 1) % 4;
            float across = (k == 1 ? 1 : k == 3 ? -1 : 0), up = k == 0 ? -1 : k == 2 ? 1 : 0;
            faces.add(new Face(in[k], in[l], out[l], out[k], STUD, -s * across, up, c * across));
        }
    }

    // after every table they are built from
    private static final List<Face> BODY = body(), DISC = disc();

    // ---- what changes its shape

    /** The iron: half its width (x), half its depth (z) and its height, from the ferrule to the point. */
    private static final float[][] SPIKE = {{.42f, 8.50f}, {.56f, 8.84f}, {.40f, 9.66f}, {0, POINT}};

    /** The iron at the bottom: a four-edged spike, drawn out wide, flat and long while the Judge leads. */
    private static void iron(SpindlePen pen) {
        float judge = smooth(0, 1, pen.look.judge()), wider = 1 + BLADE_WIDER * judge, flatter = 1 - BLADE_FLATTER * judge;
        float[][][] rings = new float[SPIKE.length][4][];
        for (int i = 0; i < SPIKE.length; i++) {
            float t = i / (float) (SPIKE.length - 1), y = SPIKE[i][1] + BLADE_LONGER * judge * t * t, r = SPIKE[i][0];
            // the blade keeps its shoulders narrow and swells below them
            float x = r * (i == 0 ? 1 + .1f * judge : wider * (1 + .28f * judge * (i == 2 ? 1 : 0))), z = r * (i == 0 ? 1 - .3f * judge : flatter);
            rings[i][0] = new float[]{x, y, 0};
            rings[i][1] = new float[]{0, y, z};
            rings[i][2] = new float[]{-x, y, 0};
            rings[i][3] = new float[]{0, y, -z};
        }
        float high = IRON.height() / (SPIKE.length - 1), du = IRON.width() / 4;
        for (int i = 0; i + 1 < rings.length; i++)
            for (int k = 0; k < 4; k++) {
                float[] a = rings[i][k], b = rings[i][(k + 1) % 4], c = rings[i + 1][(k + 1) % 4], d = rings[i + 1][k];
                // the sharp edges (+x and -x) lie on the zone's left side, the ridge on its right
                boolean sharp = k % 2 == 0;
                QuadMesh.Rect rect = QuadMesh.rect(IRON.u() + (sharp ? 0 : 2 * du), IRON.v() + high * i, sharp ? 2 * du : -2 * du, high);
                rect = sharp ? rect : QuadMesh.rect(IRON.u() + 2 * du, IRON.v() + high * i, -2 * du, high);
                pen.quad(pen.lit, rect, a, b, c, d, a[0] + b[0], 0, a[2] + b[2]);
            }
        if (judge < .05f) return;
        // its two edges: a cold line, and along it the muted red of a cut
        for (int side = 0; side < 2; side++) {
            for (int i = 1; i + 1 < rings.length; i++) {
                float[] p = rings[i][side * 2], q = rings[i + 1][side * 2];
                float w = .10f * judge, e = i + 2 == rings.length ? .02f : w, out = side == 0 ? 1 : -1, v = high * i;
                float[] a = {p[0] + out * .02f, p[1], 0}, d = {q[0] + out * .02f, q[1], 0}, b = {p[0] - out * w * 2.4f, p[1], 0},
                        c = {q[0] - out * e * 2.4f, q[1], 0};
                for (int face = -1; face <= 1; face += 2) {     // laid over the slope toward the ridge, front and back
                    float rise = .035f + SPIKE[i][0] * flatter * .10f;
                    b[2] = face * (rise + .03f);
                    c[2] = face * (.03f + .02f);
                    a[2] = d[2] = face * .02f;
                    pen.quad(pen.glow, QuadMesh.rect(EDGE_RED.u(), EDGE_RED.v() + v, EDGE_RED.width(), high), a, b, c, d, 0, 0, face);
                }
            }
        }
    }

    /** How thick what is left of the cop is: 1 wound full, less while its thread is loose. */
    static float fat(Look look) {
        return mix(1, FAT_LOOSE, Math.min(1, look.loose()));
    }

    /** The cop's outline: height, radius. */
    private static final float[] COP_AT = {1.3f, 1.7f, 2.4f, 3.2f, 4.0f, 4.7f, 5.35f, 5.85f, 6.2f};
    private static final float[] COP_R = {.60f, .86f, 1.20f, 1.55f, 1.84f, 1.98f, 1.93f, 1.66f, 1.36f};

    /** The cop's radius at this height, when it is so fat (0..1). */
    static float copRadius(float y, float fat) {
        int i = 0;
        while (i < COP_AT.length - 2 && y > COP_AT[i + 1]) i++;
        float t = Math.max(0, Math.min(1, (y - COP_AT[i]) / (COP_AT[i + 1] - COP_AT[i])));
        return .46f + (mix(COP_R[i], COP_R[i + 1], t) - .46f) * fat;
    }

    private static final int CORE_SIDES = 18;
    /** How far under the threads you can count the body lies, so that they never sink into its flat faces (pixels). */
    private static final float SUNK = .045f;

    /** The thread under the thread: the cop's body, painted as many fine strands; the ones you can count lie over it. */
    static void core(SpindlePen pen) {
        float fat = fat(pen.look), du = COP.width() / CORE_SIDES;
        int rows = COP_AT.length - 1;
        float v = COP.v();
        for (int i = 0; i < rows; i++) {
            float y0 = COP_AT[i], y1 = COP_AT[i + 1], r0 = copRadius(y0, fat) - SUNK, r1 = copRadius(y1, fat) - SUNK, high = COP.height() * (y1 - y0) / (COP_TO - COP_FROM);
            for (int j = 0; j < CORE_SIDES; j++) {
                double a = 2 * Math.PI * j / CORE_SIDES, b = 2 * Math.PI * (j + 1) / CORE_SIDES, mid = (a + b) / 2;
                pen.quad(pen.lit, QuadMesh.rect(COP.u() + du * j, v, du, high), round(a, r0, y0), round(b, r0, y0), round(b, r1, y1), round(a, r1, y1),
                        (y1 - y0) * (float) Math.cos(mid), r0 - r1, (y1 - y0) * (float) Math.sin(mid));
            }
            v += high;
        }
    }

    // ---- small maths shared by the parts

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

    // ---- in the hand

    /** How big it is on the arm of someone you look at (a share of its own size: 20 pixels tall). */
    public static final float THIRD_PERSON_SCALE = .84f;
    /**
     * Where the middle of its grip is in the arm's pixels in third person: at the fist, in front of the fingers, a little to the outer
     * side; and how far its top leans outward and forward (degrees), so that the eye stands clear of the arm.
     */
    public static final float HAND_OUT = .35f, HAND_Y = 8.7f, HAND_Z = -2.55f, HAND_LEAN = 7, HAND_TIP = 5;
    /**
     * Where the middle of its grip is in your own view (blocks from your eye: right, up, toward you), its size there and how
     * it stands: turned toward the middle of the screen, its top toward you and a little outward.
     */
    public static final float VIEW_X = .70f, VIEW_Y = -.41f, VIEW_Z = -1.05f, VIEW_SCALE = .63f, VIEW_YAW = -20, VIEW_TIP = 7, VIEW_ROLL = 7;

    /**
     * Where the spindle sits in the pixels of the arm that holds it (HandGear: y down, the hand is the bottom of the arm, front
     * -z): held by the grip, standing nearly upright. A left arm's is the mirror of a right arm's.
     */
    public static HandPlace inHand(boolean rightArm, boolean slim, boolean firstPerson, float age) {
        if (!firstPerson) return HandPlace.upright(rightArm, slim, HAND_OUT, HAND_Y, HAND_Z, THIRD_PERSON_SCALE, HAND_LEAN, HAND_TIP);
        float bob = .006f * (float) Math.sin(age * .045f), sway = .8f * (float) Math.sin(age * .031f);
        return HandPlace.inView(rightArm, slim, VIEW_X, VIEW_Y + bob, VIEW_Z, VIEW_SCALE, Turn.standing(VIEW_YAW, VIEW_TIP, VIEW_ROLL + sway));
    }
}
