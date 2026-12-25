package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import static net.lukario.circleofinevitability.client.fate_spindle.LadiesAtlas.*;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.MOONLIT;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.SHADE;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.clamp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.cos;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.lerp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.mix;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.sin;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.smooth;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.tint;

/**
 * The Judge's blade in the bearer's hand while she leads: the pathway's Blade of Fate (silver edge, a back like the night with the river
 * in it), grown out of the spindle's threads. They wind round the fist that strikes, run together and are a blade; a few never made it
 * and drift behind. It is always in the arm that strikes:
 *   - the hand is empty: the blade grows straight out of the fist;
 *   - it holds a weapon: the threads wind up that weapon and the blade begins where they close over it, so whatever the bearer
 *     fights with is hers now;
 *   - it holds the spindle: the spindle, standing upright in the fist, is the blade's guard.
 * When the spindle is in the other hand, threads hang between the two.
 *
 * Plain Java, no game classes. The mesh's place is the fist: +y toward the point, +x toward the edge. BladeLook puts it on the arm.
 */
final class BladeBound {

    enum Hold { EMPTY, WEAPON, SPINDLE }

    /** From the fist to the point, and where the blade begins to be a blade (blocks), by what the hand holds. */
    static final float LONG = 1.34f, LONG_OVER = 1.62f;
    private static final float[] BEGINS = {.05f, .66f, .10f};
    /** In the bearer's own view a weapon reaches the edge of the screen: nothing would be seen beyond it, so the blade closes over all of the weapon. */
    private static final float BEGINS_OWN = .46f;
    /** How the blade is shaped: by itself, thick where it closes over the end of a weapon, thick all along. */
    private static final int PLAIN = 0, OVER = 1, SHEATH = 2;
    /** The fist's half width with the threads round it. */
    private static final float FIST = .152f;
    private static final int RED = 0xB03A4A;

    /**
     * Its place in the pixels of the arm part (y down, front -z, the hand at the foot) as rows of a 3 x 4 matrix in blocks: it lies as the game lays a
     * sword there, a little below straight ahead, its edge down.
     */
    static float[] onArm(boolean right, boolean slim) {
        float down = .17f, ahead = .985f, x = (right ? -1 : 1) * (slim ? .5f : 1) / 16f;
        return new float[]{0, 0, -1, x, ahead, down, 0, 9.3f / 16, down, -ahead, 0, -1.2f / 16};
    }

    /** Where that fist is in the arm's own blocks. */
    static float[] fist(boolean right, boolean slim) {
        return new float[]{(right ? -1 : 1) * (slim ? .5f : 1) / 16f, 9.3f / 16, -1.2f / 16};
    }

    /** How large it is in the bearer's own view. */
    static float viewSize(Hold hold) { return hold == Hold.EMPTY ? .80f : hold == Hold.WEAPON ? .62f : .74f; }

    /**
     * Its place in the bearer's own view. EMPTY: from the bare arm as the game holds it there (HandGear.bareArm). WEAPON: from the spot where the game holds an
     * item, along a sword held there. SPINDLE: in blocks from the eye (right, up, toward the viewer), out of the spindle's grip (SpindleShape.VIEW_X, _Y, _Z) and ahead.
     */
    static float[] inView(boolean right, Hold hold) {
        float side = right ? 1 : -1;
        return switch (hold) {
            case EMPTY -> frame(side, OWN_ARM_TIP, OWN_ARM_EDGE, -1f / 16, 9.6f / 16, 0);
            case WEAPON -> frame(side, new float[]{0, .94f, .34f}, new float[]{0, .34f, -.94f}, .07f, -.22f, -.08f);
            case SPINDLE -> frame(side, new float[]{-.36f, .52f, -.66f}, new float[]{-.80f, -.40f, -.20f}, .69f, -.40f, -1.07f);
        };
    }

    /** On the bare arm: the way it points and its edge, so that it goes up, ahead and inward on the screen with its flat to the eye. */
    private static final float[] OWN_ARM_TIP = {0.139f, 0.811f, -0.569f}, OWN_ARM_EDGE = {0.720f, -0.477f, -0.504f};

    /** Rows of the matrix for a blade that points along 'tip' with its edge about toward 'edge', mirrored for the left hand. */
    private static float[] frame(float side, float[] tip, float[] edge, float x, float y, float z) {
        float tx = tip[0] * side, ty = tip[1], tz = tip[2], l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        tx /= l;
        ty /= l;
        tz /= l;
        float ex = edge[0] * side, ey = edge[1], ez = edge[2], dot = ex * tx + ey * ty + ez * tz;
        ex -= tx * dot;
        ey -= ty * dot;
        ez -= tz * dot;
        l = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
        ex /= l;
        ey /= l;
        ez /= l;
        return new float[]{ex, tx, ey * tz - ez * ty, x * side, ey, ty, ez * tx - ex * tz, y, ez, tz, ex * ty - ey * tx, z};
    }

