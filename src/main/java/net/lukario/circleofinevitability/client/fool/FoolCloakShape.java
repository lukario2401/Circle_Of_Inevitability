package net.lukario.circleofinevitability.client.fool;

import net.lukario.circleofinevitability.client.uniqueness.Cloth;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh.Rect;

/**
 * The shape of the cloak the Fool's mask wears: a deep hood (on the head), a short mantle over the shoulders and a long
 * cape hanging from it (on the body), all in model pixels as the head and body ModelParts see them (y down, front is
 * -z). Plain Java so tools/tests/WornLookTest.java can check it without the game; FoolCloak draws it.
 *
 * Texture: textures/entity/fool/cloak.png, 64 x 64 (tools/item_art/fool_cloak.py paints it). Regions below.
 * v2 (2026-12-17): the hood is a pointed cowl (HOOD_PROFILE) with a back that bulges, not a box; the texture is
 * painted at 4 texels a unit.
 * The front stays open: under the hood and inside the cape there is only shadow, and the mask (drawn by the mask's own
 * model) floats in the hood's opening.
 */
public final class FoolCloakShape {

    public static final int TEXTURE_SIZE = 64;

    // ---- texture regions (pixels)
    public static final Rect CAPE_OUT = QuadMesh.rect(0, 0, 16, 32), CAPE_IN = QuadMesh.rect(16, 0, 16, 32),
            CAPE_EDGE = QuadMesh.rect(32, 0, 1, 32),
            HOOD_OUT = QuadMesh.rect(34, 0, 16, 16), HOOD_IN = QuadMesh.rect(50, 0, 14, 14), HOOD_RIM = QuadMesh.rect(34, 16, 16, 2),
            MANTLE_OUT = QuadMesh.rect(0, 32, 32, 8), MANTLE_TOP = QuadMesh.rect(0, 40, 32, 8),
            MANTLE_IN = QuadMesh.rect(32, 32, 16, 8), TRIM = QuadMesh.rect(32, 40, 32, 2);

    // ---- the hood, round the head (head cube is x -4..4, y -8..0, z -4..4; the mask is x -4.5..4.5, z -5.2..-4.2,
    // its strap reaches x 4.7 and its knot z 5.4, so the hood is wider than both and the mask stands just out of it)
    public static final float HOOD_X = 5f, HOOD_TOP = -9.1f, HOOD_BOTTOM = .4f, HOOD_FRONT = -5f, HOOD_BACK = 5.7f;
    /** The rim round the face: how wide its top bar and its side bars are. */
    public static final float RIM_TOP = .9f, RIM_SIDE = .7f;
    /** The hood's point hanging at the back, and how far it droops (pixels). */
    public static final float TIP_WIDTH = 3.2f, TIP_LENGTH = 2.4f, TIP_DROOP = 2.2f;

    // ---- the mantle over the shoulders (body is x -4..4, y 0..12, z -2..2)
    public static final float MANTLE_X = 5.2f, MANTLE_TOP_Y = -.6f, MANTLE_BOTTOM_Y = 3.4f, MANTLE_Z = 2.9f;

    // ---- the cape, hanging from the back of the mantle
    public static final float CAPE_TOP_Y = .3f, CAPE_Z = 3.0f, CAPE_TOP_WIDTH = 11f, CAPE_BOTTOM_WIDTH = 14.5f,
            CAPE_LENGTH = 21f, CAPE_THICKNESS = .5f;
    /** Unsealed (FoolUnsealed) the cape hangs down to the ground (the feet are at y 24). */
    public static final float CAPE_LENGTH_UNSEALED = 23.4f;
    public static final int CAPE_SEGMENTS = 6;

    private FoolCloakShape() {}

