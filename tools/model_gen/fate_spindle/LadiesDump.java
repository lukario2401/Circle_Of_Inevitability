package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;
import java.util.StringTokenizer;

/**
 * Runs the game's own classes for what stands round the bearer of the Fate Spindle and writes out the faces they make, for
 * ladies_preview.py (which says how to build it). It reads what to do from standard input, a line for each thing; "draw" writes the
 * three meshes (solid, soft, glow) of a picture: for each the number of faces, then for each corner x y z u v nx ny nz (floats),
 * its colour and its light (ints).
 */
public final class LadiesDump {

    private static final LiveMesh[] MESHES = {new LiveMesh(), new LiveMesh(), new LiveMesh()};

    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        DataOutputStream out = new DataOutputStream(System.out);
        double cx = 0, cy = 0, cz = 0;
        for (String line; (line = in.readLine()) != null; ) {
            StringTokenizer t = new StringTokenizer(line);
            if (!t.hasMoreTokens()) continue;
            String what = t.nextToken();
            double[] v = new double[t.countTokens()];
            String rest = line.substring(line.indexOf(what) + what.length()).strip();
            for (int i = 0; i < v.length; i++) {
                try {
                    v[i] = Double.parseDouble(t.nextToken());
                } catch (NumberFormatException e) {
                    v[i] = Double.NaN;
                }
            }
            switch (what) {
                case "camera" -> {
                    for (LiveMesh mesh : MESHES) mesh.clear();
                    cx = v[0];
                    cy = v[1];
                    cz = v[2];
                }
                // one woman by herself: which, lit, age, done, of, pulse, round, x, z, yaw, drag ahead
                case "lady" -> {
                    LadiesFigure.Stance s = new LadiesFigure.Stance();
                    s.lit = (float) v[1];
                    s.age = (float) v[2];
                    s.done = (int) v[3];
                    s.of = (int) v[4];
                    s.pulse = (float) v[5];
                    s.round = (float) v[6];
                    s.dragZ = (float) v[10];
                    double[] her = {v[7], 0, v[8], v[9], 1};
                    draw((int) v[0], s, her, cx, cy, cz);
                }
                case "three" -> three(v, cx, cy, cz);
                // x, z, yaw it runs along, radius, ticks it has run, own eyes (0 or 1), world light, step (blocks a tick), turn (degrees a tick) of the last 30 ticks,
                // then for one more: kind (0 none, 1 takes, 2 heals), x, z, tall, wide, ticks ago; the ground is flat but for steps(...)
                case "river" -> river(v, cx, cy, cz);
                case "steps" -> steps = v;
                // slot, ticks since spoken, everyone, heard, undone ticks (-1), jerk, x, z, yaw and pitch of the camera, own eyes, rows below, world light | words
                case "words" -> words(v, rest.substring(rest.indexOf('|') + 1).strip(), cx, cy, cz);
                // hold (0 empty, 1 weapon, 2 spindle), age, grown, cut, own view, world light, the arm's (or the view's) 3 x 4 matrix row by row, the other hand x y z
                // (camera-relative, 0 0 0: none), right arm
                case "blade" -> blade(v);
                // ticks since the law was broken, own eyes, world light, the words' middle x y z, the breaker's feet x y z, tall, wide
                case "lash" -> EdictWordsLash.draw(MESHES[1], MESHES[2], (float) v[0], (float) (v[3] - cx), (float) (v[4] - cy), (float) (v[5] - cz), (float) (v[6] - cx), (float) (v[7] - cy), (float) (v[8] - cz),
                        (float) v[9], (float) v[10], 3, v[1] > 0, (float) v[2]);
                case "draw" -> write(out);
                default -> throw new IOException("What is '" + line + "'?");
            }
        }
        out.flush();
    }

    private static void draw(int lady, LadiesFigure.Stance s, double[] her, double cx, double cy, double cz) {
        for (LiveMesh mesh : MESHES) LadiesPlaces.stand(mesh, her, cx, cy, cz);
        LadiesFigure.draw(MESHES[0], MESHES[1], MESHES[2], lady, s);
        for (LiveMesh mesh : MESHES) mesh.pop();
    }

    /**
     * All three behind a bearer at x, z looking along yaw who has walked so fast (blocks a tick, straight ahead): x, z, yaw, lead (-1 none), round, done,
     * of, pulse (0 or 1), world light 0..1, own camera (0 or 1), speed, ticks since this one leads, turned (0 or 1)
     */
    private static void three(double[] v, double cx, double cy, double cz) {
        LadiesPlaces places = new LadiesPlaces();
        places.stands = true;
        places.lead = v.length > 13 ? (int) v[13] : (int) v[3];
        places.rounds = (int) v[4];
        places.done = (int) v[5];
        places.of = (int) v[6];
        double a = Math.toRadians(v[2]), speed = v[10];
        int ticks = 160, since = (int) v[11];
        for (int i = ticks; i >= 0; i--) {
            if (i == since) places.lead = (int) v[3];
            if (i == 2 && v[7] > 0) places.works(places.lead);
            if (i == 6 && v[12] > 0) places.turns();
            places.tick(v[0] + Math.sin(a) * speed * i, 0, v[1] - Math.cos(a) * speed * i, (float) v[2]);
        }
        for (int lady = 0; lady < 3; lady++) {
            double[] her = places.where(lady, 1);
            float shown = LadiesPlaces.shown(her, cx, cy, cz, v[9] > 0, v[0], 0, v[1]);
            draw(lady, places.stance(lady, 1, shown, 1, (float) v[8]), her, cx, cy, cz);
        }
    }

    private static double[] steps = {};

    /** The ground: 0, but h between z0 and z1 for every three numbers of steps. NaN beside a cliff. */
    private static double ground(double x, double z, double near) {
        double h = 0;
        for (int i = 0; i + 2 < steps.length; i += 3) if (z >= steps[i] && z < steps[i + 1]) h = steps[i + 2];
        return h;
    }

    private static void river(double[] v, double cx, double cy, double cz) {
        RiverCourse river = new RiverCourse((float) v[3]);
        int ticks = (int) v[4], since = v.length > 14 ? (int) v[14] : -1;
        double a = Math.toRadians(v[2]);
        for (int i = ticks; i >= 0; i--) {
            float late = Math.min(i, 30);
            if (i == since && v[9] > 0) river.does(7, v[9] > 1);
            if (v.length > 13) river.where(id -> new double[]{v[10], ground(v[10], v[11], 0), v[11], v[12], v[13]});
            river.tick(v[0] + Math.sin(a) * v[7] * i, 0, v[1] - Math.cos(a) * v[7] * i, (float) (v[2] - v[8] * late), LadiesDump::ground);
        }
        river.draw(MESHES[1], MESHES[2], 1, cx, cy, cz, (float) v[6], 1, v[5] > 0, v[5] > 0 ? 7 : -1, 1);
    }

    private static void words(double[] v, String words, double cx, double cy, double cz) {
        EdictWordsLine line = new EdictWordsLine(words, v[2] > 0, (int) v[0], v[3] > 0);
        line.age = (int) v[1];
        line.undone = (int) v[4];
        line.jerk = line.jerkO = (float) v[5];
        line.ink = line.inkO = v[12] > .62 ? 1 : 0;
        EdictWordsLine.Place place = line.place(cx, cy, cz, (float) v[8], (float) v[9], v[6], 0, v[7], 1.8f, v[10] > 0, (float) v[11], 1, 0);
        line.draw(MESHES[1], MESHES[2], place, cx, cy, cz, 0, 1, (float) v[12]);
        System.err.println("rows " + line.rows);
    }

    private static void blade(double[] v) {
        float[] m = new float[12];
        for (int i = 0; i < 12; i++) m[i] = (float) v[6 + i];
        float[] other = v.length < 21 || v[18] == 0 && v[19] == 0 ? null : new float[]{(float) v[18], (float) v[19], (float) v[20]};
        boolean own = v[4] > 0, right = v.length < 22 || v[21] > 0;
        BladeBound.Hold hold = BladeBound.Hold.values()[(int) v[0]];
        for (LiveMesh mesh : MESHES) mesh.push().apply(m).apply(own ? BladeBound.inView(right, hold) : BladeBound.onArm(right, false));
        if (own) for (LiveMesh mesh : MESHES) mesh.size(BladeBound.viewSize(hold));
        BladeBound.draw(MESHES[0], MESHES[1], MESHES[2], hold, (float) v[1], (float) v[2], (float) v[3], other, own, (float) v[5]);
        for (LiveMesh mesh : MESHES) mesh.pop();
    }

    private static void write(DataOutputStream out) throws IOException {
        for (LiveMesh mesh : MESHES) {
            out.writeInt(mesh.faces());
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(mesh.faces() * 160);
            DataOutputStream data = new DataOutputStream(bytes);
            mesh.write((x, y, z, u, w, nx, ny, nz, argb, light) -> {
                try {
                    for (float f : List.of(x, y, z, u, w, nx, ny, nz)) data.writeFloat(f);
                    data.writeInt(argb);
                    data.writeInt(light);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            out.write(bytes.toByteArray());
        }
    }
}
