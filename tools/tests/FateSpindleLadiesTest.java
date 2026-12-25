package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * No game runtime needed: what stands round the bearer of the unsealed Fate Spindle (LadiesFigure, LadiesPlaces, RiverCourse, EdictWordsLine, EdictWordsLash,
 * BladeBound) and the mesh it is all made in (LiveMesh). Nothing is ever broken (NaN), at any age or state; everything keeps inside its bounds, its
 * budget of faces and its picture; whatever is pushed is popped; the hair lies on the cloth and not in it; the one who leads stands before the others,
 * all of them behind the bearer, none before a camera; every state settles, and what ends is gone; the river lies on the ground it is given; the
 * laws hang over the view; the blade is no mirror image in either hand.
 *
 *   J=src/main/java/net/lukario/circleofinevitability
 *   javac -d /tmp/ladies-tests $J/particles/fx/LiveMesh.java $J/client/fate_spindle/{Ladies{Atlas,Figure,Places},RiverCourse,EdictWords{Letters,Line,Lash},BladeBound}.java \
 *       tools/tests/FateSpindleLadiesTest.java
 *   java -cp /tmp/ladies-tests net.lukario.circleofinevitability.client.fate_spindle.FateSpindleLadiesTest
 */
public class FateSpindleLadiesTest {

    /** The most faces: one woman, one river, one law, one blade. */
    private static final int WOMAN = 3600, RIVER = 4000, LAW = 9000, BLADE = 900;
    private static final float[] AGES = {0, 3.7f, 41, 260.5f, 9999, 1.2E6f};
    private static final String[] NAMES = {"the gatherer", "the weaver", "the judge"};

    private static final LiveMesh SOLID = new LiveMesh(), SOFT = new LiveMesh(), GLOW = new LiveMesh();
    private static final LiveMesh[] ALL = {SOLID, SOFT, GLOW};

    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    private static void clear() {
        for (LiveMesh mesh : ALL) mesh.clear();
    }

    private static int faces() {
        int n = 0;
        for (LiveMesh mesh : ALL) n += mesh.faces();
        return n;
    }

    /** Smallest and largest x, y, z of all that was drawn; every number of it is one, and every spot lies in the picture. */
    private static float[] bounds(String what) {
        float[] b = {1.0E9f, 1.0E9f, 1.0E9f, -1.0E9f, -1.0E9f, -1.0E9f};
        boolean[] bad = {false, false, false};
        for (LiveMesh mesh : ALL) mesh.write((x, y, z, u, v, nx, ny, nz, argb, light) -> {
            float all = x + y + z + u + v + nx + ny + nz;
            if (Float.isNaN(all) || Float.isInfinite(all)) bad[0] = true;
            if (u < 0 || u > 1 || v < 0 || v > 1) bad[1] = true;
            if (Math.abs(nx * nx + ny * ny + nz * nz - 1) > .01f) bad[2] = true;
            if (argb >>> 24 == 0) return;                                    // unseen
            b[0] = Math.min(b[0], x);
            b[1] = Math.min(b[1], y);
            b[2] = Math.min(b[2], z);
            b[3] = Math.max(b[3], x);
            b[4] = Math.max(b[4], y);
            b[5] = Math.max(b[5], z);
        });
        check(!bad[0], what + ": a number that is none");
        check(!bad[1], what + ": a spot outside the picture");
        check(!bad[2], what + ": a normal that is not one long");
        return b;
    }

    private static void within(float[] b, String what, float x0, float y0, float z0, float x1, float y1, float z1) {
        check(b[0] >= x0 && b[1] >= y0 && b[2] >= z0 && b[3] <= x1 && b[4] <= y1 && b[5] <= z1,
                what + " reaches from " + b[0] + " " + b[1] + " " + b[2] + " to " + b[3] + " " + b[4] + " " + b[5]);
    }

    /** Nothing was left pushed: a point is where it was. */
    private static void balanced(String what) {
        for (LiveMesh mesh : ALL) {
            float[] at = mesh.where(1, 2, 3);
            check(at[0] == 1 && at[1] == 2 && at[2] == 3, what + " leaves a place pushed");
        }
    }

    // =========================
    // The mesh
    // =========================

