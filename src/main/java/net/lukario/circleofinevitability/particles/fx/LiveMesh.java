package net.lukario.circleofinevitability.particles.fx;

import java.util.Arrays;

/**
 * Faces built anew every frame for something that moves on its own in the world: cloth, hair, threads, water. Plain Java, no
 * game classes, so a picture of it can be drawn without the game (tools/model_gen/fate_spindle/ladies_preview.py does).
 * LiveLooks hands you one for each way of drawing and puts it on the screen.
 *
 * Everything is in blocks, y up, and goes through the mesh's current place before it is kept (push / move / turn / size / pop,
 * like a PoseStack). What comes out is camera-relative: the camera stands at 0, 0, 0, so whatever faces the viewer
 * (strands, discs) needs nothing but the places of its own points.
 *
 *   mesh.push().move(x, y, z).turnY(-yaw);                     // now +z is ahead of it, +y up, -x to its right
 *   mesh.grid(rows, cols);                                      // a sheet of cloth: rows downward, columns left to right as its
 *   mesh.point(r, c, x, y, z, u, v, argb);                      //   front is looked at; every point once
 *   mesh.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);          // softly shaded: each corner has a normal of its own
 *   mesh.strand(n);                                             // a thread through n points, always broadside to the viewer
 *   mesh.knot(i, x, y, z, width, argb);
 *   mesh.sew(u0, v0, u1, v1);
 *   mesh.disc(x, y, z, size, u0, v0, u1, v1, argb);             // a square that faces the viewer
 *   mesh.pop();
 *
 * Reused from frame to frame: clear() keeps its room, so nothing is made anew once it has grown.
 */
public final class LiveMesh {

    /** Which sides of a sheet are drawn. */
    public static final int FRONT = 1, BACK = 2;
    /** Numbers kept for a corner: x y z u v nx ny nz. */
    public static final int FLOATS = 8;
    /** Above this many corners nothing more is taken (about 5 MB): a look gone wild costs a frame, not the game. */
    private static final int MOST = 1 << 17;

    /** Writes out one corner. light: the game's packed light. */
    @FunctionalInterface
    public interface Sink {
        void corner(float x, float y, float z, float u, float v, float nx, float ny, float nz, int argb, int light);
    }

    private float[] at = new float[FLOATS * 1024];
    private int[] colours = new int[1024], lights = new int[1024];
    private int corners;
    private int light = 0xF000F0;
    /** Toward the game's first light: a corner whose normal is this is as bright as it is coloured. */
    private static final float LIT_X = .1617f, LIT_Y = .8085f, LIT_Z = -.5659f;
    private float even;

    /** The current place: three rows of a 3 x 4 matrix, and the ones pushed under it. */
    private float[] place = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private final float[][] pushed = new float[12][12];
    private int depth;

    // the sheet or strand being made
    private float[] points = new float[3 * 256], spots = new float[2 * 256], widths = new float[256], normals = new float[3 * 256];
    private int[] tints = new int[256];
    private int rows, cols;

    // =========================
    // Keeping and reading
    // =========================

    public void clear() {
        corners = 0;
        depth = 0;
        light = 0xF000F0;
        even = 0;
        Arrays.fill(place, 0);
        place[0] = place[5] = place[10] = 1;
    }

    public int faces() {
        return corners / 4;
    }

    /** The light the faces added from now on are drawn with (packed as the game does; full bright until you say). */
    public LiveMesh light(int packed) {
        light = packed;
        return this;
    }

    /**
     * For solid faces that glow by themselves: 0 (until you say) the game shades them by the way they look, 1 they are as bright as
     * they are coloured from every side, which light(full bright) alone does not do. In between for what is only warm.
     */
    public LiveMesh even(float k) {
        even = clamp(k);
        return this;
    }

    public void write(Sink sink) {
        for (int i = 0, o = 0; i < corners; i++, o += FLOATS)
            sink.corner(at[o], at[o + 1], at[o + 2], at[o + 3], at[o + 4], at[o + 5], at[o + 6], at[o + 7], colours[i], lights[i]);
    }

    // =========================
    // The current place
    // =========================

    public LiveMesh push() {
        if (depth >= pushed.length) throw new IllegalStateException("Pushed too often");
        System.arraycopy(place, 0, pushed[depth++], 0, 12);
        return this;
    }

    public LiveMesh pop() {
        if (depth == 0) throw new IllegalStateException("Nothing pushed");
        System.arraycopy(pushed[--depth], 0, place, 0, 12);
        return this;
    }

    public LiveMesh move(double x, double y, double z) {
        for (int r = 0; r < 12; r += 4) place[r + 3] += (float) (place[r] * x + place[r + 1] * y + place[r + 2] * z);
        return this;
    }

