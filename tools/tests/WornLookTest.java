import net.lukario.circleofinevitability.client.fool.FoolCloakShape;
import net.lukario.circleofinevitability.client.uniqueness.Cloth;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * No game runtime needed: the pure parts of the worn-look helpers. Cloth hangs still, flies out behind a runner and a
 * faller and settles again; QuadMesh turns every face toward the side it was asked to face and leaves out what it
 * should; the Fool's cloak is closed where it should be, stays round the head and the mask, and its cape never swings
 * into the body.
 *
 *   javac -d /tmp/worn-look-tests src/main/java/net/lukario/circleofinevitability/client/uniqueness/Cloth.java \
 *       src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/fool/FoolCloakShape.java tools/tests/WornLookTest.java
 *   java -cp /tmp/worn-look-tests WornLookTest
 */
public class WornLookTest {

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private record Corner(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}

    private static List<Corner[]> faces(QuadMesh mesh) {
        List<Corner> all = new ArrayList<>();
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> all.add(new Corner(x, y, z, u, v, nx, ny, nz)));
        List<Corner[]> faces = new ArrayList<>();
        for (int i = 0; i < all.size(); i += 4) faces.add(new Corner[]{all.get(i), all.get(i + 1), all.get(i + 2), all.get(i + 3)});
        return faces;
    }

    /** (b - a) x (d - a): which way the corners go round. */
    private static float[] winding(Corner[] f) {
        float ax = f[1].x - f[0].x, ay = f[1].y - f[0].y, az = f[1].z - f[0].z;
        float bx = f[3].x - f[0].x, by = f[3].y - f[0].y, bz = f[3].z - f[0].z;
        return new float[]{ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};
    }

    // ---- Cloth

    private static void clothHangsStill() {
        Cloth cloth = new Cloth(6);
        for (int t = 0; t < 100; t++) cloth.update(0, 0, 0, 0);
        for (int i = 0; i < 6; i++) {
            float a = cloth.angle(i, .5f);
            check(a >= Cloth.MIN_ANGLE && a < .2f, "still cloth hangs nearly straight down, segment " + i + ": " + a);
        }
        check(Math.abs(cloth.sway(.5f)) < .05f, "still cloth does not swing sideways");
    }

    private static void clothFliesBehindARunner() {
        Cloth cloth = new Cloth(6);
        for (int t = 0; t < 60; t++) cloth.update(.28, 0, 0, 0);      // sprinting
        float top = cloth.angle(0, 0), bottom = cloth.angle(5, 0);
        check(top > .4f, "a runner's cape lifts behind them: " + top);
        check(bottom >= top - .2f, "its lower part lifts as much or more than the top");
        check(bottom <= Cloth.MAX_RUN_LEAN + .3f, "but not past the most a run can lift it: " + bottom);
        for (int t = 0; t < 200; t++) cloth.update(0, 0, 0, 0);
        check(cloth.angle(5, 0) < .25f, "and it falls back once they stop: " + cloth.angle(5, 0));
    }

    private static void clothRisesWhenFalling() {
        Cloth cloth = new Cloth(6);
        for (int t = 0; t < 30; t++) cloth.update(0, 0, -1.2, 0);       // falling fast
        check(cloth.angle(3, 0) > .6f, "falling blows the cape up: " + cloth.angle(3, 0));
        check(cloth.angle(3, 0) <= Cloth.MAX_FALL_LEAN + .3f, "but never over their head");
    }

    private static void clothSwaysAndIgnoresNonsense() {
        Cloth right = new Cloth(4), left = new Cloth(4);
        for (int t = 0; t < 40; t++) {
            right.update(0, .2, 0, 0);
            left.update(0, -.2, 0, 0);
        }
        check(Math.signum(right.sway(0)) == -Math.signum(left.sway(0)) && right.sway(0) != 0, "side steps swing it opposite ways");
        check(Math.abs(right.sway(0)) <= Cloth.MAX_SWAY + 1e-4, "sway stays within its limit");
        Cloth broken = new Cloth(4);
        broken.update(Double.NaN, Double.POSITIVE_INFINITY, Double.NaN, Double.NaN);
        for (int i = 0; i < 4; i++) check(Float.isFinite(broken.angle(i, .3f)), "NaN motion leaves the cloth hanging");
        Cloth long_ = new Cloth(4);
        for (int t = 0; t < 200_000; t++) long_.update(.1, 0, 0, 0);
        check(Float.isFinite(long_.angle(3, .9f)), "a cloth still ripples after hours");
    }

    // ---- QuadMesh

    private static void quadsFaceTheWayAsked() {
        QuadMesh mesh = new QuadMesh(64, 64);
        float[] a = {0, 0, 0}, b = {1, 0, 0}, c = {1, 1, 0}, d = {0, 1, 0};
        mesh.quad(a, b, c, d, QuadMesh.rect(0, 0, 16, 16), 0, 0, 1);
        mesh.quad(a, b, c, d, QuadMesh.rect(0, 0, 16, 16), 0, 0, -1);
        mesh.quad(a, a.clone(), a.clone(), a.clone(), QuadMesh.rect(0, 0, 1, 1), 0, 0, 1);   // no area: left out
        List<Corner[]> faces = faces(mesh);
        check(faces.size() == 2, "a face with no area is left out");
        check(winding(faces.get(0))[2] > 0 && faces.get(0)[0].nz > .99f, "corners go round counter-clockwise from +z");
        check(winding(faces.get(1))[2] < 0 && faces.get(1)[0].nz < -.99f, "and from -z when asked");
        check(Math.abs(faces.get(0)[2].u - .25f) < 1e-6 && Math.abs(faces.get(0)[2].v - .25f) < 1e-6, "texture spots are in 0..1");
    }

    private static void boxesOpenAndHaveInsides() {
        QuadMesh mesh = new QuadMesh(64, 64);
        mesh.box(-1, -1, -1, 1, 1, 1, QuadMesh.rect(0, 0, 8, 8), QuadMesh.rect(8, 0, 8, 8),
                QuadMesh.OPEN_FRONT | QuadMesh.OPEN_BOTTOM);
        List<Corner[]> faces = faces(mesh);
        check(faces.size() == 8, "4 closed sides, outside and inside: " + faces.size());
        for (Corner[] f : faces) {
            float cx = 0, cy = 0, cz = 0;
            for (Corner c : f) {
                cx += c.x / 4;
                cy += c.y / 4;
                cz += c.z / 4;
            }
            float[] w = winding(f);
            float out = w[0] * cx + w[1] * cy + w[2] * cz;     // centre of a face of a box round 0: points out
            boolean inside = f[0].u >= 8f / 64 - 1e-6;
            check(inside ? out < 0 : out > 0, "outside faces face out and inside faces face in");
            check(!(cz < -.99f && Math.abs(cx) < .01f && Math.abs(cy) < .01f), "no front face");
        }
        QuadMesh copy = mesh.copy();
        mesh.clear();
        check(mesh.size() == 0 && copy.size() == 8, "a copy keeps its faces when the mesh is cleared");
    }

    // ---- the Fool's cloak

    private static void cloakFitsTheMask() {
        QuadMesh hood = new QuadMesh(64, 64);
        FoolCloakShape.hood(hood, .5f);
        check(hood.size() > 10, "the hood has faces");
        for (Corner[] f : faces(hood))
            for (Corner c : f) {
                boolean inHead = Math.abs(c.x) < 4.75f && c.y > -8.6f && c.y < 0f && c.z > -4.2f && c.z < 5.45f;
                check(!inHead, "nothing of the hood cuts into the head, the mask's strap or its knot: " + c);
            }
        check(FoolCloakShape.HOOD_FRONT > -5.2f, "the mask's face (z -5.2) stands out of the hood");
        check(FoolCloakShape.HOOD_FRONT < -4.2f, "and the hood reaches past the mask's back");
    }

    private static void capeStaysBehind() {
        float[] angles = new float[FoolCloakShape.CAPE_SEGMENTS];
        for (float lean : new float[]{Cloth.MIN_ANGLE, .5f, 1f, Cloth.MAX_FALL_LEAN}) {
            java.util.Arrays.fill(angles, lean);
            for (float sway : new float[]{-Cloth.MAX_SWAY, 0, Cloth.MAX_SWAY}) {
                QuadMesh cape = new QuadMesh(64, 64);
                FoolCloakShape.cape(cape, angles, sway);
                check(cape.size() == FoolCloakShape.CAPE_SEGMENTS * 4 + 2, "each segment has 4 faces, plus top and hem");
                for (Corner[] f : faces(cape)) {
                    for (Corner c : f) {
                        check(Float.isFinite(c.x) && Float.isFinite(c.y) && Float.isFinite(c.z), "finite corners");
                        check(c.z >= FoolCloakShape.CAPE_Z - FoolCloakShape.CAPE_THICKNESS, "the cape never swings into the body: " + c);
                        check(c.v >= 0 && c.v <= .5f + 1e-6, "cape texture stays in its rows");
                    }
                }
            }
        }
        Cloth cloth = new Cloth(FoolCloakShape.CAPE_SEGMENTS);
        QuadMesh mesh = new QuadMesh(64, 64);
        FoolCloakShape.cape(mesh, cloth, .5f);
        float lowest = -1e9f;
        for (Corner[] f : faces(mesh)) for (Corner c : f) lowest = Math.max(lowest, c.y);
        check(lowest > 18 && lowest < FoolCloakShape.CAPE_TOP_Y + FoolCloakShape.CAPE_LENGTH + 1,
                "hanging still, it reaches down to the knees: " + lowest);
    }

    private static void mantleClosed() {
        QuadMesh mantle = new QuadMesh(64, 64);
        FoolCloakShape.mantle(mantle);
        check(mantle.size() == 4 * 2 + 1 + 4, "4 sides out and in, the top, 4 trim bands: " + mantle.size());
        for (Corner[] f : faces(mantle))
            for (Corner c : f) check(Math.abs(c.x) >= 4f || Math.abs(c.z) >= 2f || c.y < 0, "the mantle sits outside the body");
    }

    public static void main(String[] args) {
        clothHangsStill();
        clothFliesBehindARunner();
        clothRisesWhenFalling();
        clothSwaysAndIgnoresNonsense();
        quadsFaceTheWayAsked();
        boxesOpenAndHaveInsides();
        cloakFitsTheMask();
        capeStaysBehind();
        mantleClosed();
        System.out.println("WornLookTest: all passed");
    }
}
