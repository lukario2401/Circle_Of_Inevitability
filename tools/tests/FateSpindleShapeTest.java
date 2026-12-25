import net.lukario.circleofinevitability.client.fate_spindle.SpindleMotion;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Look;
import net.lukario.circleofinevitability.client.uniqueness.HandPlace;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * No game runtime needed: The Fate Spindle (SpindleShape, SpindleEye, SpindleThread, SpindlePen, SpindleMotion). Every texture spot
 * lies inside one zone, and what the world lights is painted solid; nothing is ever broken (NaN), at any age or look; it stays inside
 * its budget of faces, near and far; the shut eye shows neither ball nor iris, the open one the iris of whoever leads, and that only
 * changes behind closed lids; every thread in the air is held somewhere, and none runs through the arm that holds the spindle; the
 * left hand's is the right hand's mirrored; it stands upright in both views; and it eases from one look to the next without a jump.
 *
 *   J=src/main/java/net/lukario/circleofinevitability/client
 *   javac -d /tmp/spindle-tests $J/uniqueness/{QuadMesh,HandPlace}.java $J/fate_spindle/Spindle{Shape,Pen,Eye,Thread,Motion}.java \
 *       tools/tests/FateSpindleShapeTest.java
 *   java -cp /tmp/spindle-tests FateSpindleShapeTest          (from the root of the repo: it reads the texture)
 */
public class FateSpindleShapeTest {

    /** The most faces one spindle may ever draw, lit and glowing together: near, and from far off. */
    private static final int BUDGET = 6500, BUDGET_FAR = 3600;

    private static final String TEXTURE = "src/main/resources/assets/circle_of_inevitability/textures/item/fate_spindle_model.png";
    private static final String[] NAMES = {"cop", "whorl", "shaft", "back", "lid", "lid_low", "lip", "ball", "silver", "stud", "glint", "drop",
            "iris0", "iris1", "iris2", "iris3", "frame", "iron", "edge_red", "edge_cold", "thread_silver", "thread_white", "thread_dim", "thread_shine",
            "thread_river", "thread_night", "metal", "fade0", "fade1", "fade2", "fade3", "pulse0", "pulse1", "pulse2", "ball_light", "side", "band_shine",
            "band_river", "band"};
    private static final float[][] ZONES = {     // x, y, w, h: ZONES in tools/model_gen/fate_spindle/spindle.py
            {0, 0, 128, 48}, {128, 0, 128, 48}, {0, 48, 32, 96}, {32, 48, 96, 48}, {128, 48, 64, 40}, {192, 48, 64, 32}, {192, 80, 64, 8},
            {32, 96, 64, 40}, {96, 96, 32, 16}, {96, 112, 8, 8}, {112, 112, 16, 16}, {48, 144, 24, 16},
            {128, 88, 32, 32}, {160, 88, 32, 32}, {192, 88, 32, 32}, {224, 88, 32, 32}, {128, 120, 128, 18}, {0, 144, 32, 48}, {32, 144, 8, 48},
            {40, 144, 8, 48}, {0, 192, 24, 64}, {24, 192, 24, 64}, {48, 192, 8, 64}, {72, 192, 24, 64}, {96, 192, 24, 64}, {120, 192, 24, 64}, {144, 192, 24, 64},
            {168, 192, 8, 64}, {176, 192, 8, 64}, {184, 192, 8, 64}, {192, 192, 8, 64}, {200, 192, 8, 64}, {208, 192, 8, 64}, {216, 192, 8, 64},
            {72, 144, 64, 40}, {72, 184, 64, 8}, {136, 144, 32, 48}, {168, 144, 32, 48}, {200, 144, 32, 48}};

    private static final float[] AGES = {0, 17.3f, 60, 153, 999.5f, 40000, 2.0E6f};
    private static final int NOBODY = -1;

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