    public LiveMesh size(float k) {
        for (int r = 0; r < 12; r += 4) {
            place[r] *= k;
            place[r + 1] *= k;
            place[r + 2] *= k;
        }
        return this;
    }

    /** Turns round x: + tips what stands up toward +z. */
    public LiveMesh turnX(float degrees) { return turn(1, 2, degrees); }

    /** Turns round y: + brings +z toward +x. Something that looks along a yaw: turnY(-yaw), and +z is ahead of it. */
    public LiveMesh turnY(float degrees) { return turn(2, 0, degrees); }

    /** Turns round z: + tips what stands up toward -x. */
    public LiveMesh turnZ(float degrees) { return turn(0, 1, degrees); }

    private LiveMesh turn(int a, int b, float degrees) {
        if (degrees == 0) return this;
        float s = (float) Math.sin(Math.toRadians(degrees)), c = (float) Math.cos(Math.toRadians(degrees));
        for (int r = 0; r < 12; r += 4) {
            float pa = place[r + a], pb = place[r + b];
            place[r + a] = pa * c + pb * s;
            place[r + b] = pb * c - pa * s;
        }
        return this;
    }

    /** Multiplies the current place by a 3 x 4 matrix given row by row (from the game's own pose, for what is worn). */
    public LiveMesh apply(float[] m) {
        float[] p = place, out = new float[12];
        for (int r = 0; r < 12; r += 4) {
            for (int c = 0; c < 4; c++) out[r + c] = p[r] * m[c] + p[r + 1] * m[4 + c] + p[r + 2] * m[8 + c] + (c == 3 ? p[r + 3] : 0);
        }
        System.arraycopy(out, 0, place, 0, 12);
        return this;
    }

    /** Where a point of the current place is, camera-relative. */
    public float[] where(float x, float y, float z) {
        return new float[]{place[0] * x + place[1] * y + place[2] * z + place[3], place[4] * x + place[5] * y + place[6] * z + place[7],
                place[8] * x + place[9] * y + place[10] * z + place[11]};
    }

    // =========================
    // Sheets
    // =========================

    /** Begins a sheet of rows x cols points. Every point has to be given before sheet(...). */
    public LiveMesh grid(int rows, int cols) {
        room(rows * cols);
        this.rows = rows;
        this.cols = cols;
        return this;
    }

    public void point(int row, int col, float x, float y, float z, float u, float v, int argb) {
        int i = row * cols + col;
        points[i * 3] = place[0] * x + place[1] * y + place[2] * z + place[3];
        points[i * 3 + 1] = place[4] * x + place[5] * y + place[6] * z + place[7];
        points[i * 3 + 2] = place[8] * x + place[9] * y + place[10] * z + place[11];
        spots[i * 2] = u;
        spots[i * 2 + 1] = v;
        tints[i] = argb;
    }

