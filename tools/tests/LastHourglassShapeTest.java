import net.lukario.circleofinevitability.client.last_hourglass.HourglassGlass;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassMotion;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassSand;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Look;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Place;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * No game runtime needed: The Last Hourglass (HourglassShape, HourglassGlass, HourglassSand, HourglassMotion). Whole
 * glass is closed all round both bulbs but for the one chip, its skins look out and in; the sand never touches it; the
 * sand only sinks from Hour to Hour and the heap only grows; every texture spot lies inside one zone; nothing is ever
 * broken (NaN), at any age or look; it stays inside its budget of faces; the left hand's is the right hand's mirrored; it
 * stands upright in both views; and it eases from one look to the next without a jump.
 *
 *   J=src/main/java/net/lukario/circleofinevitability/client
 *   javac -d /tmp/hourglass-tests $J/uniqueness/QuadMesh.java $J/last_hourglass/Hourglass{Shape,Glass,Sand,Motion}.java \
 *       tools/tests/LastHourglassShapeTest.java
 *   java -cp /tmp/hourglass-tests LastHourglassShapeTest
 */
public class LastHourglassShapeTest {

    /** The most faces one hourglass may ever draw, lit and glowing together. */
    private static final int BUDGET = 3500;

    private static final String[] NAMES = {"clock", "rim", "post", "knob", "ring", "break", "pane0", "pane1", "pane2", "pane3",
            "pane_back", "edge", "fin", "crack0", "crack1", "crack2", "sheen", "sheen_small", "broken0", "broken1", "broken2", "broken3",
            "ember", "ember_low", "stream", "ribbon", "face", "hand", "glint", "grain", "ash", "spark", "sand", "sand_side"};
    private static final float[][] ZONES = {     // x, y, w, h: ZONES in tools/model_gen/last_hourglass/hourglass.py
            {0, 0, 128, 24}, {0, 24, 128, 24}, {240, 64, 16, 64}, {0, 112, 32, 16}, {32, 112, 32, 8}, {32, 120, 16, 8},
            {128, 0, 32, 32}, {160, 0, 32, 32}, {192, 0, 32, 32}, {224, 0, 32, 32},
            {128, 32, 32, 32}, {160, 32, 32, 8}, {160, 40, 32, 8}, {192, 32, 32, 4}, {192, 36, 32, 4}, {192, 40, 32, 4},
            {224, 32, 16, 32}, {240, 32, 16, 16}, {176, 64, 32, 32}, {208, 64, 32, 32}, {176, 96, 32, 32}, {208, 96, 32, 32},
            {0, 48, 128, 32}, {0, 80, 128, 32}, {128, 64, 16, 64}, {144, 64, 16, 64}, {192, 44, 20, 20}, {112, 112, 16, 16},
            {96, 112, 8, 8}, {104, 112, 8, 8}, {96, 120, 8, 8}, {104, 120, 8, 8}, {0, 128, 128, 128}, {128, 128, 128, 128}};
    /** What is made of sand (and must stay off whole glass). */
    private static final List<String> SAND = List.of("sand", "sand_side", "stream", "grain", "face", "hand", "glint", "ember", "ember_low");

    private static final float[] AGES = {0, 17.3f, 60, 153, 999.5f, 40000, 2.0E6f};

    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    /** One face: four corners of {x, y, z, u, v, nx, ny, nz}, and the zone its texture lies in. */
    private record Face(float[][] c, String zone, boolean glows) {
        float mid(int k) {
            return (c[0][k] + c[1][k] + c[2][k] + c[3][k]) / 4;
        }
    }