        boolean thread() {
            return zone.startsWith("thread") || zone.startsWith("band") || zone.startsWith("fade");
        }
    }

    private static List<Face> faces(HandPlace place, float age, Look look, boolean fine, boolean flip) {
        QuadMesh lit = new QuadMesh(SpindleShape.TEXTURE_WIDTH, SpindleShape.TEXTURE_HEIGHT);
        QuadMesh glow = new QuadMesh(SpindleShape.TEXTURE_WIDTH, SpindleShape.TEXTURE_HEIGHT);
        SpindleShape.spindle(lit, glow, place, age, look, fine, flip);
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

    private static List<Face> faces(float age, Look look) {
        return faces(HandPlace.still(), age, look, true, false);
    }

    /** The one zone all four of a face's texture spots lie in, or null. */
    private static String zone(float[][] c) {
        for (int i = 0; i < ZONES.length; i++) {
            boolean in = true;
            for (float[] p : c) {
                float u = p[3] * SpindleShape.TEXTURE_WIDTH, v = p[4] * SpindleShape.TEXTURE_HEIGHT;
                in &= u >= ZONES[i][0] - .01f && u <= ZONES[i][0] + ZONES[i][2] + .01f
                        && v >= ZONES[i][1] - .01f && v <= ZONES[i][1] + ZONES[i][3] + .01f;
            }
            if (in) return NAMES[i];
        }
        return null;
    }

    /** A state it can settle in, with a name for what goes wrong. */
    private record State(String name, SpindleMotion.Target target, int iris) {}

    private static List<State> states() {
        List<State> all = new ArrayList<>();
        all.add(new State("sealed", SpindleMotion.target(false, NOBODY, false, false), -1));
        all.add(new State("sealed, played", SpindleMotion.target(false, NOBODY, false, true), -1));
        for (int lady = NOBODY; lady < 3; lady++) {
            all.add(new State("unsealed, " + lady + " leads", SpindleMotion.target(true, lady, false, false), lady + 1));
            all.add(new State("played, " + lady + " leads", SpindleMotion.target(true, lady, false, true), lady + 1));
        }
        all.add(new State("being sealed", SpindleMotion.target(true, 1, true, false), 0));
        return all;
    }

    public static void main(String[] args) throws IOException {
        int near = 0, far = 0, sealed = 0;
        for (float age : AGES)
            for (State state : states()) {
                Look look = SpindleMotion.settled(state.target, age);
                String at = " at " + age + ", " + state.name;
                List<Face> faces = faces(age, look);
                near = Math.max(near, faces.size());
                if (state.iris < 0) sealed = Math.max(sealed, faces.size());
                int off = faces(HandPlace.still(), age, look, false, false).size();
                far = Math.max(far, off);
                check(faces.size() <= BUDGET && off <= BUDGET_FAR, faces.size() + " faces, " + off + " from far off" + at);
                for (Face face : faces) {
                    check(face.zone != null, "Every texture spot lies in one zone, not " + face.c[0][3] * 256 + " " + face.c[0][4] * 256 + at);
                    for (float[] p : face.c) for (float f : p) check(Float.isFinite(f), "No broken numbers" + at);
                    double reach = Math.hypot(face.mid(0), face.mid(2));
                    check(reach < 14.5 && face.mid(1) > SpindleShape.TOP - 1.5 && face.mid(1) < SpindleShape.POINT + 6, "Nothing flies away: " + face.zone + " " + reach + at);
                }
                eye(faces, state, at);
                if (look.weave() == 0) held(faces, at);
            }
        System.out.println("faces: " + sealed + " sealed, " + near + " at most, " + far + " from far off (budgets " + BUDGET + ", " + BUDGET_FAR + ")");

        body();
        solid();
        arm();
        motion();
        blinks();
        hands();
        looks();
        System.out.println("FateSpindleShapeTest: " + checks + " checks passed");
    }

    /** Shut there is nothing of the eye but lids and stitches; open it shows the iris of whoever leads, and no other. */
    private static void eye(List<Face> faces, State state, String at) {
        boolean ball = false;
        for (Face face : faces) {
            ball |= face.zone.startsWith("ball");
            if (face.zone.startsWith("iris")) check(face.zone.equals("iris" + state.iris), "The iris is of whoever leads, not " + face.zone + at);
        }
        check(state.iris >= 0 || !ball, "A shut eye shows nothing" + at);
    }

    /** Every thread is held: each run of thread that hangs together touches the cop, the shaft, the collar or a lid somewhere. */
    private static void held(List<Face> faces, String at) {
        List<Face> threads = new ArrayList<>();
        for (Face face : faces) if (face.thread()) threads.add(face);
        int[] of = new int[threads.size()];
        Map<Long, Integer> corners = new HashMap<>();
        for (int i = 0; i < of.length; i++) {
            of[i] = i;
            for (float[] p : threads.get(i).c) {
                long key = Math.round(p[0] * 2000d) * 73856093L ^ Math.round(p[1] * 2000d) * 19349663L ^ Math.round(p[2] * 2000d) * 83492791L;
                Integer other = corners.putIfAbsent(key, i);
                if (other != null) of[root(of, i)] = root(of, other);
            }
        }
        boolean[] held = new boolean[of.length];
        for (int i = 0; i < of.length; i++) {
            for (float[] p : threads.get(i).c) {
                double r = Math.hypot(p[0], p[2]);
                boolean spindle = p[1] > -3.7 && p[1] < 6.4 && r < (p[1] < 1.3 ? 1.0 : 2.4);
                boolean lid = p[1] < -3.4 && p[1] > -7.8 && Math.abs(p[0]) < 3.2 && p[2] < 0 && p[2] > -1.9;
                if (spindle || lid) held[root(of, i)] = true;
            }
        }
        for (int i = 0; i < of.length; i++) {
            Face face = threads.get(i);
            // the lens of light either side of a string that trembles hangs together with nothing, but lies on it
            boolean blur = face.zone.equals("fade3") && Math.abs(face.c[0][3] - face.c[1][3]) * 256 > 7.9f;
            if (!blur) check(held[root(of, i)], "No thread begins in the air: " + face.zone + " at " + face.mid(0) + ", " + face.mid(1) + ", " + face.mid(2) + at);
        }
    }

    private static int root(int[] of, int i) {
        while (of[i] != i) i = of[i] = of[of[i]];
        return i;
    }

    /** As tall as it says, the whorl its widest part, everything turned looks away from the axis. */
    private static void body() {
        float top = 9, bottom = -9, wide = 0;
        for (Face face : faces(0, Look.SEALED)) {
            float r = (float) Math.hypot(face.mid(0), face.mid(2)), out = face.mid(0) * face.c[0][5] + face.mid(2) * face.c[0][7];
            if ((face.zone.equals("cop") || face.zone.equals("shaft") || face.zone.equals("iron")) && r > .05f) check(out > 0, "It looks out: " + face.zone + " at " + face.mid(1));
            if (face.zone.equals("whorl") && face.mid(1) > 6.35f && face.mid(1) < 7) check(out > 0, "The rim looks out");
            for (float[] p : face.c) {
                top = Math.min(top, p[1]);
                bottom = Math.max(bottom, p[1]);
                if (face.zone.equals("whorl")) wide = Math.max(wide, (float) Math.hypot(p[0], p[2]));
            }
        }
        check(Math.abs(top - SpindleShape.TOP) < .15f, "Its top is where it says: " + top);
        check(Math.abs(bottom - SpindleShape.POINT) < .01f, "Its point is where it says: " + bottom);
        check(Math.abs(wide - SpindleShape.WHORL_RADIUS) < .01f && wide > SpindleShape.COP_WIDEST + 1, "The whorl stands out past the thread");
    }

    /** What the world lights is there or not, never half: the game sorts nothing wrong in it. */
    private static void solid() throws IOException {
        File file = new File(TEXTURE);
        check(file.exists(), "Run it from the root of the repo: no " + TEXTURE);
        BufferedImage image = ImageIO.read(file);
        check(image.getWidth() == SpindleShape.TEXTURE_WIDTH && image.getHeight() == SpindleShape.TEXTURE_HEIGHT, "The texture is as big as the shape says");
        boolean[] seen = new boolean[NAMES.length];
        for (State state : states())
            for (Face face : faces(60, SpindleMotion.settled(state.target, 60)))
                if (!face.glows) seen[List.of(NAMES).indexOf(face.zone)] = true;
        for (int i = 0; i < NAMES.length; i++) {
            if (!seen[i]) continue;
            for (int x = (int) ZONES[i][0]; x < ZONES[i][0] + ZONES[i][2]; x++)
                for (int y = (int) ZONES[i][1]; y < ZONES[i][1] + ZONES[i][3]; y++) {
                    int alpha = image.getRGB(x, y) >>> 24;
                    check(alpha == 0 || alpha == 255, "Solid: " + NAMES[i] + " at " + x + ", " + y + " is " + alpha);
                }
        }
    }

    /** Loose thread floats round the hand that holds it, not through it. */
    private static void arm() {
        for (State state : states()) {
            if (state.iris < 0) continue;
            for (boolean slim : new boolean[]{false, true}) {
                int in = 0, all = 0;
                for (float age = 30; age < 900; age += 13.7f)
                    for (Face face : faces(SpindleShape.inHand(true, slim, false, age), age, SpindleMotion.settled(state.target, age), true, false)) {
                        if (!face.glows || !face.thread()) continue;
                        all++;
                        float x = face.mid(0), y = face.mid(1), z = face.mid(2);     // the arm: x from -3 (slim: -2) to 1, down to 10, z -2 to 2
                        if (x > (slim ? -2 : -3) + .05f && x < .95f && y > -2 && y < 9.95f && z > -1.95f && z < 1.95f) in++;
                    }
                check(in <= all * .006, "No thread runs through the arm: " + in + " of " + all + ", " + state.name);
            }
        }
    }

    /** Easing: no jumps, lids that open a little too wide and settle, sealing that ends shut and wound. */
    private static void motion() {
        SpindleMotion motion = new SpindleMotion();
        float age = 500;
        Look last = motion.step(age, SpindleMotion.target(false, NOBODY, false, false));
        check(last.open() == 0 && last.loose() == 0, "The first look is taken at once");
        Object[][] story = {{false, NOBODY, false, false, 60}, {true, NOBODY, false, false, 200}, {true, 0, false, false, 120}, {true, 1, false, false, 120}, {true, 2, false, true, 120},
                {true, 2, false, false, 120}, {true, NOBODY, true, false, 200}, {false, NOBODY, false, false, 120}, {false, NOBODY, false, true, 100}};
        float widest = 0, spun = 0;
        for (Object[] part : story) {
            SpindleMotion.Target target = SpindleMotion.target((boolean) part[0], (int) part[1], (boolean) part[2], (boolean) part[3]);
            for (int i = 0; i < (int) part[4] * 2; i++) {
                age += .5f;
                Look now = motion.step(age, target);
                check(Math.abs(now.open() - last.open()) < .10f && Math.abs(now.loose() - last.loose()) < .06f && Math.abs(now.play() - last.play()) < .10f
                        && Math.abs(now.gather() - last.gather()) < .06f && Math.abs(now.weave() - last.weave()) < .06f && Math.abs(now.judge() - last.judge()) < .06f
                        && Math.abs(now.spun() - last.spun()) < 6 && Math.abs(now.gazeX() - last.gazeX()) < .5f && now.run() > last.run(), "It eases, it never jumps: " + last + " to " + now);
                check(now.loose() < .06f || now.open() > .08f || !(boolean) part[0], "Nothing comes loose before the stitches give");
                widest = Math.max(widest, now.open());
                last = now;
            }
            check(Math.abs(last.open() - target.open()) < .02f && Math.abs(last.loose() - target.loose()) < .02f && Math.abs(last.play() - target.play()) < .02f,
                    "It arrives: " + last + " for " + target);
            if (target.sealing()) check(last.spun() < spun, "While it is being sealed the whorl turns back");
            spun = last.spun();
        }
        check(last.open() == 0 && last.loose() == 0, "Sealed, it is shut and wound to the last thread");
        check(widest > 1.02f && widest <= 1.2f, "The eye opens a little too wide and settles: " + widest);
        Look again = motion.step(age - .4f, SpindleMotion.target(false, NOBODY, false, true));
        check(again.run() == last.run(), "Drawn twice in one frame, it doesn't move twice");
        check(motion.step(3, SpindleMotion.target(true, 2, false, false)).judge() == 1, "After another life's clock it starts from what it shows");
        // slow frames and fast ones get it to the same place
        SpindleMotion slow = new SpindleMotion(), fast = new SpindleMotion();
        SpindleMotion.Target from = SpindleMotion.target(false, NOBODY, false, false), to = SpindleMotion.target(true, 0, false, false);
        slow.step(0, from);
        fast.step(0, from);
        for (int i = 1; i <= 100; i++) fast.step(i * .25f, to);
        Look a = fast.step(25, to), b = null;
        for (int i = 1; i <= 10; i++) b = slow.step(i * 2.5f, to);
        check(Math.abs(a.open() - b.open()) < .01f && Math.abs(a.loose() - b.loose()) < .01f && Math.abs(a.spun() - b.spun()) < .1f, "As far at 8 frames a second as at 80");
        // a tangle of clocks (two worlds, a long freeze, nonsense) breaks nothing
        for (float t : new float[]{Float.NaN, -5, 1.0E9f, 0, 12, 11.5f, 4000, Float.POSITIVE_INFINITY, 20}) {
            Look odd = motion.step(t, to);
            for (float f : new float[]{odd.open(), odd.loose(), odd.spun(), odd.run(), odd.gazeX(), odd.gazeY()}) check(Float.isFinite(f), "Any clock will do: " + t + " gave " + odd);
        }
    }

    /** The iris changes only while the lids are shut: between two that differ there is always a moment without any. */
    private static void blinks() {
        for (int from = NOBODY; from < 3; from++)
            for (int to = NOBODY; to < 3; to++) {
                if (from == to) continue;
                SpindleMotion motion = new SpindleMotion();
                motion.step(1000, SpindleMotion.target(true, from, false, false));
                String shown = "iris" + (from + 1), last = shown;
                for (float age = 1001; age < 1100; age++) {     // as few looks as there are ticks
                    String now = null;
                    for (Face face : faces(age, motion.step(age, SpindleMotion.target(true, to, false, false)))) if (face.zone.startsWith("iris")) now = face.zone;
                    check(now == null || last == null || now.equals(last), "The eye is shut while its iris changes, " + last + " to " + now);
                    last = now;
                    if (now != null) shown = now;
                }
                check(shown.equals("iris" + (to + 1)), "It ends with hers: " + shown);
            }
    }

    /** The left hand's is the right hand's in a mirror, and it stands upright in both views. */
    private static void hands() {
        Look look = SpindleMotion.settled(SpindleMotion.target(true, 1, false, false), 77);
        for (boolean slim : new boolean[]{false, true})
            for (boolean first : new boolean[]{false, true}) {
                List<Face> right = faces(SpindleShape.inHand(true, slim, first, 77), 77, look, true, first);
                List<Face> left = faces(SpindleShape.inHand(false, slim, first, 77), 77, look, true, first);
                check(right.size() == left.size(), "Both hands draw the same");
                for (int i = 0; i < right.size(); i++) {
                    Face r = right.get(i), l = left.get(i);
                    check(r.zone.equals(l.zone) && r.glows == l.glows, "...the same faces");
                    for (int k : new int[]{0, 1, 2, 5, 6, 7})
                        check(Math.abs(r.mid(k) * (k % 5 == 0 ? -1 : 1) - l.mid(k)) < 1e-3, "...mirrored left to right");
                }
            }
        // on an arm raised as the game raises it: upright, the eye clear of the arm and looking ahead
        double raise = Math.toRadians(-HandPlace.ARM_RAISE);
        for (boolean slim : new boolean[]{false, true}) {
            double[] top = {0, 99, 0}, bottom = {0, -99, 0};
            for (Face face : faces(SpindleShape.inHand(true, slim, false, 0), 0, Look.SEALED, true, false)) {
                double y = face.mid(1) * Math.cos(raise) - face.mid(2) * Math.sin(raise), z = face.mid(1) * Math.sin(raise) + face.mid(2) * Math.cos(raise);
                if (face.zone.equals("metal") && y < top[1]) top = new double[]{face.mid(0), y, z};
                if (face.zone.equals("iron") && y > bottom[1]) bottom = new double[]{face.mid(0), y, z};
                if (face.zone.equals("lid")) {
                    check(face.mid(2) < -2.4, "The lids stand before the arm: " + face.mid(2));
                }
            }
            double tall = bottom[1] - top[1];
            check(tall > 15 && tall < 17.5, "15 to 17 pixels tall: " + tall);
            check(Math.hypot(top[0] - bottom[0], top[2] - bottom[2]) < tall * .2, "It stands nearly upright in third person");
        }
        // your own view: HandGear's armTransform written out again, to see that inHand undoes it
        for (boolean right : new boolean[]{true, false}) {
            double[][] arm = armTransform(right);
            double top = -9, eyeX = 0, eyeY = 0, whorlY = 0, near = -9;
            int lids = 0, whorls = 0;
            for (Face face : faces(SpindleShape.inHand(right, false, true, 0), 0, Look.SEALED, true, true)) {
                double[] at = apply(arm, face.mid(0) / 16, face.mid(1) / 16, face.mid(2) / 16);
                near = Math.max(near, at[2]);
                top = Math.max(top, at[1] / -at[2]);
                if (face.zone.equals("lid")) {
                    eyeX += at[0] / -at[2];
                    eyeY += at[1] / -at[2];
                    lids++;
                } else if (face.zone.equals("whorl")) {
                    whorlY += at[1] / -at[2];
                    whorls++;
                }
            }
            // on the screen: 1 is 45 degrees off; the crosshair is 0, 0 and the lower edge .70 down at 70 degrees of view
            check(right ? eyeX / lids > .5 && eyeX / lids < .85 : eyeX / lids < -.5 && eyeX / lids > -.85, "The eye is well to its own side: " + eyeX / lids);
            check(top < -.02 && eyeY / lids < -.08, "...below the crosshair: " + top);
            check(whorlY / whorls > -.72, "...and the whorl is still on the screen: " + whorlY / whorls);
            check(near < -.6, "...not in your face: " + near);
        }
    }

    private static double[][] armTransform(boolean right) {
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
        Look look = new Look(7, -3, Float.NaN, 99, 2, Float.POSITIVE_INFINITY, Float.NaN, Float.NEGATIVE_INFINITY, 9, Float.NaN);
        check(look.open() == 1.2f && look.loose() == 0 && look.gather() == 0 && look.weave() == 1 && look.judge() == 1 && look.play() == 1 && look.spun() == 0 && look.run() == 0
                && look.gazeX() == 1 && look.gazeY() == 0, "Look keeps its numbers sane: " + look);
        check(faces(0, null).size() == faces(0, Look.SEALED).size(), "No look is the sealed one");
        check(SpindleMotion.target(true, 7, false, false).lead() == 0 && SpindleMotion.target(false, 1, false, false).lead() == 0, "Nobody leads who isn't there, nor behind a shut eye");
        // half way from any look to any other nothing breaks either
        for (float t = 0; t <= 1.2f; t += .04f)
            for (Look half : new Look[]{new Look(t, Math.max(0, t - .2f), t, 0, 1 - Math.min(1, t), 0, 40 * t, 9, t, -t), new Look(1 - Math.min(1, t), t, 0, t, 0, t, -90 * t, 5, -t, t)})
                for (Face face : faces(30 + t, half)) {
                    check(face.zone != null, "Every spot in one zone half way: " + half);
                    for (float[] p : face.c) for (float f : p) check(Float.isFinite(f), "No broken numbers half way: " + half);
                }
    }
}
