package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Look;
import net.lukario.circleofinevitability.client.uniqueness.HandPlace;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

/**
 * What one Fate Spindle is drawn with for one frame: the two meshes, where it is, how it looks, and the working space its
 * threads are laid out in (made once for the pen, not once for a thread). Plain Java, no game classes.
 *
 * Two ways to draw a thread along a line of points:
 *   - cord(...): three narrow faces round it, so it is as wide from every side.
 *   - band(...): one flat strip seen from both sides, painted with several threads and nothing between them.
 */
final class SpindlePen {

    /** The most points a line may have. */
    static final int POINTS = 46;
    /** Spots of the texture to a pixel, along a thread; a cord's zone repeats after PERIOD of them, a band's after BAND_PERIOD. */
    private static final float GRAIN = 7;
    private static final float PERIOD = 32, BAND_PERIOD = 24;

    /**
     * What a thread is dyed with: where its zone starts, how far on the strip for a cord's next side lies (0: all three look
     * alike), and whether it shines by itself (drawn full bright).
     */
    record Dye(float u, float v, float step, boolean shines) {}

    /** How wide one side of a cord, and a band, is in the texture. */
    static final float TONE = 8, BAND = 32;

    final QuadMesh lit, glow;
    final HandPlace place;
    final float age;
    final Look look;
    /** Near enough for the small things: stitches, glints, blurs. */
    final boolean fine;
    /** Mirrored left to right in its own space (so that the outer side stays the outer side in your own view). */
    private final boolean flip;

    /** A line being laid out: its points, half its width at each, and the dye of the piece after each (-1: nothing there). */
    final float[][] line = new float[POINTS][3];
    final float[] wide = new float[POINTS];
    final int[] dye = new int[POINTS];
    /** A band's way across at each point (unit length). */
    final float[][] across = new float[POINTS][3];
    /** How much wider the drum a strip lies on grows for each pixel down, at each point. */
    final float[] slope = new float[POINTS];
    /** How far a band is turned about its own line at each point (degrees). */
    final float[] twist = new float[POINTS];

    /** Set, everything drawn is kept here as faces instead (for what never changes, built once). */
    private List<SpindleShape.Face> keep;
    /** Of a pen that keeps: the bright spots that run along the threads it drew. */
    final List<SpindleThread.Glint> glints = new ArrayList<>();

    private final float[] a = new float[3], b = new float[3], c = new float[3], d = new float[3], n = new float[3];
    private final float[] fa = new float[3], fb = new float[3], fc = new float[3], fd = new float[3];
    private final float[][][] ring = new float[POINTS][3][3];

    SpindlePen(QuadMesh lit, QuadMesh glow, HandPlace place, float age, Look look, boolean fine, boolean flip) {
        this.lit = lit;
        this.glow = glow;
        this.place = place;
        this.age = age;
        this.look = look;
        this.fine = fine;
        this.flip = flip;
    }

    /** A pen that only keeps the faces it draws, in 'faces', for a spindle that looks like 'look'. */
    static SpindlePen keeping(List<SpindleShape.Face> faces, Look look, boolean fine) {
        SpindlePen pen = new SpindlePen(null, null, HandPlace.still(), 0, look, fine, false);
        pen.keep = faces;
        return pen;
    }

    /** True for a pen that keeps what it draws. */
    boolean keeps() {
        return keep != null;
    }

    /** What 'draw' draws with this pen, kept apart from the rest (only for a pen that keeps). */
    SpindleShape.Face[] apart(Runnable draw) {
        List<SpindleShape.Face> rest = keep;
        keep = new ArrayList<>();
        draw.run();
        SpindleShape.Face[] apart = keep.toArray(new SpindleShape.Face[0]);
        keep = rest;
        return apart;
    }

    /** A face from corners in the spindle's own space, seen from the side (fx, fy, fz) points to. */
    void quad(QuadMesh mesh, QuadMesh.Rect rect, float[] p, float[] q, float[] r, float[] s, float fx, float fy, float fz) {
        if (keep != null) {
            keep.add(new SpindleShape.Face(p.clone(), q.clone(), r.clone(), s.clone(), rect, fx, fy, fz));
            return;
        }
        place.along(flip ? -fx : fx, fy, fz, n);
        mesh.quad(at(p, a), at(q, b), at(r, c), at(s, d), rect, n[0], n[1], n[2]);
    }

    private float[] at(float[] p, float[] into) {
        into[0] = flip ? -p[0] : p[0];
        into[1] = p[1];
        into[2] = p[2];
        return place.at(into, into);
    }