    private static List<Face> faces(Place place, float age, Look look) {
        QuadMesh lit = new QuadMesh(HourglassShape.TEXTURE_WIDTH, HourglassShape.TEXTURE_HEIGHT);
        QuadMesh glow = new QuadMesh(HourglassShape.TEXTURE_WIDTH, HourglassShape.TEXTURE_HEIGHT);
        HourglassShape.hourglass(lit, glow, place, age, look);
        List<Face> all = new ArrayList<>();
        for (QuadMesh mesh : new QuadMesh[]{lit, glow}) {
            float[][][] now = {new float[4][]};
            int[] n = {0};
            mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
                now[0][n[0]++ % 4] = new float[]{x, y, z, u, v, nx, ny, nz};
                if (n[0] % 4 == 0) {
                    all.add(new Face(now[0], zone(now[0]), mesh == glow));
                    now[0] = new float[4][];
                }
            });
        }
        return all;
    }

    /** The one zone all four of a face's texture spots lie in, or null. */
    private static String zone(float[][] c) {
        for (int i = 0; i < ZONES.length; i++) {
            boolean in = true;
            for (float[] p : c) {
                float u = p[3] * HourglassShape.TEXTURE_WIDTH, v = p[4] * HourglassShape.TEXTURE_HEIGHT;
                in &= u >= ZONES[i][0] - .01f && u <= ZONES[i][0] + ZONES[i][2] + .01f
                        && v >= ZONES[i][1] - .01f && v <= ZONES[i][1] + ZONES[i][3] + .01f;
            }
            if (in) return NAMES[i];
        }
        return null;
    }

    private static List<HourglassMotion.Target> targets() {
        List<HourglassMotion.Target> all = new ArrayList<>();
        all.add(HourglassMotion.target(0, false, false, false));
        all.add(HourglassMotion.target(0, false, true, false));     // a small Ragnarok while it is still sealed
        for (int hour = 0; hour < 4; hour++) {
            all.add(HourglassMotion.target(hour, true, false, false));
            all.add(HourglassMotion.target(hour, true, false, true));
            all.add(HourglassMotion.target(hour, true, true, false));
        }
        return all;
    }

    public static void main(String[] args) {
        int most = 0, sealed = 0;
        for (float age : AGES)
            for (HourglassMotion.Target target : targets()) {
                Look look = HourglassMotion.settled(target, age);
                List<Face> faces = faces(Place.still(), age, look);
                most = Math.max(most, faces.size());
                if (target.burst() == 0 && target.ash() == 0) sealed = Math.max(sealed, faces.size());
                check(faces.size() <= BUDGET, faces.size() + " faces at " + target);
                for (Face face : faces) {
                    check(face.zone != null, "Every texture spot lies in one zone, " + face.c[0][3] * 256 + " " + face.c[0][4] * 256
                            + " at " + target);
                    for (float[] p : face.c)
                        for (float f : p) check(Float.isFinite(f), "No broken numbers at " + age + ", " + target);
                    double reach = Math.hypot(face.mid(0), face.mid(2));
                    check(reach < 6 && Math.abs(face.mid(1)) < 7.5, "Nothing flies away: " + face.zone + " at " + reach);
                    if (target.burst() == 0) whole(face);
                }
                if (target.burst() == 0) closed(faces);
            }
        System.out.println("faces: " + sealed + " sealed, " + most + " at most (budget " + BUDGET + ")");

        frame();
        hours();
        motion();
        hands();
        looks();
        System.out.println("LastHourglassShapeTest: " + checks + " checks passed");
    }

    /** Whole glass: its skins lie on the bulbs, look the right way, and nothing of sand touches the inner one. */
    private static void whole(Face face) {
        float nx = face.c[0][5], ny = face.c[0][6], nz = face.c[0][7];
        if (face.zone.startsWith("pane")) {
            boolean back = face.zone.equals("pane_back");
            float out = face.mid(0) * nx + face.mid(2) * nz;
            check(back ? out < 0 : out > 0, "The outer skin looks out and the inner one in");
            for (float[] p : face.c) {
                double r = Math.hypot(p[0], p[2]), want = HourglassGlass.radius(p[1]) - (back ? HourglassGlass.THICKNESS : 0);
                check(Math.abs(r - want) < 2e-3, "The glass lies on the bulb: " + r + " not " + want);
            }
        }
        check(!face.zone.startsWith("broken") && !face.zone.equals("ribbon"), "Whole glass has no loose shards and no ribbons");
        if (SAND.contains(face.zone)) for (float[] p : face.c) {
            // the skins are flat between their corners, so the glass comes in a little there
            double r = Math.hypot(p[0], p[2]), glass = (HourglassGlass.radius(p[1]) - HourglassGlass.THICKNESS) * Math.cos(Math.PI / 24);
            check(r < glass || Math.abs(p[1]) < .7f && r < .5f, "Sand keeps off the glass: " + face.zone + " at " + r + " of " + glass
                    + ", height " + p[1]);
        }
    }

    /** A line from the axis outward meets whole glass exactly once at every height and angle; only through the chip it meets none. */
    private static void closed(List<Face> faces) {
        List<Face> skin = new ArrayList<>();
        for (Face face : faces) if (face.zone.startsWith("pane") && !face.zone.equals("pane_back")) skin.add(face);
        int holes = 0, all = 0;
        for (int side = -1; side <= 1; side += 2)
            for (float h = .32f; h < 3.8f; h += .17f)
                for (int i = 0; i < 40; i++) {
                    double a = 2 * Math.PI * (i + .37) / 40;
                    int hits = 0;
                    for (Face f : skin)
                        if (hit(f.c[0], f.c[1], f.c[2], a, side * h) || hit(f.c[2], f.c[3], f.c[0], a, side * h)) hits++;
                    all++;
                    if (hits == 0) {
                        holes++;
                        check(side < 0 && h > 1.6f && h < 3.4f, "The only hole is the chip in the upper bulb, not at " + side * h);
                    } else check(hits <= 2, "One skin, not " + hits);     // 2: exactly on a seam
                }
        check(holes > 0 && holes < all / 60, "One small chip is missing: " + holes + " of " + all);
    }

    /** True if a level line from the axis at 'angle' and height y goes through the triangle. */
    private static boolean hit(float[] p, float[] q, float[] r, double angle, float y) {
        double dx = Math.cos(angle), dz = Math.sin(angle);
        double e1x = q[0] - p[0], e1y = q[1] - p[1], e1z = q[2] - p[2], e2x = r[0] - p[0], e2y = r[1] - p[1], e2z = r[2] - p[2];
        double hx = -dz * e2y, hy = dz * e2x - dx * e2z, hz = dx * e2y, det = e1x * hx + e1y * hy + e1z * hz;
        if (Math.abs(det) < 1e-9) return false;
        double sx = -p[0], sy = y - p[1], sz = -p[2], u = (sx * hx + sy * hy + sz * hz) / det;
        double qx = sy * e1z - sz * e1y, qy = sz * e1x - sx * e1z, qz = sx * e1y - sy * e1x;
        double v = (dx * qx + dz * qz) / det, t = (e2x * qx + e2y * qy + e2z * qz) / det;
        return u >= -1e-4 && v >= -1e-4 && u + v <= 1.0001 && t > 0;
    }

    /** The discs look away from the glass, their rims outward, and they are the widest part. */
    private static void frame() {
        float low = 0, high = 0, wide = 0;
        for (Face face : faces(Place.still(), 0, Look.SEALED)) {
            float ny = face.c[0][6], out = face.mid(0) * face.c[0][5] + face.mid(2) * face.c[0][7];
            if (face.zone.equals("clock")) check(face.mid(1) > 0 ? ny > -.2f : ny < .2f, "A disc's clock face looks away from the glass");
            boolean edge = face.zone.equals("rim") && Math.abs(ny) < .3f && Math.hypot(face.mid(0), face.mid(2)) > 3.3;
            if (edge) check(out > 0, "The rim looks out");
            if (!face.zone.equals("clock") && !face.zone.equals("rim")) continue;
            for (float[] p : face.c) {
                low = Math.min(low, p[1]);
                high = Math.max(high, p[1]);
                wide = Math.max(wide, (float) Math.hypot(p[0], p[2]));
            }
        }
        check(Math.abs(high - HourglassShape.HALF_HEIGHT) < .01f && Math.abs(low + HourglassShape.HALF_HEIGHT) < .01f, "As tall as it says");
        check(Math.abs(wide - HourglassShape.DISC_RADIUS) < .01f && wide > HourglassGlass.WIDEST + 1, "The discs stand out past the glass");
        for (float h = 0; h <= 4.1f; h += .01f)
            check(HourglassGlass.radius(h) <= HourglassGlass.WIDEST && HourglassGlass.radius(h) > .3f
                            && HourglassGlass.radius(h) == HourglassGlass.radius(-h),
                    "Two bulbs alike, never wider than they say, joined by a neck");
    }

    /** From Hour to Hour the sand only sinks above and rises below. */
    private static void hours() {
        float above = 9, peak = 9;
        for (int hour = 0; hour < 4; hour++) {
            float level = HourglassMotion.target(hour, true, false, false).level();
            check(level < above, "Each Hour has less sand above");
            check(HourglassSand.peak(level) < peak, "...and a higher heap below");
            above = level;
            peak = HourglassSand.peak(level);
        }
        check(above == 0, "At Midnight none is left above");
        check(peak > .6f, "The heap never reaches the neck");
        for (float l = 0; l < 1; l += .01f)
            check(HourglassSand.surface(l) <= HourglassSand.surface(l + .01f)
                    && HourglassSand.peak(l) <= HourglassSand.peak(l + .01f) + 1e-4, "More above is always less below");
        check(HourglassMotion.target(3, true, false, false).ember() > .5f
                && HourglassMotion.target(2, true, false, false).ember() == 0, "It burns from Midnight");
        check(HourglassMotion.target(7, true, false, false).level() == 1, "An Hour there isn't is Morning");
    }

    /** Easing: no jumps, a burst that swings a little too far, sealing that ends in whole glass, sand that only falls. */
    private static void motion() {
        HourglassMotion motion = new HourglassMotion();
        float age = 500;
        Look last = motion.step(age, HourglassMotion.target(0, false, false, false));
        check(last.burst() == 0 && Math.abs(last.level() - HourglassMotion.SEALED_LEVEL) <= HourglassMotion.BREATH,
                "The first look is taken at once");
        Object[][] story = {{0, true, false, false, 60}, {1, true, false, false, 200}, {2, true, false, false, 200}, {3, true, false, false, 200},
                {3, true, true, false, 200}, {3, true, false, true, 600}, {0, false, false, false, 60}};
        float most = 0;
        for (Object[] part : story) {
            HourglassMotion.Target target = HourglassMotion.target((int) part[0], (boolean) part[1], (boolean) part[2], (boolean) part[3]);
            for (int i = 0; i < (int) part[4] * 2; i++) {
                age += .5f;
                Look now = motion.step(age, target);
                check(now.fallen() > last.fallen(), "The sand only ever falls");
                check(Math.abs(now.burst() - last.burst()) < .2f && Math.abs(now.level() - last.level()) < .04f
                        && Math.abs(now.ember() - last.ember()) < .05f && Math.abs(now.flow() - last.flow()) < .5f, "It eases, it never jumps");
                if ((boolean) part[1] && !(boolean) part[3]) check(now.level() <= last.level() + .02f, "While the Hours pass it only sinks");
                most = Math.max(most, now.burst());
                last = now;
            }
            check(Math.abs(last.burst() - target.burst()) < .03f && Math.abs(last.level() - target.level()) < .03f,
                    "It arrives: " + last + " for " + target);
        }
        check(last.burst() == 0, "Sealed, the glass is whole again");
        check(most > 1.05f && most < 1.35f, "It bursts a little too far and swings back: " + most);
        Look again = motion.step(age - .4f, HourglassMotion.target(0, false, false, false));
        check(again.fallen() == last.fallen(), "Drawn twice in one frame, it doesn't move twice");
        check(motion.step(3, HourglassMotion.target(3, true, false, false)).burst() == 1,
                "After another life's clock it starts from what it shows");
        // slow frames and fast ones get it to the same place
        HourglassMotion slow = new HourglassMotion(), fast = new HourglassMotion();
        HourglassMotion.Target from = HourglassMotion.target(0, false, false, false), to = HourglassMotion.target(1, true, false, false);
        slow.step(0, from);
        fast.step(0, from);
        for (int i = 1; i <= 100; i++) fast.step(i * .25f, to);
        Look a = fast.step(25, to), b = null;
        for (int i = 1; i <= 10; i++) b = slow.step(i * 2.5f, to);
        check(Math.abs(a.burst() - b.burst()) < .01f && Math.abs(a.level() - b.level()) < .01f && Math.abs(a.fallen() - b.fallen()) < .1f,
                "As far at 8 frames a second as at 80");
    }

    /** The left hand's is the right hand's in a mirror, and it stands upright in both views. */
    private static void hands() {
        Look look = HourglassMotion.settled(HourglassMotion.target(1, true, false, false), 77);
        for (boolean slim : new boolean[]{false, true})
            for (boolean first : new boolean[]{false, true}) {
                List<Face> right = faces(HourglassShape.inHand(true, slim, first, 77), 77, look);
                List<Face> left = faces(HourglassShape.inHand(false, slim, first, 77), 77, look);
                check(right.size() == left.size(), "Both hands draw the same");
                for (int i = 0; i < right.size(); i++) {
                    Face r = right.get(i), l = left.get(i);
                    check(r.zone.equals(l.zone) && r.glows == l.glows, "...the same faces");
                    for (int k : new int[]{0, 1, 2, 5, 6, 7})
                        check(Math.abs(r.mid(k) * (k % 5 == 0 ? -1 : 1) - l.mid(k)) < 1e-3, "...mirrored left to right");
                }
            }
        // on an arm raised as the game raises it: upright, level with the hand and in front of it
        double raise = Math.toRadians(-HourglassShape.ARM_RAISE);
        for (boolean slim : new boolean[]{false, true}) {
            float[] top = {0, 99, 0}, bottom = {0, -99, 0};
            for (Face face : faces(HourglassShape.inHand(true, slim, false, 0), 0, Look.SEALED)) {
                if (!face.zone.equals("clock")) continue;
                float x = face.mid(0), y = (float) (face.mid(1) * Math.cos(raise) - face.mid(2) * Math.sin(raise));
                float z = (float) (face.mid(1) * Math.sin(raise) + face.mid(2) * Math.cos(raise));
                if (y < top[1]) top = new float[]{x, y, z};
                if (y > bottom[1]) bottom = new float[]{x, y, z};
            }
            check(Math.abs(top[0] - bottom[0]) < .7f && Math.abs(top[2] - bottom[2]) < .7f, "It stands upright in third person");
            check(bottom[1] - top[1] > 9 && bottom[1] - top[1] < 11.2f, "9 to 11 pixels tall: " + (bottom[1] - top[1]));
        }
        // your own view: HandGear's armTransform written out again, to see that inHand undoes it
        for (boolean right : new boolean[]{true, false}) {
            double[][] arm = arm(right);
            double topY = -9, bottomY = 9, topX = 0, bottomX = 0, near = -9;
            for (Face face : faces(HourglassShape.inHand(right, false, true, 0), 0, Look.SEALED)) {
                double[] at = apply(arm, face.mid(0) / 16, face.mid(1) / 16, face.mid(2) / 16);
                near = Math.max(near, at[2]);
                if (!face.zone.equals("clock")) continue;
                if (at[1] > topY) {
                    topY = at[1];
                    topX = at[0];
                }
                if (at[1] < bottomY) {
                    bottomY = at[1];
                    bottomX = at[0];
                }
            }
            check(Math.abs(topX - bottomX) < .12, "It stands upright in your own view");
            check(right ? topX > .35 : topX < -.35, "...on its own side");
            check(topY < 0 && bottomY > -.8 && near < -.6, "...below the middle of the screen, not in your face");
        }
    }

    private static double[][] arm(boolean right) {
        double f = right ? 1 : -1;
        double[][] m = {{1, 0, 0, 0}, {0, 1, 0, 0}, {0, 0, 1, 0}};
        m = move(m, f * .64, -.6, -.72);
        m = turn(m, 1, f * 45);
        m = move(m, -f, 3.6, 3.5);
        m = turn(m, 2, f * 120);
        m = turn(m, 0, 200);
        m = turn(m, 1, f * -135);
        m = move(m, f * 5.6, 0, 0);
        m = move(m, f * -5 / 16, 2 / 16., 0);
        return turn(m, 2, f * Math.toDegrees(.1));
    }

    private static double[] apply(double[][] m, double x, double y, double z) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) out[i] = m[i][0] * x + m[i][1] * y + m[i][2] * z + m[i][3];
        return out;
    }

    private static double[][] move(double[][] m, double x, double y, double z) {
        double[] at = apply(m, x, y, z);
        double[][] out = new double[3][];
        for (int i = 0; i < 3; i++) out[i] = new double[]{m[i][0], m[i][1], m[i][2], at[i]};
        return out;
    }

    private static double[][] turn(double[][] m, int axis, double degrees) {
        double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
        int a = (axis + 1) % 3, b = (axis + 2) % 3;
        double[][] out = new double[3][];
        for (int i = 0; i < 3; i++) {
            out[i] = m[i].clone();
            out[i][a] = m[i][a] * c + m[i][b] * s;
            out[i][b] = m[i][b] * c - m[i][a] * s;
        }
        return out;
    }

    private static void looks() {
        Look look = new Look(7, -3, Float.NaN, 99, 2, Float.POSITIVE_INFINITY);
        check(look.level() == 1 && look.burst() == 0 && look.ember() == 0 && look.flow() == 8 && look.ash() == 1 && look.fallen() == 0,
                "Look keeps its numbers sane");
        check(faces(Place.still(), 0, null).size() == faces(Place.still(), 0, Look.SEALED).size(), "No look is the sealed one");
        // in between the whole and the broken glass nothing breaks either
        for (float burst = 0; burst <= 1.4f; burst += .02f)
            for (Face face : faces(Place.still(), 30, new Look(.8f, burst, .5f, 2, .5f, 40)))
                for (float[] p : face.c) for (float f : p) check(Float.isFinite(f), "No broken numbers half way");
    }
}
