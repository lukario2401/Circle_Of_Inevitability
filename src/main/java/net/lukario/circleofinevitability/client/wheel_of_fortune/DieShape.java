package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

/**
 * The Wheel of Fortune's die as faces, in model pixels (16 to a block, y down, as ModelPart cubes and HandGear shapes
 * are). Plain Java, no game classes, so tools/tests/WheelOfFortuneDieTest can check it and
 * tools/model_gen/wheel_of_fortune/preview.py can draw it without the game.
 *
 * What it is: an old bone/ivory die with chamfered edges. The six faces are ivory, the twelve bevelled edges and eight
 * corners are gold, and every pip is a dark gold socket with a glowing pip set in it. die(...) writes the ivory and
 * gold into 'lit' (lit like the holder, tinted by WheelOfFortuneDie toward gold with Luck and violet with Hex) and
 * the pips into 'glow' (drawn full bright in the pip colour).
 *
 * Faces, in the die's own space (opposite faces add up to 7, as on a real die):
 *   -y (top, up when the arm hangs down) 1    +y 6
 *   -z (front)                           2    +z 5
 *   -x                                   3    +x 4
 * rest(value) is the turn that brings 'value' to the top (-y); DieMotion turns the die from there.
 *
 * The texture is textures/item/wheel_of_fortune_model.png (64 x 64), painted by
 * tools/model_gen/wheel_of_fortune/die.py; each zone there is a 16 x 16 square and the rects below must match its ZONES.
 */
public final class DieShape {

    public static final int TEXTURE_SIZE = 64;

    static final QuadMesh.Rect IVORY = zone(0, 0), GOLD = zone(16, 0), SOCKET = zone(32, 0), PIP = zone(48, 0);

    /** How much of the half-size the bevel takes. */
    public static final float BEVEL = .16f;
    /** How far a pip's centre sits from the face's centre, as a share of the flat part of the face. */
    public static final float PIP_SPREAD = .56f;
    /** A pip's radius, as a share of the half-size. */
    public static final float PIP_RADIUS = .17f;
    /** How far the socket ring stands out past its pip, as a share of the pip's radius. */
    public static final float SOCKET_RING = .3f;
    /** How far above the face the socket and the glowing pip float (pixels), so they never flicker into it. */
    public static final float SOCKET_LIFT = .012f, PIP_LIFT = .03f;

    /** The face values by direction: index 0..5 = -x, +x, -y, +y, -z, +z. */
    static final int[] VALUE = {3, 4, 1, 6, 2, 5};

    private DieShape() {}

    private static QuadMesh.Rect zone(int x, int y) {
        return QuadMesh.rect(x, y, 16, 16);
    }

    // ---- turns (3 x 3, row major; a point p goes to M p)

    /** No turn. */
    public static float[] identity() {
        return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
    }