    /** The same face seen from both sides. */
    void both(QuadMesh mesh, QuadMesh.Rect rect, float[] p, float[] q, float[] r, float[] s) {
        float ex = r[0] - p[0], ey = r[1] - p[1], ez = r[2] - p[2], gx = s[0] - q[0], gy = s[1] - q[1], gz = s[2] - q[2];
        float nx = ey * gz - ez * gy, ny = ez * gx - ex * gz, nz = ex * gy - ey * gx;
        quad(mesh, rect, p, q, r, s, nx, ny, nz);
        quad(mesh, rect, p, q, r, s, -nx, -ny, -nz);
    }

    /** A face turned about the axis first (c, s: the turn's cosine and sine). */
    void turned(QuadMesh mesh, SpindleShape.Face face, float c, float s) {
        quad(mesh, face.rect(), about(face.a(), c, s, fa), about(face.b(), c, s, fb), about(face.c(), c, s, fc), about(face.d(), c, s, fd),
                face.fx() * c - face.fz() * s, face.fy(), face.fx() * s + face.fz() * c);
    }

    private static float[] about(float[] p, float c, float s, float[] into) {
        into[0] = p[0] * c - p[2] * s;
        into[1] = p[1];
        into[2] = p[0] * s + p[2] * c;
        return into;
    }

    /** Point 'i' of the line: at 'angle' (degrees round the axis), 'r' out, 'y' down. */
    void point(int i, float angle, float r, float y) {
        double at = Math.toRadians(angle);
        line[i][0] = r * (float) Math.cos(at);
        line[i][1] = y;
        line[i][2] = r * (float) Math.sin(at);
    }

    /**
     * The line's first 'points' points as a thread, 'slide' spots along its texture. Its sides are carried along the
     * line without turning round it, so they never flip over, whichever way it bends.
     */
    void cord(int points, Dye[] dyes, float slide) {
        float nx = 0, ny = 0, nz = 0;
        boolean first = true;
        for (int i = 0; i < points; i++) {
            float[] p = line[Math.max(0, i - 1)], q = line[Math.min(points - 1, i + 1)];
            float tx = q[0] - p[0], ty = q[1] - p[1], tz = q[2] - p[2];
            float length = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (length < 1.0E-5f) {
                tx = 0;
                ty = length = 1;
                tz = 0;
            }
            tx /= length;
            ty /= length;
            tz /= length;
            if (first) {                                        // any way that isn't along the line
                boolean upright = Math.abs(ty) > .8f;
                nx = upright ? 1 : 0;
                ny = upright ? 0 : 1;
                nz = 0;
                first = false;
            }
            float along = nx * tx + ny * ty + nz * tz;
            nx -= along * tx;
            ny -= along * ty;
            nz -= along * tz;
            float size = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (size < 1.0E-4f) {                               // a corner of a right angle: start again across it
                nx = -ty;
                ny = tx;
                nz = 0;
                size = Math.max(1.0E-4f, (float) Math.sqrt(nx * nx + ny * ny));
            }
            nx /= size;
            ny /= size;
            nz /= size;
            float bx = ty * nz - tz * ny, by = tz * nx - tx * nz, bz = tx * ny - ty * nx;
            for (int k = 0; k < 3; k++) {
                float cos = CORNER[k][0] * wide[i], sin = CORNER[k][1] * wide[i];
                ring[i][k][0] = line[i][0] + nx * cos + bx * sin;
                ring[i][k][1] = line[i][1] + ny * cos + by * sin;
                ring[i][k][2] = line[i][2] + nz * cos + bz * sin;
            }
        }
        float along = slide;
        for (int i = 0; i + 1 < points; i++) {
            float length = Math.min(PERIOD, GRAIN * distance(line[i], line[i + 1]));
            if (dye[i] >= 0) {
                Dye how = dyes[dye[i]];
                float v = how.v + SpindleShape.wrap(along, PERIOD), mx = (line[i][0] + line[i + 1][0]) / 2,
                        my = (line[i][1] + line[i + 1][1]) / 2, mz = (line[i][2] + line[i + 1][2]) / 2;
                for (int k = 0; k < 3; k++) {
                    float[] p = ring[i][k], q = ring[i][(k + 1) % 3], r = ring[i + 1][(k + 1) % 3], s = ring[i + 1][k];
                    quad(how.shines ? glow : lit, QuadMesh.rect(how.u + how.step * k, v, TONE, length), p, q, r, s,
                            (p[0] + q[0] + r[0] + s[0]) / 4 - mx, (p[1] + q[1] + r[1] + s[1]) / 4 - my, (p[2] + q[2] + r[2] + s[2]) / 4 - mz);
                }
            }
            along += length;
        }
    }

