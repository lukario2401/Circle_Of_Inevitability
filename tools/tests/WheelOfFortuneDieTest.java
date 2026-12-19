import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.client.wheel_of_fortune.DieMotion;
import net.lukario.circleofinevitability.client.wheel_of_fortune.DieShape;

import java.util.ArrayList;
import java.util.List;

/**
 * No game runtime needed: the Wheel of Fortune's die (DieShape) and how it moves (DieMotion). The die is closed and
 * convex (every face looks outward), opposite faces add up to 7, each face carries its number of pips, rest(n) puts n
 * on top, every texture spot is inside its zone of the 64 x 64 texture, a roll hops and spins and lands on the rolled
 * face, and the pips flash on landing and fade.
 *
 *   javac -d /tmp/die-tests src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/wheel_of_fortune/DieShape.java \
 *       src/main/java/net/lukario/circleofinevitability/client/wheel_of_fortune/DieMotion.java tools/tests/WheelOfFortuneDieTest.java
 *   java -cp /tmp/die-tests WheelOfFortuneDieTest
 */
public class WheelOfFortuneDieTest {

    private static void check(boolean ok, String what) {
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

    private static float[] centroid(float[][] face) {
        float[] c = new float[3];
        for (float[] p : face) for (int i = 0; i < 3; i++) c[i] += p[i] / 4;
        return c;
    }

    private static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    public static void main(String[] args) {
        float cx = -1, cy = 11, cz = -1, size = 4.5f, h = size / 2;
        float[] centre = {cx, cy, cz};

        for (int value = 1; value <= 6; value++) {
            float[] n = DieShape.normalOf(value), opposite = DieShape.normalOf(7 - value);
            check(dot(n, opposite) < -.99f, "Faces " + value + " and " + (7 - value) + " are opposite");
            float[] up = DieShape.apply(DieShape.rest(value), n[0], n[1], n[2]);
            check(up[1] < -.999f, "rest(" + value + ") puts it on top");
        }

        for (int value = 1; value <= 6; value++) {
            QuadMesh lit = new QuadMesh(64, 64), glow = new QuadMesh(64, 64);
            float[] turn = DieShape.mul(DieShape.axisAngle(0, 1, 0, 37), DieShape.rest(value));
            DieShape.die(lit, glow, cx, cy, cz, size, turn);
            List<float[][]> litFaces = faces(lit), glowFaces = faces(glow);
            // 6 faces, 12 edges, 8 corners, and a socket (3 faces) under each of the 21 pips
            check(litFaces.size() == 6 + 12 + 8 + 21 * 3, "Lit faces: " + litFaces.size());
            check(glowFaces.size() == 21 * 3, "Glow faces: " + glowFaces.size());

            List<float[][]> all = new ArrayList<>(litFaces);
            all.addAll(glowFaces);
            for (float[][] face : all) {
                float[] c = centroid(face);
                float[] out = {c[0] - cx, c[1] - cy, c[2] - cz};
                check(dot(out, new float[]{face[0][5], face[0][6], face[0][7]}) > 0, "Every face looks outward");
                for (float[] p : face) {
                    float dx = p[0] - cx, dy = p[1] - cy, dz = p[2] - cz;
                    check(Math.sqrt(dx * dx + dy * dy + dz * dz) <= h * Math.sqrt(3) + .05, "Inside the die's bounds");
                }
            }
            for (float[][] face : litFaces)
                for (float[] p : face) check(p[3] >= 0 && p[3] <= .75f && p[4] >= 0 && p[4] <= .25f, "Lit UVs in the ivory/gold/socket zones");
            for (float[][] face : glowFaces)
                for (float[] p : face) check(p[3] >= .75f && p[3] <= 1 && p[4] >= 0 && p[4] <= .25f, "Glow UVs in the pip zone");

            // the pips on the top face (-y) are this value's
            int top = 0;
            for (float[][] face : glowFaces) if (centroid(face)[1] < cy - h * .9f) top++;
            check(top == value * 3, "Value " + value + " on top shows " + value + " pips, saw " + top / 3f);
            // the pips sit over the face: just past its plane, never further than the lift
            for (float[][] face : glowFaces) {
                float[] c = centroid(face);
                float[] nrm = {face[0][5], face[0][6], face[0][7]};
                float depth = dot(new float[]{c[0] - cx, c[1] - cy, c[2] - cz}, nrm);
                check(depth > h && depth < h + .1f, "A pip floats just over its face: " + depth);
            }
        }

        // the roll
        float start = 100;
        DieMotion.Pose before = DieMotion.pose(90, 4, start, 3);
        check(!before.rolling() && Math.abs(before.lift()) <= DieMotion.BOB + 1e-4f && before.flash() == 0,
                "Before a roll it idles");
        DieMotion.Pose mid = DieMotion.pose(start + DieMotion.ROLL_TICKS / 2, 4, start, 3);
        check(mid.rolling() && mid.forward() > DieMotion.HOP * .9f && mid.lift() > DieMotion.HOP_UP * .8f,
                "Mid-roll it is tossed forward and up out of the hand: " + mid.forward() + ", " + mid.lift());
        // at the top of the toss the die is clear of the forearm (arm cube z -2..2): its centre is past 2 + its half
        check(-1.6f - mid.forward() < -2 - 4f / 2 + .5f, "The toss clears the front of the arm");
        check(before.forward() == 0, "Idle it is not tossed");
        for (int face = 1; face <= 6; face++) {
            for (int seed = 0; seed < 5; seed++) {
                DieMotion.Pose landed = DieMotion.pose(start + DieMotion.ROLL_TICKS, face, start, seed);
                float[] n = DieShape.normalOf(face);
                float[] up = DieShape.apply(landed.turn(), n[0], n[1], n[2]);
                check(up[1] < -.95f, "It lands with " + face + " on top (seed " + seed + "): " + up[1]);
                check(!landed.rolling() && landed.flash() > .99f, "The pips flash on landing");
            }
        }
        float[] n = DieShape.normalOf(4);
        float[] early = DieShape.apply(DieMotion.pose(start + 2, 4, start, 3).turn(), n[0], n[1], n[2]);
        check(early[1] > -.95f, "Early in a roll the face is not yet on top");
        check(DieMotion.pose(start + DieMotion.ROLL_TICKS + DieMotion.FLASH_TICKS + 1, 4, start, 3).flash() == 0,
                "The flash fades");
        check(DieMotion.pose(500, 2, -1, 0).flash() == 0 && !DieMotion.pose(500, 2, -1, 0).rolling(),
                "Never rolled: no flash, no roll");
        // the idle turn is smooth: neighbouring frames differ little
        float[] a = DieShape.apply(DieMotion.pose(300, 5, -1, 0).turn(), 1, 0, 0);
        float[] b = DieShape.apply(DieMotion.pose(300.5f, 5, -1, 0).turn(), 1, 0, 0);
        check(dot(a, b) > .99f, "The idle turn is smooth");

        System.out.println("WheelOfFortuneDieTest: all checks passed");
    }
}