    /** A turn of 'degrees' about the axis (ax, ay, az) (need not be unit length), right-handed. */
    public static float[] axisAngle(float ax, float ay, float az, float degrees) {
        float length = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        if (!(length > 1.0E-6f)) return identity();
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
    public static float[] mul(float[] a, float[] b) {
        float[] m = new float[9];
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                m[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
        return m;
    }

    /** M p. */
    public static float[] apply(float[] m, float x, float y, float z) {
        return new float[]{m[0] * x + m[1] * y + m[2] * z, m[3] * x + m[4] * y + m[5] * z, m[6] * x + m[7] * y + m[8] * z};
    }

    /** The outward direction of the face showing 'value' (1..6), in the die's own space. */
    public static float[] normalOf(int value) {
        for (int i = 0; i < 6; i++)
            if (VALUE[i] == value) {
                float[] n = new float[3];
                n[i / 2] = i % 2 == 0 ? -1 : 1;
                return n;
            }
        throw new IllegalArgumentException("A die face is 1 to 6, not " + value);
    }

    /** The turn that puts 'value' (1..6; anything else counts as 1) on top (-y). */
    public static float[] rest(int value) {
        return switch (value) {
            case 6 -> axisAngle(1, 0, 0, 180);
            case 2 -> axisAngle(1, 0, 0, -90);
            case 5 -> axisAngle(1, 0, 0, 90);
            case 3 -> axisAngle(0, 0, 1, 90);
            case 4 -> axisAngle(0, 0, 1, -90);
            default -> identity();
        };
    }

    /** Where the pips of 'value' sit on a face, as (u, v) in -1..1 of the pip spread. */
    static float[][] pips(int value) {
        return switch (value) {
            case 1 -> new float[][]{{0, 0}};
            case 2 -> new float[][]{{-1, -1}, {1, 1}};
            case 3 -> new float[][]{{-1, -1}, {0, 0}, {1, 1}};
            case 4 -> new float[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
            case 5 -> new float[][]{{-1, -1}, {1, -1}, {0, 0}, {-1, 1}, {1, 1}};
            default -> new float[][]{{-1, -1}, {-1, 0}, {-1, 1}, {1, -1}, {1, 0}, {1, 1}};
        };
    }

    // ---- the die

    /**
     * The die of side 'size' (pixels) centred on (cx, cy, cz), turned by 'turn' (3 x 3, see axisAngle/mul/rest):
     * ivory faces and gold edges into 'lit', the glowing pips into 'glow'.
     */
    public static void die(QuadMesh lit, QuadMesh glow, float cx, float cy, float cz, float size, float[] turn) {
        float h = size / 2, b = h * BEVEL, a = h - b;
        Place place = new Place(turn, cx, cy, cz);

        // the six flat faces, their sockets and pips
        for (int i = 0; i < 6; i++) {
            int k = i / 2;
            float s = i % 2 == 0 ? -1 : 1;
            int u = (k + 1) % 3, v = (k + 2) % 3;
            place.quad(lit, IVORY, k, s, h, u, v, -a, -a, a, -a, a, a, -a, a);
            float spread = a * PIP_SPREAD, r = h * PIP_RADIUS;
            for (float[] pip : pips(VALUE[i])) {
                float pu = pip[0] * spread, pv = pip[1] * spread;
                octagon(place, lit, SOCKET, k, s, h + SOCKET_LIFT, u, v, pu, pv, r * (1 + SOCKET_RING));
                octagon(place, glow, PIP, k, s, h + PIP_LIFT, u, v, pu, pv, r);
            }
        }

        // the twelve bevelled edges: between face (i, si) and face (j, sj), running along the third axis k
        for (int i = 0; i < 3; i++)
            for (int j = i + 1; j < 3; j++) {
                int k = 3 - i - j;
                for (int si = -1; si <= 1; si += 2)
                    for (int sj = -1; sj <= 1; sj += 2) {
                        float[] p0 = point(i, si * h, j, sj * a, k, -a), p1 = point(i, si * h, j, sj * a, k, a);
                        float[] p2 = point(i, si * a, j, sj * h, k, a), p3 = point(i, si * a, j, sj * h, k, -a);
                        float[] out = point(i, si, j, sj, k, 0);
                        place.raw(lit, GOLD, p0, p1, p2, p3, out);
                    }
            }

        // the eight corners: a small three-sided cut, drawn as a face with its last corner doubled
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sy = -1; sy <= 1; sy += 2)
                for (int sz = -1; sz <= 1; sz += 2) {
                    float[] p0 = {sx * h, sy * a, sz * a}, p1 = {sx * a, sy * h, sz * a}, p2 = {sx * a, sy * a, sz * h};
                    place.raw(lit, GOLD, p0, p1, p2, p2, new float[]{sx, sy, sz});
                }
    }

    /** A point with value 'vi' on axis i, 'vj' on axis j and 'vk' on axis k. */
    private static float[] point(int i, float vi, int j, float vj, int k, float vk) {
        float[] p = new float[3];
        p[i] = vi;
        p[j] = vj;
        p[k] = vk;
        return p;
    }

    /** A regular octagon of inner radius 'r' round (pu, pv) on face (k, s) at 'depth', as three faces. */
    private static void octagon(Place place, QuadMesh mesh, QuadMesh.Rect rect, int k, float s, float depth,
                                int u, int v, float pu, float pv, float r) {
        float c = r * .41421356f;
        // the middle band, then the two trapezoids above and below it
        place.quad(mesh, rect, k, s, depth, u, v, pu - r, pv - c, pu + r, pv - c, pu + r, pv + c, pu - r, pv + c);
        place.quad(mesh, rect, k, s, depth, u, v, pu - r, pv + c, pu + r, pv + c, pu + c, pv + r, pu - c, pv + r);
        place.quad(mesh, rect, k, s, depth, u, v, pu - c, pv - r, pu + c, pv - r, pu + r, pv - c, pu - r, pv - c);
    }

    /** Turns die-space corners and puts them where the die is. */
    private record Place(float[] turn, float cx, float cy, float cz) {

        /** A flat face on axis k at s * depth, its corners given as (u, v) pairs. */
        void quad(QuadMesh mesh, QuadMesh.Rect rect, int k, float s, float depth, int u, int v,
                  float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3) {
            float[] out = new float[3];
            out[k] = s;
            raw(mesh, rect, at(k, s * depth, u, u0, v, v0), at(k, s * depth, u, u1, v, v1),
                    at(k, s * depth, u, u2, v, v2), at(k, s * depth, u, u3, v, v3), out);
        }

        private static float[] at(int k, float vk, int u, float vu, int v, float vv) {
            return point(k, vk, u, vu, v, vv);
        }

        /** A face from die-space corners, facing 'out' (die space). */
        void raw(QuadMesh mesh, QuadMesh.Rect rect, float[] a, float[] b, float[] c, float[] d, float[] out) {
            float[] o = apply(turn, out[0], out[1], out[2]);
            mesh.quad(put(a), put(b), put(c), put(d), rect, o[0], o[1], o[2]);
        }

        private float[] put(float[] p) {
            float[] q = apply(turn, p[0], p[1], p[2]);
            q[0] += cx;
            q[1] += cy;
            q[2] += cz;
            return q;
        }
    }
}