    private BladeBound() {}

    /**
     * Draws it. age: a smooth clock in ticks. grown: 0 nothing, 1 all of it. cut: 1 at a blow, 0 a moment later. other: where the hand with the spindle is,
     * camera-relative, or null. own: in the bearer's own view (no coils over the view, threads lead out of it). world: how light it is there, 0..1.
     */
    static void draw(LiveMesh solid, LiveMesh soft, LiveMesh glow, Hold hold, float age, float grown, float cut, float[] other, boolean own, float world) {
        if (grown <= .01f) return;
        boolean weapon = hold == Hold.WEAPON;
        float from = weapon && own ? BEGINS_OWN : BEGINS[hold.ordinal()], to = hold == Hold.WEAPON ? LONG_OVER : LONG, reach = lerp(smooth(0, 1, grown), 0, to + .15f);
        blade(solid, glow, from, to, reach, age, cut, smooth(.2f, .8f, grown), weapon ? own ? SHEATH : OVER : PLAIN);
        threads(soft, glow, hold, from, to, reach, age, cut, own, smooth(0, .4f, grown), world);
        if (other != null) between(soft, other, age, smooth(0, .5f, grown), world);
    }

    /** Half the width of the blade toward its edge and toward its back, and how far it leans back, so far (0..1) along it. */
    private static float edge(float q) { return q > .86f ? .060f * (float) Math.sqrt(Math.max(0, 1 - sq((q - .86f) / .14f))) : lerp(q, .052f, .060f) * smooth(-.02f, .05f, q); }

    private static float back(float q) { return lerp(q, .048f, .031f) * smooth(1, .88f, q) * smooth(-.02f, .05f, q); }

    private static float bend(float q) { return -.075f * q * q + .012f * q; }

    /**
     * A section through it, so far (0..1) along, into CUT: its middle, how far the edge, the bevel, the ridge and the back lie from it, and how thick it is (half) at the
     * bevel, the ridge and the back. Where it closes over a weapon it is thicker and wider than that is, or the weapon would show through it.
     */
    private static void section(float q, int shape) {
        float wider = shape == PLAIN ? 1 : shape == OVER ? 1 + .85f * smooth(.60f, .22f, q) : 2.2f, slim = .0125f * smooth(1.01f, .7f, q);
        float thick = shape == PLAIN ? slim : shape == OVER ? slim + .0235f * smooth(.62f, .28f, q) : slim + .029f * smooth(1.02f, .90f, q);
        CUT[MID] = shape == SHEATH ? 0 : -.075f * q * q + .012f * q;
        CUT[EDGE] = edge(q) * wider;
        CUT[BEVEL] = CUT[EDGE] * (shape == PLAIN ? .56f : .76f);
        CUT[RIDGE] = CUT[EDGE] * .12f;
        CUT[BACK] = shape == SHEATH ? .112f * smooth(1, .90f, q) * smooth(-.02f, .05f, q) : back(q) * wider;
        CUT[THICK_BEVEL] = thick * (shape == PLAIN ? .46f : .92f);
        CUT[THICK] = thick;
        CUT[THICK_BACK] = thick * (shape == PLAIN ? .42f : .90f);
    }

    private static final int MID = 0, EDGE = 1, BEVEL = 2, RIDGE = 3, BACK = 4, THICK_BEVEL = 5, THICK = 6, THICK_BACK = 7;
    private static final float[] CUT = new float[8], XS = new float[5], ZS = new float[5], US = {0, .22f, .55f, .80f, 1};

