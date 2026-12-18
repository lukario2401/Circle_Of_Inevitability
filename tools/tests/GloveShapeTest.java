import net.lukario.circleofinevitability.client.hanged_man.GloveShape;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * No game runtime needed: the Hanged Man's glove fitted on an arm. It covers the hand and the forearm and stays
 * outside the arm (and the sleeve layer), a left arm is the right one mirrored, the noose hangs below the hand, the
 * first-person glove reaches higher up the arm, the glow sits just over the leather, and every texture spot is inside
 * the 64 x 64 texture.
 *
 *   javac -d /tmp/glove-tests src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/hanged_man/GloveShape.java tools/tests/GloveShapeTest.java
 *   java -cp /tmp/glove-tests GloveShapeTest
 */
public class GloveShapeTest {

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static List<float[]> corners(QuadMesh mesh) {
        List<float[]> all = new ArrayList<>();
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> all.add(new float[]{x, y, z, u, v, nx, ny, nz}));
        return all;
    }

    private static float[] bounds(List<float[]> corners) {
        float[] b = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
        for (float[] c : corners) {
            for (int i = 0; i < 3; i++) {
                b[i * 2] = Math.min(b[i * 2], c[i]);
                b[i * 2 + 1] = Math.max(b[i * 2 + 1], c[i]);
            }
        }
        return b;
    }

    public static void main(String[] args) {
        for (boolean slim : new boolean[]{false, true}) {
            for (boolean firstPerson : new boolean[]{false, true}) {
                GloveShape.Arm right = GloveShape.Arm.of(true, slim), left = GloveShape.Arm.of(false, slim);
                QuadMesh r = new QuadMesh(64, 64), l = new QuadMesh(64, 64);
                GloveShape.glove(r, right, firstPerson, .4f);
                GloveShape.glove(l, left, firstPerson, .4f);
                List<float[]> rc = corners(r), lc = corners(l);
                check(r.size() > 40, "the glove has its faces (" + r.size() + ")");
                check(r.size() == l.size(), "both hands have the same glove");

                // nothing inside the arm or its sleeve (.25 out)
                for (float[] c : rc) {
                    boolean inside = c[0] > right.minX() - .25f && c[0] < right.maxX() + .25f
                            && c[1] > right.minY() - .25f && c[1] < right.maxY() + .25f
                            && c[2] > right.minZ() - .25f && c[2] < right.maxZ() + .25f;
                    check(!inside, "a corner sits inside the arm: " + c[0] + ", " + c[1] + ", " + c[2]);
                }
                // a left arm is the right one mirrored about the arms' own middles
                float mid = (right.minX() + right.maxX()) / 2, lmid = (left.minX() + left.maxX()) / 2;
                for (int q = 0; q < rc.size(); q += 4) {
                    float[] n = rc.get(q), m = lc.get(q);
                    check(Math.abs(n[5] + m[5]) < 1e-4 && Math.abs(n[6] - m[6]) < 1e-4 && Math.abs(n[7] - m[7]) < 1e-4,
                            "left face " + q / 4 + " faces the mirrored way");
                    for (int i = q; i < q + 4; i++) {          // the mirror turns each face over, so its corners come in reverse
                        float[] a = rc.get(i);
                        boolean found = false;
                        for (int k = q; k < q + 4; k++) {
                            float[] b = lc.get(k);
                            found |= Math.abs((a[0] - mid) + (b[0] - lmid)) < 1e-4 && Math.abs(a[1] - b[1]) < 1e-4
                                    && Math.abs(a[2] - b[2]) < 1e-4 && Math.abs(a[3] - b[3]) < 1e-4 && Math.abs(a[4] - b[4]) < 1e-4;
                        }
                        check(found, "left corner " + i + " mirrors the right one");
                    }
                }
                // covers the hand, hangs the noose below it, the cuff where it should be, the outer side further out
                float[] bb = bounds(rc);
                check(bb[3] >= right.maxY() + GloveShape.NOOSE_DROP - .01f, "the noose hangs below the hand");
                float top = right.minY() + (firstPerson ? GloveShape.CUFF_TOP_FIRST_PERSON : GloveShape.CUFF_TOP);
                check(Math.abs(bb[2] - top) < .01f, "the glove starts at the cuff: " + bb[2]);
                check(right.minX() - bb[0] > right.maxX() - bb[1] - 1e-4 + .5f, "rope, bones and noose are on the outer side");
                for (float[] c : rc) check(c[3] >= 0 && c[3] <= 1 && c[4] >= 0 && c[4] <= 1, "texture spot inside the texture");
                QuadMesh g = new QuadMesh(64, 64);
                GloveShape.glow(g, right, firstPerson);
                check(g.size() > 4, "the glow has its veins and eye");
                for (float[] c : corners(g)) {
                    boolean overLeather = c[0] < right.minX() - GloveShape.SHELL || c[0] > right.maxX() + GloveShape.SHELL
                            || c[2] < right.minZ() - GloveShape.SHELL || c[2] > right.maxZ() + GloveShape.SHELL;
                    check(overLeather, "the glow sits over the leather");
                }
            }
        }
        QuadMesh third = new QuadMesh(64, 64), first = new QuadMesh(64, 64);
        GloveShape.glove(third, GloveShape.Arm.of(true, false), false, 0);
        GloveShape.glove(first, GloveShape.Arm.of(true, false), true, 0);
        check(bounds(corners(first))[2] < bounds(corners(third))[2] - 3, "first person reaches further up the arm");
        System.out.println("GloveShapeTest: all checks passed");
    }
}