    /**
     * The line's first 'points' points as a flat strip lying on a drum round the axis, seen from outside only: a thread that is wound
     * on something. Its texture (one side of a cord) makes it look round.
     */
    void strip(int points, Dye[] dyes, float slide) {
        float along = slide;
        beside(0, points, fa, fb);
        for (int i = 0; i + 1 < points; i++) {
            float length = Math.min(PERIOD, GRAIN * distance(line[i], line[i + 1]));
            beside(i + 1, points, fd, fc);
            if (dye[i] >= 0) {
                Dye how = dyes[dye[i]];
                quad(how.shines ? glow : lit, QuadMesh.rect(how.u, how.v + SpindleShape.wrap(along, PERIOD), TONE, length), fa, fb, fc, fd,
                        line[i][0] + line[i + 1][0], 0, line[i][2] + line[i + 1][2]);
            }
            for (int k = 0; k < 3; k++) {
                fa[k] = fd[k];
                fb[k] = fc[k];
            }
            along += length;
        }
    }

    /** The two edges of a strip at point 'i': across the line, flat against the drum. */
    private void beside(int i, int points, float[] one, float[] other) {
        float[] p = line[Math.max(0, i - 1)], q = line[Math.min(points - 1, i + 1)], at = line[i];
        float r = Math.max(1.0E-4f, (float) Math.hypot(at[0], at[2])), cx = -at[2] / r, cz = at[0] / r;     // round the drum
        float round = (q[0] - p[0]) * cx + (q[2] - p[2]) * cz, down = q[1] - p[1], size = Math.max(1.0E-5f, (float) Math.hypot(round, down));
        round *= wide[i] / size;
        down *= wide[i] / size;
        // across the line: 'down' of the way round, 'round' of the way up, and out or in as the drum widens there
        float out = round * slope[i], ox = at[0] / r * out, oz = at[2] / r * out;
        one[0] = at[0] - cx * down + ox;
        one[1] = at[1] + round;
        one[2] = at[2] - cz * down + oz;
        other[0] = at[0] + cx * down - ox;
        other[1] = at[1] - round;
        other[2] = at[2] + cz * down - oz;
    }

    private static final float[][] CORNER = {{1, 0}, {-.5f, .8660254f}, {-.5f, -.8660254f}};

    /** The line's first 'points' points as a flat ribbon, as wide as 'wide' each way along 'across'. */
    void band(int points, Dye[] dyes, float slide) {
        flat(points, dyes, slide, BAND, BAND_PERIOD);
    }

    /** As band(...), for a single thread lying flat (one side of a cord for its texture). */
    void tape(int points, Dye[] dyes, float slide) {
        flat(points, dyes, slide, TONE, PERIOD);
    }

    private void flat(int points, Dye[] dyes, float slide, float zone, float period) {
        float along = slide;
        for (int i = 0; i + 1 < points; i++) {
            float length = Math.min(period, GRAIN * distance(line[i], line[i + 1]));
            if (dye[i] >= 0) {
                Dye how = dyes[dye[i]];
                both(how.shines ? glow : lit, QuadMesh.rect(how.u, how.v + SpindleShape.wrap(along, period), zone, length),
                        beside(i, -1, fa), beside(i, 1, fb), beside(i + 1, 1, fc), beside(i + 1, -1, fd));
            }
            along += length;
        }
    }

    private float[] beside(int i, int side, float[] into) {
        for (int k = 0; k < 3; k++) into[k] = line[i][k] + side * wide[i] * across[i][k];
        return into;
    }

    /**
     * Which way a band lies at each point: flat against a drum round the axis, then turned about its own line by 'twist'
     * degrees (a value for each point).
     */
    void lie(int points, float[] twist) {
        for (int i = 0; i < points; i++) {
            float[] p = line[Math.max(0, i - 1)], q = line[Math.min(points - 1, i + 1)];
            float tx = q[0] - p[0], ty = q[1] - p[1], tz = q[2] - p[2];
            float length = Math.max(1.0E-5f, (float) Math.sqrt(tx * tx + ty * ty + tz * tz));
            tx /= length;
            ty /= length;
            tz /= length;
            float r = Math.max(1.0E-4f, (float) Math.hypot(line[i][0], line[i][2])), ox = line[i][0] / r, oz = line[i][2] / r;
            // across = along x outward; up = across x along (nearly outward)
            float ax = ty * oz, ay = tz * ox - tx * oz, az = -ty * ox, size = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            if (size < .05f) {                                  // it runs straight out: any way will do
                ax = 0;
                ay = 1;
                az = 0;
                size = 1;
            }
            ax /= size;
            ay /= size;
            az /= size;
            float ux = ay * tz - az * ty, uy = az * tx - ax * tz, uz = ax * ty - ay * tx;
            double turn = Math.toRadians(twist[i]);
            float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
            across[i][0] = ax * cos + ux * sin;
            across[i][1] = ay * cos + uy * sin;
            across[i][2] = az * cos + uz * sin;
        }
    }

    static float distance(float[] p, float[] q) {
        float x = p[0] - q[0], y = p[1] - q[1], z = p[2] - q[2];
        return (float) Math.sqrt(x * x + y * y + z * z);
    }
}