    /**
     * Draws the grid. round: its last column stands where its first does (a tube), so the shading goes on across the seam.
     * Faces none of whose corners can be seen (alpha 0) are left out.
     */
    public void sheet(boolean round, int sides) {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int left = c > 0 ? c - 1 : round ? cols - 2 : 0, right = c < cols - 1 ? c + 1 : round ? 1 : cols - 1;
                int a = (r * cols + left) * 3, b = (r * cols + right) * 3, up = (Math.max(0, r - 1) * cols + c) * 3, down = (Math.min(rows - 1, r + 1) * cols + c) * 3;
                float ax = points[b] - points[a], ay = points[b + 1] - points[a + 1], az = points[b + 2] - points[a + 2];
                float dx = points[down] - points[up], dy = points[down + 1] - points[up + 1], dz = points[down + 2] - points[up + 2];
                float nx = dy * az - dz * ay, ny = dz * ax - dx * az, nz = dx * ay - dy * ax;
                float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                int n = (r * cols + c) * 3;
                if (length < 1.0E-9f) {                                  // a point where all columns meet: straight up, or as the row beside it
                    normals[n] = 0;
                    normals[n + 1] = r == 0 ? 1 : -1;
                    normals[n + 2] = 0;
                } else {
                    normals[n] = nx / length;
                    normals[n + 1] = ny / length;
                    normals[n + 2] = nz / length;
                }
            }
        }
        for (int r = 0; r + 1 < rows; r++) {
            for (int c = 0; c + 1 < cols; c++) {
                int a = r * cols + c, b = a + cols, d = a + 1, e = b + 1;
                if ((tints[a] | tints[b] | tints[d] | tints[e]) >>> 24 == 0) continue;
                if ((sides & FRONT) != 0) face(a, b, e, d, 1);
                if ((sides & BACK) != 0) face(d, e, b, a, -1);
            }
        }
    }

    private void face(int a, int b, int c, int d, int way) {
        corner(a, way);
        corner(b, way);
        corner(c, way);
        corner(d, way);
    }

    private void corner(int i, int way) {
        raw(points[i * 3], points[i * 3 + 1], points[i * 3 + 2], spots[i * 2], spots[i * 2 + 1],
                normals[i * 3] * way, normals[i * 3 + 1] * way, normals[i * 3 + 2] * way, tints[i]);
    }

    // =========================
    // Strands
    // =========================

    /** Begins a thread through n points (at least 2). */
    public LiveMesh strand(int n) {
        room(n);
        rows = n;
        cols = 1;
        return this;
    }

    /** One point of the thread: how wide it is there (blocks, times the current size), and its colour. */
    public void knot(int i, float x, float y, float z, float width, int argb) {
        point(i, 0, x, y, z, 0, 0, argb);
        widths[i] = width * (float) Math.sqrt(place[0] * place[0] + place[4] * place[4] + place[8] * place[8]);
    }

    /**
     * Draws the thread broadside to the viewer. The picture's u runs along it: once over it for each piece between two points, so a
     * picture that joins with itself left to right never shows where they meet. v runs across.
     */
    public void sew(float u0, float v0, float u1, float v1) {
        int n = rows;
        float lx = 0, ly = 0, lz = 0;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 3, b = Math.min(n - 1, i + 1) * 3, p = i * 3;
            float tx = points[b] - points[a], ty = points[b + 1] - points[a + 1], tz = points[b + 2] - points[a + 2];
            float ex = points[p], ey = points[p + 1], ez = points[p + 2];
            float sx = ty * ez - tz * ey, sy = tz * ex - tx * ez, sz = tx * ey - ty * ex;       // along x (from the eye to it): across, as the viewer sees it
            float length = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (length < 1.0E-9f) {
                sx = lx;
                sy = ly;
                sz = lz;
            } else {
                sx /= length;
                sy /= length;
                sz /= length;
            }
            lx = sx;
            ly = sy;
            lz = sz;
            normals[p] = sx * widths[i] * .5f;
            normals[p + 1] = sy * widths[i] * .5f;
            normals[p + 2] = sz * widths[i] * .5f;
        }
        for (int i = 0; i + 1 < n; i++) {
            if ((tints[i] | tints[i + 1]) >>> 24 == 0) continue;
            int p = i * 3, q = p + 3;
            float px = points[p], py = points[p + 1], pz = points[p + 2], qx = points[q], qy = points[q + 1], qz = points[q + 2];
            // toward the viewer: such a thread is lit from where it is looked at
            float d = (float) Math.sqrt(px * px + py * py + pz * pz), nx = -px / Math.max(d, 1.0E-6f), ny = -py / Math.max(d, 1.0E-6f), nz = -pz / Math.max(d, 1.0E-6f);
            raw(px - normals[p], py - normals[p + 1], pz - normals[p + 2], u0, v1, nx, ny, nz, tints[i]);
            raw(qx - normals[q], qy - normals[q + 1], qz - normals[q + 2], u1, v1, nx, ny, nz, tints[i + 1]);
            raw(qx + normals[q], qy + normals[q + 1], qz + normals[q + 2], u1, v0, nx, ny, nz, tints[i + 1]);
            raw(px + normals[p], py + normals[p + 1], pz + normals[p + 2], u0, v0, nx, ny, nz, tints[i]);
        }
    }

    // =========================
    // Single faces
    // =========================

    /** A square of this size round a point that faces the viewer, its top up in the world. */
    public void disc(float x, float y, float z, float size, float u0, float v0, float u1, float v1, int argb) {
        disc(x, y, z, size, size, u0, v0, u1, v1, argb);
    }

    /** The same, wide and high. */
    public void disc(float x, float y, float z, float wide, float high, float u0, float v0, float u1, float v1, int argb) {
        disc(x, y, z, 0, wide, high, u0, v0, u1, v1, argb);
    }

    /**
     * The same, pushed this many blocks away from the viewer and as large to the eye as before: light round something solid. Where the disc stood in the middle
     * of it, it would be cut off along a hard line; behind it, it is a rim of light from every side.
     */
    public void disc(float x, float y, float z, float behind, float wide, float high, float u0, float v0, float u1, float v1, int argb) {
        if (argb >>> 24 == 0) return;
        float k = (float) Math.sqrt(place[0] * place[0] + place[4] * place[4] + place[8] * place[8]) * .5f;
        float cx = place[0] * x + place[1] * y + place[2] * z + place[3], cy = place[4] * x + place[5] * y + place[6] * z + place[7],
                cz = place[8] * x + place[9] * y + place[10] * z + place[11];
        float d = (float) Math.sqrt(cx * cx + cy * cy + cz * cz), flat = (float) Math.sqrt(cx * cx + cz * cz);
        if (d < 1.0E-4f) return;
        if (behind != 0) {
            float further = Math.max(.05f, 1 + behind / d);
            cx *= further;
            cy *= further;
            cz *= further;
            k *= further;
            d *= further;
            flat *= further;
        }
        // right = ahead x up, up = right x ahead
        float ax = cx / d, ay = cy / d, az = cz / d, rx = flat < 1.0E-4f ? 1 : -cz / flat, rz = flat < 1.0E-4f ? 0 : cx / flat;
        float ux = -rz * ay, uy = rz * ax - rx * az, uz = rx * ay;
        float w = wide * k, h = high * k;
        raw(cx - rx * w + ux * h, cy + uy * h, cz - rz * w + uz * h, u0, v0, -ax, -ay, -az, argb);
        raw(cx - rx * w - ux * h, cy - uy * h, cz - rz * w - uz * h, u0, v1, -ax, -ay, -az, argb);
        raw(cx + rx * w - ux * h, cy - uy * h, cz + rz * w - uz * h, u1, v1, -ax, -ay, -az, argb);
        raw(cx + rx * w + ux * h, cy + uy * h, cz + rz * w + uz * h, u1, v0, -ax, -ay, -az, argb);
    }

    /** One corner as it is, already camera-relative. Four of them, counter-clockwise as its front is looked at, are a face. */
    public void raw(float x, float y, float z, float u, float v, float nx, float ny, float nz, int argb) {
        if (corners >= MOST && corners % 4 == 0) return;
        if (corners == colours.length) {
            at = Arrays.copyOf(at, at.length * 2);
            colours = Arrays.copyOf(colours, colours.length * 2);
            lights = Arrays.copyOf(lights, lights.length * 2);
        }
        if (even > 0) {
            nx = lerp(even, nx, LIT_X);
            ny = lerp(even, ny, LIT_Y);
            nz = lerp(even, nz, LIT_Z);
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length > 1.0E-4f) {
                nx /= length;
                ny /= length;
                nz /= length;
            }
        }
        int o = corners * FLOATS;
        at[o] = x;
        at[o + 1] = y;
        at[o + 2] = z;
        at[o + 3] = u;
        at[o + 4] = v;
        at[o + 5] = nx;
        at[o + 6] = ny;
        at[o + 7] = nz;
        colours[corners] = argb;
        lights[corners++] = light;
    }

    private void room(int n) {
        if (n <= tints.length) return;
        int size = Integer.highestOneBit(n - 1) * 2;
        points = new float[3 * size];
        normals = new float[3 * size];
        spots = new float[2 * size];
        widths = new float[size];
        tints = new int[size];
    }

    // =========================
    // Numbers: a cloth asks for a thousand sines a frame
    // =========================

    private static final int WAVE = 1 << 14;
    private static final float[] SINES = new float[WAVE];
    private static final float TO_WAVE = (float) (WAVE / (Math.PI * 2));

    static {
        for (int i = 0; i < WAVE; i++) SINES[i] = (float) Math.sin(i * Math.PI * 2 / WAVE);
    }

    /** Out of a table, right to three digits: many times faster than Math.sin, and enough for whatever sways. */
    public static float sin(float a) {
        return SINES[(int) Math.floor(a * TO_WAVE + .5f) & WAVE - 1];
    }

    public static float cos(float a) {
        return SINES[(int) Math.floor(a * TO_WAVE + .5f + WAVE / 4f) & WAVE - 1];
    }

    // =========================
    // Colours
    // =========================

    /** A colour with this alpha (0..1), its red, green and blue times k (0..1). */
    public static int tint(int rgb, float k, float alpha) {
        int a = Math.round(clamp(alpha) * 255);
        k = clamp(k);
        return a << 24 | Math.round((rgb >> 16 & 255) * k) << 16 | Math.round((rgb >> 8 & 255) * k) << 8 | Math.round((rgb & 255) * k);
    }

    /** Between two colours without alpha. */
    public static int mix(int from, int to, float t) {
        t = clamp(t);
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round((from >> s & 255) + ((to >> s & 255) - (from >> s & 255)) * t) << s;
        return out;
    }

    public static float clamp(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    public static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    /** 0 up to a, 1 from b on, softly in between (b may be less than a). */
    public static float smooth(float a, float b, float v) {
        float t = clamp((v - a) / (b - a));
        return t * t * (3 - 2 * t);
    }
}
