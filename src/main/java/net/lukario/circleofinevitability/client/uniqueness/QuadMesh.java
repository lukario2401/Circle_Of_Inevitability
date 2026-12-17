package net.lukario.circleofinevitability.client.uniqueness;

import java.util.Arrays;

/**
 * A handful of textured four-cornered faces built in model pixels (16 to a block, y down, as ModelPart cubes are), for
 * a shape that bends or moves every frame (a cape, a hood) and so can't be a baked model. Plain Java, no game classes:
 * build it, then hand every corner to a Sink that writes it out (WornLook does that for pieces drawn on a wearer).
 *
 *   QuadMesh mesh = new QuadMesh(64, 64);                              // the texture's size in pixels
 *   mesh.quad(a, b, c, d, QuadMesh.rect(0, 0, 16, 32), 0, 0, 1);       // corners, texture rect, which way it faces
 *   mesh.box(-4, -8, -4, 4, 0, 4, QuadMesh.rect(34, 0, 16, 16), QuadMesh.rect(50, 0, 14, 14), QuadMesh.OPEN_BOTTOM);
 *   mesh.emit((x, y, z, u, v, nx, ny, nz) -> ...);
 *
 * Each face is drawn from one side only, the side it faces: quad(...) puts its corners in the order the game expects
 * (counter-clockwise seen from that side) whatever order they were given in, and its normal points that way. So a
 * cloth seen from both sides is two faces, one each way (box(...) does that with an inside texture).
 * Texture corners: the rect's top-left goes on the first corner given, top-right on the second, then bottom-right and
 * bottom-left.
 */
public final class QuadMesh {

    /** Writes out one corner: position in model pixels, texture spot 0..1, unit normal. */
    @FunctionalInterface
    public interface Sink {
        void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz);
    }

    /** A texture rectangle in pixels. */
    public record Rect(float u, float v, float width, float height) {}

    public static Rect rect(float u, float v, float width, float height) {
        return new Rect(u, v, width, height);
    }

    /** Faces box(...) leaves out (or them together). */
    public static final int OPEN_TOP = 1, OPEN_BOTTOM = 2, OPEN_FRONT = 4, OPEN_BACK = 8, OPEN_LEFT = 16, OPEN_RIGHT = 32;

    private static final int FLOATS = 8 * 4;        // x y z u v nx ny nz, four corners

    private final float textureWidth, textureHeight;
    private float[] data = new float[FLOATS * 16];
    private int quads;

    public QuadMesh(float textureWidth, float textureHeight) {
        if (textureWidth <= 0 || textureHeight <= 0) throw new IllegalArgumentException("Texture size must be positive");
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    public int size() {
        return quads;
    }

    public void clear() {
        quads = 0;
    }

    /**
     * One face from its four corners {x, y, z} (in order round its edge), textured with 'rect', seen from the side
     * (fx, fy, fz) points to. A face with no area is left out.
     */
    public QuadMesh quad(float[] a, float[] b, float[] c, float[] d, Rect rect, float fx, float fy, float fz) {
        float[][] p = {a, b, c, d};
        float u0 = rect.u() / textureWidth, v0 = rect.v() / textureHeight;
        float u1 = (rect.u() + rect.width()) / textureWidth, v1 = (rect.v() + rect.height()) / textureHeight;
        float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};

        // the face's own normal from its corners (two diagonals: right for a slightly bent face too)
        float ex = c[0] - a[0], ey = c[1] - a[1], ez = c[2] - a[2];
        float gx = d[0] - b[0], gy = d[1] - b[1], gz = d[2] - b[2];
        float nx = ey * gz - ez * gy, ny = ez * gx - ex * gz, nz = ex * gy - ey * gx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (!(length > 1.0E-6f)) return this;
        nx /= length;
        ny /= length;
        nz /= length;
        // corners counter-clockwise seen from the side it faces: (b - a) x (d - a) points that way
        boolean flip = nx * fx + ny * fy + nz * fz < 0;
        if (flip) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        ensure();
        int o = quads * FLOATS;
        for (int n = 0; n < 4; n++) {
            int i = flip ? 3 - n : n;
            data[o++] = p[i][0];
            data[o++] = p[i][1];
            data[o++] = p[i][2];
            data[o++] = uv[i][0];
            data[o++] = uv[i][1];
            data[o++] = nx;
            data[o++] = ny;
            data[o++] = nz;
        }
        quads++;
        return this;
    }

    /**
     * A box from (x0, y0, z0) to (x1, y1, z1), every face textured with 'outside' facing out and, if 'inside' is not
     * null, again with 'inside' facing in (a hood, a sleeve, a collar you can look into). 'open' leaves faces out:
     * OPEN_TOP | OPEN_BOTTOM ... (top is -y, front is -z, left is -x, as on a model).
     */
    public QuadMesh box(float x0, float y0, float z0, float x1, float y1, float z1, Rect outside, Rect inside, int open) {
        float[] p000 = {x0, y0, z0}, p100 = {x1, y0, z0}, p110 = {x1, y1, z0}, p010 = {x0, y1, z0};
        float[] p001 = {x0, y0, z1}, p101 = {x1, y0, z1}, p111 = {x1, y1, z1}, p011 = {x0, y1, z1};
        // each face: corners top-left, top-right, bottom-right, bottom-left as seen from outside, and its direction
        face(open, OPEN_FRONT, p100, p000, p010, p110, 0, 0, -1, outside, inside);     // front (-z)
        face(open, OPEN_BACK, p001, p101, p111, p011, 0, 0, 1, outside, inside);       // back (+z)
        face(open, OPEN_LEFT, p000, p001, p011, p010, -1, 0, 0, outside, inside);      // left (-x)
        face(open, OPEN_RIGHT, p101, p100, p110, p111, 1, 0, 0, outside, inside);      // right (+x)
        face(open, OPEN_TOP, p001, p101, p100, p000, 0, -1, 0, outside, inside);       // top (-y)
        face(open, OPEN_BOTTOM, p010, p110, p111, p011, 0, 1, 0, outside, inside);     // bottom (+y)
        return this;
    }

    private void face(int open, int which, float[] a, float[] b, float[] c, float[] d,
                      float fx, float fy, float fz, Rect outside, Rect inside) {
        if ((open & which) != 0) return;
        quad(a, b, c, d, outside, fx, fy, fz);
        if (inside != null) quad(b, a, d, c, inside, -fx, -fy, -fz);
    }

    /** Hands every corner, face by face, to 'sink'. */
    public void emit(Sink sink) {
        int o = 0;
        for (int q = 0; q < quads; q++) {
            for (int n = 0; n < 4; n++) {
                sink.vertex(data[o], data[o + 1], data[o + 2], data[o + 3], data[o + 4], data[o + 5], data[o + 6], data[o + 7]);
                o += 8;
            }
        }
    }

    /** A copy that keeps its faces when this mesh is cleared and built again (for drawing that happens later). */
    public QuadMesh copy() {
        QuadMesh copy = new QuadMesh(textureWidth, textureHeight);
        copy.data = Arrays.copyOf(data, Math.max(FLOATS, quads * FLOATS));
        copy.quads = quads;
        return copy;
    }

    private void ensure() {
        if ((quads + 1) * FLOATS > data.length) data = Arrays.copyOf(data, data.length * 2);
    }
}
