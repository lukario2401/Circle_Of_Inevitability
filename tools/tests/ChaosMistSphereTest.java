import net.lukario.circleofinevitability.client.chaos_mist.SphereShape;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * No game runtime needed: the Chaos Mist's Mist Sphere (SphereShape). The glass is round and every face of it lies on
 * the sphere; its outside faces look out and its far wall's faces look in; no lump of fog ever pokes through the glass,
 * at any moment, Gray or swirl; a fuller Gray bar means more fog and a bigger heart; the fog really moves; every texture
 * spot lies inside one of the 64 x 64 texture's zones; and the sphere sits under the hand, in the fingers.
 *
 *   javac -d /tmp/sphere-tests src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/chaos_mist/SphereShape.java tools/tests/ChaosMistSphereTest.java
 *   java -cp /tmp/sphere-tests ChaosMistSphereTest
 */
public class ChaosMistSphereTest {

    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    /** Faces: each is four corners of {x, y, z, u, v, nx, ny, nz}. */
    private static List<float[][]> faces(QuadMesh mesh) {
        List<float[][]> all = new ArrayList<>();
        float[][][] current = {new float[4][]};
        int[] n = {0};
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
            current[0][n[0] % 4] = new float[]{x, y, z, u, v, nx, ny, nz};
            if (n[0] % 4 == 3) {
                all.add(current[0]);
                current[0] = new float[4][];
            }
            n[0]++;
        });
        return all;
    }

    private static final float[][] ZONES = {   // x, y, w, h in pixels of the 64 x 64 texture (SphereShape / sphere.py)
            {0, 0, 16, 16}, {16, 0, 16, 16}, {32, 0, 16, 16}, {48, 0, 16, 16}, {0, 16, 16, 16}, {16, 16, 32, 16}};

    private static int zoneOf(float[][] face) {
        float u = 0, v = 0;
        for (float[] c : face) {
            u += c[3] / 4;
            v += c[4] / 4;
        }
        u *= 64;
        v *= 64;
        for (int i = 0; i < ZONES.length; i++)
            if (u >= ZONES[i][0] && u <= ZONES[i][0] + ZONES[i][2] && v >= ZONES[i][1] && v <= ZONES[i][1] + ZONES[i][3])
                return i;
        return -1;
    }

    public static void main(String[] args) {
        float r = SphereShape.RADIUS, cx = 1, cy = 12, cz = -2;

        for (float age : new float[]{0, 17, 123, 999, 40000})
            for (float gray : new float[]{0, .5f, 1})
                for (float swirl : new float[]{1, 2.2f, 4}) {
                    QuadMesh lit = new QuadMesh(64, 64), glow = new QuadMesh(64, 64);
                    SphereShape.sphere(lit, glow, cx, cy, cz, r, age, new SphereShape.Look(gray, swirl));
                    check(lit.size() > 0 && glow.size() > 0, "Something is drawn");
                    for (float[][] face : faces(lit)) {
                        int zone = zoneOf(face);
                        check(zone >= 0, "Every texture spot lies in one zone");
                        for (float[] c : face) {
                            for (int k = 3; k < 5; k++) check(c[k] >= 0 && c[k] <= 1, "uv inside the texture");
                            double d = Math.sqrt(sq(c[0] - cx) + sq(c[1] - cy) + sq(c[2] - cz));
                            check(d <= r * 1.001, "Nothing in 'lit' is outside the glass (" + d + ")");
                            if (zone == 0 || zone == 1) check(Math.abs(d - r) < 1e-3, "The glass lies on the sphere");
                        }
                        if (zone == 0 || zone == 1) {
                            float[] mid = mid(face);
                            float out = (mid[0] - cx) * face[0][5] + (mid[1] - cy) * face[0][6] + (mid[2] - cz) * face[0][7];
                            check(zone == 0 ? out > 0 : out < 0, "Glass outside looks out, the far wall looks in");
                        }
                    }
                    for (float[][] face : faces(glow)) {
                        check(zoneOf(face) == 3 || zoneOf(face) == 4, "Only the heart and the highlights glow");
                        for (float[] c : face)
                            check(Math.sqrt(sq(c[0] - cx) + sq(c[1] - cy) + sq(c[2] - cz)) <= r * SphereShape.HIGHLIGHT_LIFT * 1.001,
                                    "Glow stays on or in the glass");
                    }
                }

        // fog never pokes through the glass, at any moment
        for (int i = 0; i < SphereShape.FOG_MAX; i++)
            for (int t = 0; t < 20000; t += 7)
                for (float swirl : new float[]{1, 4}) {
                    float[] at = SphereShape.fogCentre(i, t, swirl, r), rad = SphereShape.fogRadii(i, t, swirl, r);
                    float reach = (float) Math.sqrt(sq(at[0]) + sq(at[1]) + sq(at[2])) + Math.max(rad[0], Math.max(rad[1], rad[2]));
                    check(reach <= r * (1 - SphereShape.FOG_MARGIN) + 1e-4, "Lump " + i + " stays inside at " + t);
                    check(rad[0] > 0 && rad[1] > 0 && rad[2] > 0, "Lumps never vanish");
                }

        // a fuller bar: more fog, a bigger heart
        check(SphereShape.fogCount(0) == SphereShape.FOG_MIN && SphereShape.fogCount(1) == SphereShape.FOG_MAX, "4 lumps empty, 8 full");
        for (float g = 0; g < 1; g += .05f) check(SphereShape.fogCount(g) <= SphereShape.fogCount(g + .05f), "More Gray, never less fog");
        check(SphereShape.fogCount(Float.NaN) == SphereShape.FOG_MIN, "A broken number is an empty bar");
        check(SphereShape.coreRadius(0, 1, r) > SphereShape.coreRadius(0, 0, r), "A full bar's heart is bigger");

        // the fog moves, and faster when it swirls
        float[] a = SphereShape.fogCentre(0, 0, 1, r), b = SphereShape.fogCentre(0, 40, 1, r), c = SphereShape.fogCentre(0, 40, 4, r);
        check(dist(a, b) > .05f, "Two seconds later the fog has drifted");
        check(dist(a, c) > dist(a, b), "Racing fog has gone further");

        // Look keeps its numbers sane
        SphereShape.Look look = new SphereShape.Look(7, -3);
        check(look.gray() == 1 && look.swirl() == 0, "Look clamps Gray to 0..1 and swirl to 0..8");

        // in the hand: under the middle of the hand, a little forward, sunk into the fingers
        float[] right = SphereShape.inHand(true, false, r, 0), left = SphereShape.inHand(false, true, r, 0);
        check(Math.abs(right[0] - (-1)) < 1e-4 && Math.abs(left[0] - .5f) < 1e-4, "Centred under each hand");
        check(right[2] < 0, "In front of the arm");
        check(right[1] + r > 12 && right[1] - r < 12, "Its middle is below the fingers, its top is in them");

        System.out.println("ChaosMistSphereTest: " + checks + " checks passed");
    }

    private static float[] mid(float[][] face) {
        float[] m = new float[3];
        for (float[] c : face) for (int k = 0; k < 3; k++) m[k] += c[k] / 4;
        return m;
    }

    private static float dist(float[] a, float[] b) {
        return (float) Math.sqrt(sq(a[0] - b[0]) + sq(a[1] - b[1]) + sq(a[2] - b[2]));
    }

    private static double sq(double x) {
        return x * x;
    }
}