    private static void blade(LiveMesh m, LiveMesh glow, float from, float to, float reach, float age, float cut, float alpha, int shape) {
        int rows = 13;
        for (int side = 1; side >= -1; side -= 2) {
            m.grid(rows, 5);
            for (int r = 0; r < rows; r++) {
                float q = r / (rows - 1f), y = lerp(q, from, to), shown = smooth(reach, reach - .10f, y), k = lerp(shown, .25f, 1);
                section(q, shape);
                XS[0] = CUT[MID] - CUT[BACK] * k;
                XS[1] = CUT[MID] - CUT[BACK] * k * .55f;
                XS[2] = CUT[MID] + CUT[RIDGE] * k;
                XS[3] = CUT[MID] + CUT[BEVEL] * k;
                XS[4] = CUT[MID] + CUT[EDGE] * k;
                ZS[0] = CUT[THICK_BACK] * k;
                ZS[1] = CUT[THICK] * k;
                ZS[2] = CUT[THICK] * k * .92f;
                ZS[3] = CUT[THICK_BEVEL] * k;
                ZS[4] = 0;
                for (int c = 0; c < 5; c++) {
                    int i = side > 0 ? c : 4 - c;
                    m.point(rows - 1 - r, c, XS[i], y, ZS[i] * side, BLADE.u(US[i]), BLADE.v(1 - q), tint(0xFFFFFF, 1, alpha * (shown <= 0 ? 0 : clamp(shown * 1.4f))));
                }
            }
            m.sheet(false, LiveMesh.FRONT);
        }
        m.grid(rows, 2);                                                                      // the narrow back
        for (int r = 0; r < rows; r++) {
            float q = r / (rows - 1f), y = lerp(q, from, to), shown = smooth(reach, reach - .10f, y), k = lerp(shown, .25f, 1);
            section(q, shape);
            for (int c = 0; c < 2; c++) m.point(rows - 1 - r, c, CUT[MID] - CUT[BACK] * k, y, (c == 0 ? -1 : 1) * CUT[THICK_BACK] * k, BLACK.u(c), BLACK.v(q), tint(0xFFFFFF, 1, shown <= 0 ? 0 : alpha));
        }
        m.sheet(false, LiveMesh.FRONT);
        // moonlight along the edge, red for as long as a cut is fresh
        for (int pass = 0; pass < 2; pass++) {
            glow.strand(9);
            for (int i = 0; i < 9; i++) {
                float q = i / 8f, y = lerp(q, from + .03f, to), shown = smooth(reach, reach - .1f, y);
                section(q, shape);
                glow.knot(i, CUT[MID] + CUT[EDGE] * .96f, y, 0, pass == 0 ? .022f : .10f, tint(mix(MOONLIT, RED, cut * .75f), 1, alpha * shown * (pass == 0 ? .55f + .4f * cut : .12f + .30f * cut) * smooth(0, .12f, q)));
            }
            sew(glow, SOFT);
        }
        float run = age * .009f % 1.5f;
        if (run >= 1 || reach <= to) return;
        section(run, shape);
        LadiesAtlas.disc(glow, CUT[MID] + CUT[EDGE] * .9f, lerp(run, from, to), 0, .20f, GLINT, tint(0xFFFFFF, 1, .9f * sin((float) Math.PI * run)));
    }

    private static void threads(LiveMesh soft, LiveMesh glow, Hold hold, float from, float to, float reach, float age, float cut, boolean own, float alpha, float world) {
        float light = lerp(world, .60f, 1);
        // they go up what it grows on, turning, and lose themselves in the blade
        int n = hold == Hold.WEAPON ? 9 : 7;
        float end = from + (hold == Hold.WEAPON ? .42f : .52f);
        for (int i = 0; i < n; i++) {
            float turn = i * TAU / n + .3f * i, long_ = end * (.72f + .28f * ((i * .618f) % 1)), wraps = hold == Hold.WEAPON ? 3.1f : 1.7f;
            soft.strand(20);
            for (int j = 0; j < 20; j++) {
                float q = j / 19f, y = Math.min(q * long_, reach), a = turn + q * wraps * TAU - age * .012f;
                float wide = hold == Hold.WEAPON ? lerp(smooth(0, from, y), .085f, .060f) * smooth(end + .05f, from * .8f, y) + .02f : lerp(smooth(0, .16f, y), hold == Hold.SPINDLE ? .085f : .092f, .050f) * lerp(smooth(.2f, end, y), 1, .85f);
                float x = sin(a) * wide * (1 + .1f * sin(age * .06f + i)) + bend(clamp((y - from) / (to - from))), z = cos(a) * wide * (y > from ? .55f : .9f);
                soft.knot(j, x, y, z, .0105f, tint(i % 4 == 1 ? 0x3A4058 : i % 3 == 0 ? 0xFFFFFF : MOONLIT, light, alpha * .95f * smooth(1, .72f, q) * smooth(0, .04f, q)));
            }
            sew(soft, STRAND);
        }
        // the fist itself is bound: the blade can't be dropped
        if (!own) for (int i = 0; i < 4; i++) {
            float y = -.10f + i * .062f + .008f * sin(age * .05f + i);
            soft.strand(17);
            for (int j = 0; j < 17; j++) {
                float a = j / 16f * TAU + i, sx = sin(a), cz = cos(a), square = 1 / Math.max(Math.abs(sx), Math.abs(cz));
                float r = lerp(.45f, 1, square) * FIST * .93f;
                soft.knot(j, sx * r + .010f * sin(j * 1.7f + i), y + .018f * sin(a + i * 2), cz * r, .0105f, tint(i == 2 ? 0x3A4058 : MOONLIT, light, alpha * .92f));
            }
            sew(soft, STRAND);
        }
        // the guard: two loops drawn out to either side
        if (hold != Hold.SPINDLE) for (int s = 1; s >= -1; s -= 2) for (int i = 0; i < 2; i++) {
            float out = (.115f - .040f * i) * (s > 0 ? 1.1f : .9f), base = hold == Hold.WEAPON ? .19f : .165f;
            soft.strand(11);
            for (int j = 0; j < 11; j++) {
                float a = j / 10f * (float) Math.PI, w = sin(a);
                soft.knot(j, s * (.02f + out * w), base - .030f * cos(a) - .050f * w * w, .012f * (i == 0 ? 1 : -1), .0125f, tint(0xFFFFFF, light, alpha));
            }
            sew(soft, STRAND);
            if (i == 0) LadiesAtlas.disc(soft, s * (.030f + out), base - .075f, 0, .050f, DROP, tint(0xFFFFFF, light, alpha));
        }
        // those that never became a blade drift behind it
        for (int i = 0; i < (own ? 3 : 6); i++) {
            float at = lerp((i * .618f) % 1, from + .10f, to * .86f), q0 = clamp((at - from) / (to - from)), ph = i * 2.4f, long_ = .22f + .22f * ((i * .377f) % 1);
            if (at > reach) continue;
            soft.strand(9);
            for (int j = 0; j < 9; j++) {
                float q = j / 8f, wave = sin(age * .06f + ph - q * 3.4f);
                soft.knot(j, bend(q0) - back(q0) - long_ * q * (.75f + .15f * wave), at - long_ * .55f * q + .05f * q * wave, .10f * q * cos(age * .05f + ph * 2 - q * 3), .0105f * (1 - .4f * q),
                        tint(i == 1 ? mix(0x3A4058, RED, cut) : MOONLIT, light, alpha * .8f * (1 - q * q)));
            }
            sew(soft, STRAND);
        }
        if (own) for (int i = 0; i < 4; i++) {                                                 // in their own view they come up from below it
            float ph = i * 1.9f;
            soft.strand(10);
            for (int j = 0; j < 10; j++) {
                float q = j / 9f;
                soft.knot(j, .02f - .30f * q + .03f * sin(age * .05f + ph - q * 4) * q, .03f - .62f * q, .05f * (i - 1.5f) * q, .0115f, tint(i == 1 ? 0x3A4058 : MOONLIT, light, alpha * .85f * smooth(1, .7f, q)));
            }
            sew(soft, STRAND);
        }
    }