    private static void mesh() {
        LiveMesh m = new LiveMesh();
        m.push().move(1, 2, 3).turnY(90);
        float[] at = m.where(0, 0, 1);
        check(Math.abs(at[0] - 2) < 1.0E-5 && Math.abs(at[1] - 2) < 1.0E-5 && Math.abs(at[2] - 3) < 1.0E-5, "turnY brings +z toward +x");
        m.pop();
        boolean threw = false;
        try {
            m.pop();
        } catch (IllegalStateException e) {
            threw = true;
        }
        check(threw, "a pop too many is told");
        // a sheet before the camera, its columns left to right and its rows down: its front looks at the viewer
        m.clear();
        m.grid(2, 2);
        for (int i = 0; i < 4; i++) m.point(i / 2, i % 2, i % 2, 1 - i / 2, -5, 0, 0, 0xFFFFFFFF);
        m.sheet(false, LiveMesh.FRONT);
        check(m.faces() == 1, "one face");
        m.write((x, y, z, u, v, nx, ny, nz, argb, light) -> check(nz > .99f, "a sheet's front looks at whoever sees its columns left to right"));
        m.clear();
        m.grid(2, 2);
        for (int i = 0; i < 4; i++) m.point(i / 2, i % 2, i % 2, 1 - i / 2, -5, 0, 0, 0x00FFFFFF);
        m.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);
        check(m.faces() == 0, "what can't be seen is left out");
        // a thread is as wide as it was told, across the view, also straight ahead of the eye
        m.strand(2);
        m.knot(0, -1, 0, -4, .5f, 0xFFFFFFFF);
        m.knot(1, 1, 0, -4, .5f, 0xFFFFFFFF);
        m.sew(0, 0, 1, 1);
        m.write((x, y, z, u, v, nx, ny, nz, argb, light) -> check(Math.abs(Math.abs(y) - .25f) < 1.0E-5 && nz > .9f, "a thread lies broadside to the viewer"));
        m.strand(3);
        for (int i = 0; i < 3; i++) m.knot(i, 0, 0, -1 - i, .1f, 0xFFFFFFFF);
        m.sew(0, 0, 1, 1);
        m.write((x, y, z, u, v, nx, ny, nz, argb, light) -> check(!Float.isNaN(x + y + z), "a thread seen end on is still one"));
        // light behind something: further away, as large to the eye
        for (float behind : new float[]{0, 3}) {
            m.clear();
            m.disc(0, 0, -4, behind, 2, 2, 0, 0, 1, 1, 0xFFFFFFFF);
            m.write((x, y, z, u, v, nx, ny, nz, argb, light) -> check(Math.abs(z + 4 + behind) < 1.0E-4 && Math.abs(Math.abs(x) / -z - .25f) < 1.0E-4, "a disc behind"));
        }
        // it never grows without end
        m.clear();
        for (int i = 0; i < 1 << 18; i++) m.disc(0, 0, -4, 1, 0, 0, 1, 1, 0xFFFFFFFF);
        check(m.faces() <= 1 << 15, "a look gone wild is stopped");
        for (float a = -40; a < 40; a += .0371f) check(Math.abs(LiveMesh.sin(a) - Math.sin(a)) < 5.0E-4 && Math.abs(LiveMesh.cos(a) - Math.cos(a)) < 5.0E-4, "sines out of the table, at " + a);
    }

    // =========================
    // The women
    // =========================

    private static LadiesFigure.Stance stance(float age, float lit) {
        LadiesFigure.Stance s = new LadiesFigure.Stance();
        s.age = age;
        s.lit = lit;
        s.done = 3;
        s.of = 5;
        return s;
    }

    private static void women() {
        for (int lady = 0; lady < 3; lady++) {
            for (float age : AGES) for (float lit : new float[]{0, .01f, .4f, .8f, 1}) for (float detail : new float[]{1, .4f, 0}) for (int more = 0; more < 4; more++) {
                LadiesFigure.Stance s = stance(age, lit);
                s.detail = detail;
                s.pulse = more == 1 ? 1 : more == 2 ? .3f : 0;
                s.round = more == 3 ? 5 : more;
                s.done = more == 3 ? 40 : more;
                s.of = more == 0 ? 0 : 9;
                s.dragX = (more - 1.5f) * .27f;
                s.dragY = more == 2 ? -.4f : .2f;
                s.dragZ = more == 1 ? .4f : -.2f;
                String what = NAMES[lady] + " at " + age + ", lit " + lit + ", detail " + detail + ", " + more;
                clear();
                for (LiveMesh mesh : ALL) mesh.push().move(0, -1.6, -8);            // she stands eight blocks before the viewer and looks at them
                LadiesFigure.draw(SOLID, SOFT, GLOW, lady, s);
                for (LiveMesh mesh : ALL) mesh.pop();
                balanced(what);
                check(faces() > 800 && faces() <= WOMAN, what + ": " + faces() + " faces");
                within(bounds(what), what, -2.6f, -2.5f, -11.2f, 2.6f, 2.8f, -5.4f);         // (the light round her goes on into the ground)
                // her body alone: on the ground, under her own height
                SOFT.clear();
                GLOW.clear();
                float[] b = bounds(what);
                check(b[4] > (lady == LadiesFigure.JUDGE ? .6f : .95f) && b[4] < 2.45f && b[1] >= -1.601f, what + " stands from " + (b[1] + 1.6) + " to " + (b[4] + 1.6));
            }
            clear();
            LadiesFigure.Stance gone = stance(10, 1);
            gone.seen = 0;
            LadiesFigure.draw(SOLID, SOFT, GLOW, lady, gone);
            check(faces() == 0, NAMES[lady] + " who is not there is not drawn");
        }
    }

    /** One flat face of the solid mesh: corners x y z, and a spot in its middle. */
    private record Face(float[][] c, float u, float v) {}

    private static List<Face> solid() {
        List<Face> out = new ArrayList<>();
        float[][] four = new float[4][];
        int[] n = {0};
        SOLID.write((x, y, z, u, v, nx, ny, nz, argb, light) -> {
            four[n[0]++] = new float[]{x, y, z, u, v};
            if (n[0] < 4) return;
            n[0] = 0;
            out.add(new Face(four.clone(), (four[0][3] + four[1][3] + four[2][3] + four[3][3]) / 4, (four[0][4] + four[1][4] + four[2][4] + four[3][4]) / 4));
        });
        return out;
    }

    /** How far along the ray from o toward d this triangle is hit, infinite: not at all. */
    private static double hit(float[] a, float[] b, float[] c, double[] o, double[] d) {
        double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
        double px = d[1] * vz - d[2] * vy, py = d[2] * vx - d[0] * vz, pz = d[0] * vy - d[1] * vx, det = ux * px + uy * py + uz * pz;
        if (Math.abs(det) < 1.0E-12) return Double.POSITIVE_INFINITY;
        double tx = o[0] - a[0], ty = o[1] - a[1], tz = o[2] - a[2], s = (tx * px + ty * py + tz * pz) / det;
        double qx = ty * uz - tz * uy, qy = tz * ux - tx * uz, qz = tx * uy - ty * ux, t = (d[0] * qx + d[1] * qy + d[2] * qz) / det;
        if (s < 0 || t < 0 || s + t > 1) return Double.POSITIVE_INFINITY;
        double k = (vx * qx + vy * qy + vz * qz) / det;
        return k > 0 ? k : Double.POSITIVE_INFINITY;
    }

    private static boolean in(LadiesAtlas.Cell cell, Face f) {
        return f.u >= cell.u0() && f.u <= cell.u1() && f.v >= cell.v0() && f.v <= cell.v1();
    }

    /** Seen from behind, the hair is before the gown everywhere it falls, by enough to never fight with it. */
    private static void hairLiesOnTheCloth() {
        for (int lady : new int[]{LadiesFigure.GATHERER, LadiesFigure.WEAVER}) {
            LadiesAtlas.Cell hair = lady == LadiesFigure.GATHERER ? LadiesAtlas.HAIR_RIVER : LadiesAtlas.HAIR_NIGHT;
            float low = lady == LadiesFigure.GATHERER ? .35f : 1.0f;
            for (float age : new float[]{0, 33, 77, 140, 211}) for (float drag : new float[]{-.3f, 0, .3f}) {
                LadiesFigure.Stance s = stance(age, 1);
                s.dragZ = drag;
                s.dragX = drag * .6f;
                clear();
                LadiesFigure.draw(SOLID, SOFT, GLOW, lady, s);
                List<Face> faces = solid();
                for (float y = low; y < 2.05f; y += .137f) for (float aside = -30; aside <= 30; aside += 15) {
                    double a = Math.toRadians(aside);
                    double[] o = {-Math.sin(a) * 4, y, -Math.cos(a) * 4 - .1}, d = {Math.sin(a), 0, Math.cos(a)};
                    double hairAt = Double.POSITIVE_INFINITY, clothAt = Double.POSITIVE_INFINITY;
                    for (Face f : faces) {
                        double at = Math.min(hit(f.c[0], f.c[1], f.c[2], o, d), hit(f.c[2], f.c[3], f.c[0], o, d));
                        if (in(hair, f)) hairAt = Math.min(hairAt, at);
                        else if (in(LadiesAtlas.GOWN, f)) clothAt = Math.min(clothAt, at);
                    }
                    check(hairAt < clothAt - .006, NAMES[lady] + " at " + age + ", drag " + drag + ", height " + y + ", " + aside + " degrees: hair at " + hairAt + ", cloth at " + clothAt);
                }
            }
        }
    }

    /** Ahead of the bearer (+) and to their right, if they stand at x, z and look along yaw. */
    private static double[] from(double[] her, double x, double z, double yaw) {
        double a = Math.toRadians(yaw), s = Math.sin(a), c = Math.cos(a), dx = her[0] - x, dz = her[2] - z;
        return new double[]{-s * dx + c * dz, -c * dx - s * dz};
    }

    private static void places() {
        for (float yaw : new float[]{0, 90, -135, 1000}) for (int lead = -1; lead < 3; lead++) {
            LadiesPlaces places = new LadiesPlaces();
            places.stands = true;
            places.lead = lead;
            places.of = 9;
            for (int i = 0; i < 120; i++) places.tick(1.0E6 + 3, 64, -7, yaw);
            double[] ahead = new double[3];
            for (int lady = 0; lady < 3; lady++) {
                double[] her = places.where(lady, .5f), at = from(her, 1.0E6 + 3, -7, yaw);
                ahead[lady] = at[0];
                check(at[0] < -.5 && at[0] > -2.2 && Math.abs(at[1]) < 1.7, NAMES[lady] + " stands behind them: " + at[0] + ", " + at[1]);
                check(her[1] > 63.95 && her[1] < 64.4, NAMES[lady] + " stands on their ground: " + her[1]);
                LadiesFigure.Stance s = places.stance(lady, .5f, 1, 1, 1);
                check(s.seen > .999f, "she has come");
                check(lady == lead ? s.lit > .99f : s.lit < .01f, NAMES[lady] + ": lit " + s.lit);
            }
            for (int lady = 0; lead >= 0 && lady < 3; lady++) if (lady != lead) check(ahead[lead] > ahead[lady] + .5, NAMES[lead] + " leads and stands before " + NAMES[lady]);
            for (int a = 0; a < 3; a++) for (int b = a + 1; b < 3; b++) {
                double[] p = places.where(a, 1), q = places.where(b, 1);
                check(Math.hypot(p[0] - q[0], p[2] - q[2]) > .62, NAMES[a] + " and " + NAMES[b] + " stand in each other");
            }
            places.stands = false;
            int left = 0;
            while (!places.isGone() && left < 200) {
                places.tick(1.0E6 + 3, 64, -7, yaw);
                left++;
            }
            check(left <= 24, "they are gone after " + left + " ticks");
        }
        // changing who leads, over and over and in the middle of it: always between two places, and it settles
        LadiesPlaces places = new LadiesPlaces();
        places.stands = true;
        double[][] last = new double[3][];
        for (int i = 0; i < 600; i++) {
            if (i % 37 == 0) places.lead = i / 37 % 3;
            if (i % 11 == 0) places.works(places.lead);
            if (i % 100 == 0) places.turns();
            places.rounds = i / 100;
            double x = 8 * Math.sin(i * .05), z = 8 * Math.cos(i * .05);
            float yaw = i * 9.7f % 360 - 180;                                   // turning on the spot, over the seam at 180
            places.tick(x, 64 + (i % 40 < 10 ? 1 : 0), z, yaw);
            for (int lady = 0; lady < 3; lady++) {
                double[] her = places.where(lady, 1);
                for (double v : her) check(!Double.isNaN(v), "a place that is none");
                LadiesFigure.Stance s = places.stance(lady, .5f, 1, 1, 1);
                for (float v : new float[]{s.lit, s.seen, s.pulse}) check(v >= 0 && v <= 1, "a state out of its bounds: " + v);
                for (float v : new float[]{s.dragX, s.dragY, s.dragZ}) check(Math.abs(v) <= .4f, "cloth flies too far: " + v);
                if (i > 40 && last[lady] != null) check(Math.hypot(her[0] - last[lady][0], her[2] - last[lady][2]) < 1.2, NAMES[lady] + " jumps " + Math.hypot(her[0] - last[lady][0], her[2] - last[lady][2]));
                last[lady] = her;
            }
        }
        // a teleport takes them along at once
        places.tick(500, 70, 500, 0);
        for (int lady = 0; lady < 3; lady++) check(Math.hypot(places.where(lady, 0)[0] - 500, places.where(lady, 0)[2] - 500) < 3, "they are where the bearer is");
        check(places.stance(0, 1, 1, 1, 1).seen < .1f, "and come up anew");
        // in nobody's way
        double[] her = {0, 0, 0, 0, 1};
        check(LadiesPlaces.shown(her, 0, 1.6, .3, false, 9, 0, 9) < .02, "a camera in her sees through her");
        check(LadiesPlaces.shown(her, 0, 1.6, 6, false, 0, 0, 1) > .99, "from far she is there");
        check(LadiesPlaces.shown(her, 0, 1.6, -3, true, 0, 0, 1.6) < .15, "between the bearer's own camera and them she thins out");
        check(LadiesPlaces.shown(her, 0, 7, -3, true, 0, 0, 1.6) > .9, "not when it looks over her");
        check(LadiesPlaces.shown(her, 0, 1.6, 5, true, 0, 0, 1.6) > .99, "nor when she stands behind them, seen from before");
    }

    // =========================
    // The river
    // =========================

    private static void river() {
        double[] step = {0, 0};                                                  // from here on ahead the ground is so high
        RiverCourse.Ground ground = (x, z, near) -> z > step[0] ? step[1] : 0;
        for (double high : new double[]{0, -1, 1, .5, -3}) for (int since : new int[]{1, 12, 80, 200}) for (float detail : new float[]{1, .5f, 0}) for (boolean own : new boolean[]{false, true}) {
            step[0] = 6;
            step[1] = high;
            RiverCourse river = new RiverCourse(24);
            for (int i = 0; i < since; i++) {
                if (i == since - 8) {
                    river.does(1, false);
                    river.does(2, true);
                    river.does(3, true);                                         // nobody knows where that one is
                }
                river.where(id -> id == 3 ? null : new double[]{id * 2 - 3, 0, 9, 1.8, .6});
                river.tick(0, 0, 0, i * .4f, ground);
            }
            String what = "the river after " + since + ", a step of " + high + ", detail " + detail;
            clear();
            river.draw(SOFT, GLOW, .5f, 0, 1.62, 0, 1, 1, own, own ? 2 : -1, detail);
            balanced(what);
            if (since < 5) continue;                                             // it has hardly begun
            float[] b = bounds(what);
            check(faces() > 60 && faces() <= RIVER, what + ": " + faces() + " faces");
            check(b[1] + 1.62 >= Math.min(0, high) - .12, what + " runs under the ground: " + (b[1] + 1.62));
            within(b, what, -30, -8, -6, 30, 1.6f, 30);
        }
        // it is a point where it begins, and lies on every ground
        step[1] = 1;
        RiverCourse river = new RiverCourse(24);
        for (int i = 0; i < 100; i++) river.tick(0, 0, 0, 0, ground);
        clear();
        river.draw(SOFT, GLOW, 1, 0, 1.62, 0, 1, 1, false, -1, 1);
        float[] widest = {0};
        SOFT.write((x, y, z, u, v, nx, ny, nz, argb, light) -> {
            if (argb >>> 24 > 60 && z > 7 && z < 20) widest[0] = Math.max(widest[0], 1 - (y + 1.62f));
        });
        check(widest[0] < .05f, "it runs " + widest[0] + " under the step it climbed");
        // where there is no ground there is no river
        for (int i = 0; i < 60; i++) river.tick(0, 0, 0, 0, (x, z, near) -> Double.NaN);
        clear();
        river.draw(SOFT, GLOW, 1, 0, 1.62, 0, 1, 1, false, -1, 1);
        int[] seen = {0};
        SOFT.write((x, y, z, u, v, nx, ny, nz, argb, light) -> seen[0] = Math.max(seen[0], argb >>> 24));
        check(seen[0] <= 2, "a river over nothing: " + seen[0]);
        // it dries, and many at once are kept in bounds
        for (int i = 0; i < 500; i++) river.does(i, i % 2 == 0);
        river.where(id -> new double[]{id % 9, 0, 5, 1.8, .6});
        river.tick(0, 0, 0, 0, ground);
        clear();
        river.draw(SOFT, GLOW, 1, 0, 1.62, 0, 1, 1, false, -1, 1);
        check(faces() <= RIVER + 1500, "many at once: " + faces());
        river.flows = false;
        int left = 0;
        while (!river.isDry() && left++ < 200) river.tick(0, 0, 0, 0, ground);
        check(left < 40, "it runs dry within " + left);
        // a jump, a far world, a turn over the seam
        river = new RiverCourse(500);
        check(river.radius <= 48, "no river without end");
        for (int i = 0; i < 90; i++) river.tick(i < 50 ? 3.0E6 : 0, 100, 0, i % 2 == 0 ? 179 : -179, (x, z, near) -> 100);
        clear();
        river.draw(SOFT, GLOW, .5f, 0, 101, 0, 1, 1, false, -1, 1);
        bounds("a river that jumped");
    }

    // =========================
    // The laws
    // =========================

    private static void words() {
        StringBuilder all = new StringBuilder();
        for (char c = ' '; c < 127; c++) all.append(c);
        for (char c = ' '; c < 127; c++) if ("#$*=@\\^|~".indexOf(c) < 0) check(EdictWordsLetters.of(c) != null, "the letter " + c + " is not known");
        String[] laws = {"No enemy who strikes shall go unpunished.", all.toString(), "", "x", "\u10D9\u10D0\u10DC\u10DD\u10DC\u10D8 \uD83D\uDDE1 caf\u00E9", "a law ".repeat(60), "w".repeat(150)};
        for (String law : laws) for (boolean heard : new boolean[]{false, true}) for (boolean own : new boolean[]{false, true}) {
            EdictWordsLine line = new EdictWordsLine(law, own, 1, heard);
            check(line.rows >= 1 && line.rows <= EdictWordsLine.MOST_ROWS, "rows: " + line.rows);
            for (int i = 0; i < 240; i++) {
                if (i == 100) line.jerks();
                if (i == 200) line.ends();
                boolean stands = line.tick(i % 50 < 25);
                check(line.ink >= 0 && line.ink <= 1, "ink " + line.ink);
                if (i % 9 != 0) continue;
                String what = "'" + (law.length() > 20 ? law.substring(0, 20) : law) + "' at " + i;
                EdictWordsLine.Place place = line.place(0, 1.62, 0, 30, 10, own ? 0 : 5, 0, own ? 0 : 5, 1.8f, own, 2, 1, .5f);
                clear();
                line.draw(SOFT, GLOW, place, 0, 1.62, 0, .5f, i % 2 == 0 ? 1 : 0, 1);
                balanced(what);
                float[] b = faces() == 0 ? null : bounds(what);
                check(faces() <= LAW, what + ": " + faces() + " faces");
                if (b != null) within(b, what, -10, -5, -10, 15, 11, 15);
                check(stands || i > 200, "it stands until it is ended");
            }
            check(line.undone > EdictWordsLine.UNDONE && !line.tick(true), "it is gone when it has come undone");
        }
        // whoever looks straight ahead has nothing of it before their aim: not while it is read, and not over their own head
        for (float pitch : new float[]{-50, 0, 60}) {
            EdictWordsLine line = new EdictWordsLine(laws[0], true, 0, true);
            for (int i = 0; i < 60; i++) line.tick(false);
            for (float room : new float[]{1, .3f}) lowest(line, line.place(0, 1.62, 0, 0, pitch, 9, 0, 9, 1.8f, false, 0, room, 0), pitch, 6);
        }
        EdictWordsLine line = new EdictWordsLine(laws[0], true, 0, false);
        line.hangsAlready();
        line.tick(true);
        lowest(line, line.place(0, 1.62, 0, 0, 0, 0, 0, 0, 1.8f, true, 0, 1, 0), 0, 27);
        // the lash
        for (float t = -1; t < EdictWordsLash.GONE + 3; t += .5f) for (boolean own : new boolean[]{false, true}) {
            clear();
            EdictWordsLash.draw(SOFT, GLOW, t, 0, 4, own ? 3 : 0, own ? 0 : 6, -1.6f, own ? 0 : 2, 1.8f, .6f, 3, own, 1);
            check(t >= 0 && t < EdictWordsLash.GONE || faces() == 0, "a lash that is over");
            if (faces() > 0) bounds("the lash at " + t);
            EdictWordsLash.draw(SOFT, GLOW, t, 1, 1, 1, 1, 1, 1, 1.8f, .6f, 3, own, 1);          // from right over them
            if (faces() > 0) bounds("a lash to the same place at " + t);
        }
    }

    /** Every bit of the letters lies at least so many degrees above where the viewer (at 0, 1.62, 0, along +z) looks. */
    private static void lowest(EdictWordsLine line, EdictWordsLine.Place place, float pitch, float least) {
        clear();
        line.draw(SOFT, GLOW, place, 0, 1.62, 0, 0, 0, 1);
        double a = Math.toRadians(pitch), ay = -Math.sin(a), az = Math.cos(a), uy = Math.cos(a), uz = Math.sin(a);
        double[] low = {90};
        SOFT.write((x, y, z, u, v, nx, ny, nz, argb, light) -> {
            if (argb >>> 24 > 30) low[0] = Math.min(low[0], Math.toDegrees(Math.atan2(y * uy + z * uz, y * ay + z * az)));
        });
        check(low[0] > least, "words " + low[0] + " degrees over the aim, looking " + pitch);
    }

    // =========================
    // The blade
    // =========================

    private static void blade() {
        for (BladeBound.Hold hold : BladeBound.Hold.values()) for (boolean own : new boolean[]{false, true}) for (boolean right : new boolean[]{false, true}) {
            String who = "the blade, " + hold + (own ? ", own view" : "") + (right ? ", right" : ", left");
            float[] m = own ? BladeBound.inView(right, hold) : BladeBound.onArm(right, false);
            float det = m[0] * (m[5] * m[10] - m[6] * m[9]) - m[1] * (m[4] * m[10] - m[6] * m[8]) + m[2] * (m[4] * m[9] - m[5] * m[8]);
            check(Math.abs(det - 1) < .01f, who + " is turned, not mirrored: " + det);
            for (float grown : new float[]{0, .005f, .1f, .5f, 1}) for (float cut : new float[]{0, .5f, 1}) for (float age : AGES) {
                clear();
                for (LiveMesh mesh : ALL) mesh.push().apply(m);
                BladeBound.draw(SOLID, SOFT, GLOW, hold, age, grown, cut, age > 40 && !own ? new float[]{.6f, 0, .1f} : null, own, .5f);
                for (LiveMesh mesh : ALL) mesh.pop();
                balanced(who);
                check(faces() <= BLADE && (grown > .01f || faces() == 0), who + ": " + faces() + " faces");
                if (faces() > 0) within(bounds(who), who, -2.4f, -2.4f, -2.6f, 2.4f, 2.6f, 2.4f);
            }
        }
        // the point is before them on either arm, and the left hand's is the right hand's from the other side
        float[] a = BladeBound.inView(true, BladeBound.Hold.SPINDLE), b = BladeBound.inView(false, BladeBound.Hold.SPINDLE);
        check(Math.abs(a[1] + b[1]) < 1.0E-5 && Math.abs(a[5] - b[5]) < 1.0E-5 && Math.abs(a[3] + b[3]) < 1.0E-5, "both hands hold it alike");
        float tip = BladeBound.LONG * BladeBound.viewSize(BladeBound.Hold.SPINDLE), x = a[3] + a[1] * tip, y = a[7] + a[5] * tip, z = a[11] + a[9] * tip;
        check(z < -.5 && Math.hypot(x, y) / -z > .15, "its point keeps off the aim: " + x + " " + y + " " + z);
    }

    public static void main(String[] args) {
        mesh();
        women();
        hairLiesOnTheCloth();
        places();
        river();
        words();
        blade();
        System.out.println("FateSpindleLadiesTest: " + checks + " checks passed");
    }
}