    /**
     * The hood's outline seen from the front (x, y), from the bottom left over the peak to the bottom right: a pointed
     * cowl rather than a box (v2, luka 2026-12-17). It runs straight back from HOOD_FRONT to HOOD_BACK.
     */
    public static final float[][] HOOD_PROFILE = {
            {-5f, HOOD_BOTTOM}, {-5.4f, -4.6f}, {-4.5f, -8.2f}, {-2.4f, -9.6f}, {0f, -10.4f},
            {2.4f, -9.6f}, {4.5f, -8.2f}, {5.4f, -4.6f}, {5f, HOOD_BOTTOM}};
    /** The middle the hood's outline is measured from (the rim leans in toward it, the back closes on it). */
    public static final float HOOD_MIDDLE_Y = -4.5f;
    /** How far the back of the hood bulges past HOOD_BACK at its middle. */
    public static final float HOOD_BACK_BULGE = 1.2f;

    /** The hood, in head pixels. 'droop' 0..1 lowers its point (0 straight back, 1 hanging down). */
    public static void hood(QuadMesh mesh, float droop) {
        float[][] o = HOOD_PROFILE;
        int n = o.length;
        // the sides and crown: one panel per edge of the outline, outside cloth and shadowy inside
        for (int i = 0; i + 1 < n; i++) {
            float[] f0 = p(o[i][0], o[i][1], HOOD_FRONT), f1 = p(o[i + 1][0], o[i + 1][1], HOOD_FRONT);
            float[] b0 = p(o[i][0], o[i][1], HOOD_BACK), b1 = p(o[i + 1][0], o[i + 1][1], HOOD_BACK);
            float mx = (o[i][0] + o[i + 1][0]) / 2, my = (o[i][1] + o[i + 1][1]) / 2 - HOOD_MIDDLE_Y;
            float u0 = 16f * i / (n - 1), u1 = 16f * (i + 1) / (n - 1);
            mesh.quad(f0, f1, b1, b0, QuadMesh.rect(HOOD_OUT.u() + u0, HOOD_OUT.v(), u1 - u0, HOOD_OUT.height()), mx, my, 0);
            mesh.quad(f1, f0, b0, b1, QuadMesh.rect(HOOD_IN.u() + u0 * 14 / 16, HOOD_IN.v(), (u1 - u0) * 14 / 16, HOOD_IN.height()), -mx, -my, 0);
        }
        // the back: closes on a point that bulges out behind the head
        float[] back = p(0, HOOD_MIDDLE_Y, HOOD_BACK + HOOD_BACK_BULGE);
        for (int i = 0; i + 1 < n; i++) {
            float[] b0 = p(o[i][0], o[i][1], HOOD_BACK), b1 = p(o[i + 1][0], o[i + 1][1], HOOD_BACK);
            mesh.quad(b0, b1, back, back.clone(), HOOD_OUT, 0, 0, 1);
            mesh.quad(b1, b0, back, back.clone(), HOOD_IN, 0, 0, -1);
        }
        // the rim round the face: a silver band along the opening, leaning in a little toward the middle
        for (int i = 0; i + 1 < n; i++) {
            float[] a0 = o[i], a1 = o[i + 1];
            float[] i0 = inset(a0, i == 0 ? 0 : RIM_SIDE), i1 = inset(a1, i + 1 == n - 1 ? 0 : RIM_SIDE);
            if (i == 0) i0 = p(a0[0] + RIM_SIDE, a0[1], 0);
            if (i + 1 == n - 1) i1 = p(a1[0] - RIM_SIDE, a1[1], 0);
            float z = HOOD_FRONT - .02f;
            mesh.quad(p(a0[0], a0[1], z), p(a1[0], a1[1], z), p(i1[0], i1[1], z), p(i0[0], i0[1], z), HOOD_RIM, 0, 0, -1);
        }
        // the point at the back: a little pyramid from the top back edge, drooping
        float d = Math.clamp(droop, 0f, 1f);
        float baseTop = -9.4f, baseBottom = baseTop + TIP_WIDTH;
        float tipZ = HOOD_BACK + .3f;
        float[] tl = p(-TIP_WIDTH / 2, baseTop, tipZ), tr = p(TIP_WIDTH / 2, baseTop, tipZ);
        float[] br = p(TIP_WIDTH / 2, baseBottom, tipZ), bl = p(-TIP_WIDTH / 2, baseBottom, tipZ);
        float[] tip = p(0, baseTop + TIP_WIDTH * .3f + TIP_DROOP * d, tipZ + TIP_LENGTH * (1 - .35f * d));
        tri(mesh, tl, tr, tip, 0, -1, 1);
        tri(mesh, tr, br, tip, 1, 0, 1);
        tri(mesh, br, bl, tip, 0, 1, 1);
        tri(mesh, bl, tl, tip, -1, 0, 1);
    }