    /** From the fist here to the hand that holds the spindle: a few threads that hang through between them. */
    private static void between(LiveMesh soft, float[] other, float age, float alpha, float world) {
        float[] here = soft.where(0, .02f, 0);
        float dx = other[0] - here[0], dy = other[1] - here[1], dz = other[2] - here[2], far = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (far < .05f || far > 3) return;
        float light = lerp(world, .60f, 1);
        // they pass before the bearer, not through them: the blade points the way that is
        float[] on = soft.where(0, 1, 0);
        float px = on[0] - soft.where(0, 0, 0)[0], pz = on[2] - soft.where(0, 0, 0)[2];
        // (these are given camera-relative, whatever place the mesh is at)
        soft.push().apply(undo(soft));
        for (int i = 0; i < 5; i++) {
            float ph = i * 1.7f, sag = .12f + .06f * i;
            soft.strand(14);
            for (int j = 0; j < 14; j++) {
                float q = j / 13f, hang = 4 * q * (1 - q);
                soft.knot(j, here[0] + dx * q + (px * (.24f + .05f * i) + .02f * sin(age * .05f + ph + q * 5)) * hang, here[1] + dy * q - sag * hang + .02f * sin(age * .06f + ph * 2) * hang, here[2] + dz * q + (pz * (.24f + .05f * i) + .02f * cos(age * .045f + ph + q * 4)) * hang,
                        .0110f, tint(i == 2 ? 0x3A4058 : i == 0 ? 0xFFFFFF : mix(MOONLIT, SHADE, .15f), light, alpha * .9f));
            }
            sew(soft, STRAND);
        }
        soft.pop();
    }

    /** The inverse of the mesh's place (a turn, one size and a move). */
    private static float[] undo(LiveMesh m) {
        float[] o = m.where(0, 0, 0), x = m.where(1, 0, 0), y = m.where(0, 1, 0), z = m.where(0, 0, 1);
        float[][] axes = {x, y, z};
        float k = 0;
        for (int i = 0; i < 3; i++) k += sq(x[i] - o[i]);
        float[] out = new float[12];
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) out[r * 4 + c] = (axes[r][c] - o[c]) / k;
            out[r * 4 + 3] = -(out[r * 4] * o[0] + out[r * 4 + 1] * o[1] + out[r * 4 + 2] * o[2]);
        }
        return out;
    }

    private static final float TAU = (float) (Math.PI * 2);

    private static float sq(float v) { return v * v; }
}