    /** A point of the hood's outline moved 'by' pixels toward its middle (0, HOOD_MIDDLE_Y). */
    private static float[] inset(float[] at, float by) {
        float dx = -at[0], dy = HOOD_MIDDLE_Y - at[1];
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1e-4f) return p(at[0], at[1], 0);
        return p(at[0] + dx / length * by, at[1] + dy / length * by, 0);
    }

    /** The mantle, in body pixels: a short closed collar of cloth over the shoulders, open below. */
    public static void mantle(QuadMesh mesh) {
        mesh.box(-MANTLE_X, MANTLE_TOP_Y, -MANTLE_Z, MANTLE_X, MANTLE_BOTTOM_Y, MANTLE_Z, MANTLE_OUT, MANTLE_IN,
                QuadMesh.OPEN_BOTTOM | QuadMesh.OPEN_TOP);
        // the top over the shoulders, its own texture, and a trim band along the lower edge
        mesh.quad(p(-MANTLE_X, MANTLE_TOP_Y, MANTLE_Z), p(MANTLE_X, MANTLE_TOP_Y, MANTLE_Z),
                p(MANTLE_X, MANTLE_TOP_Y, -MANTLE_Z), p(-MANTLE_X, MANTLE_TOP_Y, -MANTLE_Z), MANTLE_TOP, 0, -1, 0);
        float y0 = MANTLE_BOTTOM_Y - .6f, y1 = MANTLE_BOTTOM_Y, out = .05f;
        float x = MANTLE_X + out, z = MANTLE_Z + out;
        mesh.quad(p(x, y0, -z), p(-x, y0, -z), p(-x, y1, -z), p(x, y1, -z), TRIM, 0, 0, -1);
        mesh.quad(p(-x, y0, z), p(x, y0, z), p(x, y1, z), p(-x, y1, z), TRIM, 0, 0, 1);
        mesh.quad(p(-x, y0, -z), p(-x, y0, z), p(-x, y1, z), p(-x, y1, -z), TRIM, -1, 0, 0);
        mesh.quad(p(x, y0, z), p(x, y0, -z), p(x, y1, -z), p(x, y1, z), TRIM, 1, 0, 0);
    }

    /**
     * The cape, in body pixels, bent by 'cloth' (one angle per segment, from hanging straight down toward the back)
     * and swung sideways by 'sway' radians. Both sides are drawn: the outside away from the body, the inside toward it.
     */
    public static void cape(QuadMesh mesh, Cloth cloth, float partialTick) {
        cape(mesh, cloth, partialTick, CAPE_LENGTH);
    }

    /** As cape(mesh, cloth, partialTick), 'length' pixels long. */
    public static void cape(QuadMesh mesh, Cloth cloth, float partialTick, float length) {
        int n = CAPE_SEGMENTS;
        float[] angles = new float[n];
        for (int i = 0; i < n; i++) angles[i] = cloth.angle(i * (cloth.segments() - 1) / Math.max(1, n - 1), partialTick);
        cape(mesh, angles, cloth.sway(partialTick), length);
    }

    /** As cape(mesh, cloth, partialTick), from the angles themselves (one per segment, CAPE_SEGMENTS of them). */
    public static void cape(QuadMesh mesh, float[] angles, float sway) {
        cape(mesh, angles, sway, CAPE_LENGTH);
    }

    public static void cape(QuadMesh mesh, float[] angles, float sway, float length) {
        int n = angles.length;
        float seg = length / n;
        // joints down the middle of the cloth
        float[] jy = new float[n + 1], jz = new float[n + 1], jx = new float[n + 1];
        jy[0] = CAPE_TOP_Y;
        jz[0] = CAPE_Z;
        float sin = (float) Math.sin(sway);
        for (int i = 0; i < n; i++) {
            jy[i + 1] = jy[i] + seg * (float) Math.cos(angles[i]);
            jz[i + 1] = jz[i] + seg * (float) Math.sin(angles[i]);
            jx[i + 1] = jx[i] + seg * sin * (i + 1f) / n;      // the lower cloth swings out further
        }
        // at each joint, the way out of the cloth (away from the body): the mean of the segments' own
        float[] ny = new float[n + 1], nz = new float[n + 1];
        for (int j = 0; j <= n; j++) {
            float a = j == 0 ? angles[0] : j == n ? angles[n - 1] : (angles[j - 1] + angles[j]) / 2;
            ny[j] = -(float) Math.sin(a);
            nz[j] = (float) Math.cos(a);
        }
        float half = CAPE_THICKNESS / 2;
        for (int i = 0; i < n; i++) {
            int a = i, b = i + 1;
            float wa = width(a / (float) n) / 2, wb = width(b / (float) n) / 2;
            float va = a / (float) n, vb = b / (float) n;
            float segNy = -(float) Math.sin(angles[i]), segNz = (float) Math.cos(angles[i]);
            // outside (+half along the normal) and inside (-half)
            float[] oTl = p(jx[a] - wa, jy[a] + ny[a] * half, jz[a] + nz[a] * half);
            float[] oTr = p(jx[a] + wa, jy[a] + ny[a] * half, jz[a] + nz[a] * half);
            float[] oBr = p(jx[b] + wb, jy[b] + ny[b] * half, jz[b] + nz[b] * half);
            float[] oBl = p(jx[b] - wb, jy[b] + ny[b] * half, jz[b] + nz[b] * half);
            float[] iTl = p(jx[a] - wa, jy[a] - ny[a] * half, jz[a] - nz[a] * half);
            float[] iTr = p(jx[a] + wa, jy[a] - ny[a] * half, jz[a] - nz[a] * half);
            float[] iBr = p(jx[b] + wb, jy[b] - ny[b] * half, jz[b] - nz[b] * half);
            float[] iBl = p(jx[b] - wb, jy[b] - ny[b] * half, jz[b] - nz[b] * half);
            mesh.quad(oTl, oTr, oBr, oBl, slice(CAPE_OUT, va, vb), 0, segNy, segNz);
            mesh.quad(iTr, iTl, iBl, iBr, slice(CAPE_IN, va, vb), 0, -segNy, -segNz);
            // the two thin edges
            mesh.quad(oTl, iTl, iBl, oBl, slice(CAPE_EDGE, va, vb), -1, 0, 0);
            mesh.quad(iTr, oTr, oBr, iBr, slice(CAPE_EDGE, va, vb), 1, 0, 0);
            if (i == 0) mesh.quad(iTl, iTr, oTr, oTl, slice(CAPE_EDGE, 0, .02f), 0, -1, 0);
            if (i == n - 1) {
                float hy = (float) Math.cos(angles[i]), hz = (float) Math.sin(angles[i]);   // down the last segment
                mesh.quad(oBl, oBr, iBr, iBl, slice(CAPE_EDGE, .98f, 1), 0, hy, hz);
            }
        }
    }

    /** How wide the cape is 'down' (0 top .. 1 bottom) of the way down. */
    public static float width(float down) {
        return CAPE_TOP_WIDTH + (CAPE_BOTTOM_WIDTH - CAPE_TOP_WIDTH) * down;
    }

    private static Rect slice(Rect r, float from, float to) {
        return QuadMesh.rect(r.u(), r.v() + r.height() * from, r.width(), r.height() * (to - from));
    }

    private static void tri(QuadMesh mesh, float[] a, float[] b, float[] apex, float fx, float fy, float fz) {
        // a triangle is a face with two corners at its point
        mesh.quad(a, b, apex, apex.clone(), HOOD_OUT, fx, fy, fz);
    }

    private static float[] p(float x, float y, float z) {
        return new float[]{x, y, z};
    }
}
