package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.client.gear.GearMesh;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Puts a GearMesh, or a plain face, into a mesh of LiveLooks. Client only, render thread only (it builds in two sheets of its own).
 *
 *   Matrix4f place = ForgeMesh.place(x - camera.x, y - camera.y, z - camera.z, 1);        // blocks from the camera; from here on in pixels, y up
 *   ForgeMesh.draw(frame.solid(mesh.texture()), mesh, mesh.pose().turn("handle", 20, 0, 0), place, light, tints, 0xFFFFFFFF);
 *
 * Which mesh of the frame: solid(...) for everything one can touch. Its lit faces take 'light'; its glowing ones are drawn there too, full bright and
 * evenly so from every side. soft(...) for what is half clear and hides nothing behind it (water, flames): it knows no light, so darken the colour
 * (shade). glow(...) for light laid over something: the same faces once more, in the same place, make it shine.
 *
 * 'place' goes straight to where the camera sees it: push and move of the LiveMesh itself do nothing here. at(mesh) is the mesh's current place for a
 * look that uses them. Faces are seen from their front only.
 */
public final class ForgeMesh {
    private ForgeMesh() {}

    private static final QuadMesh LIT = GearMesh.sheet(), GLOW = GearMesh.sheet();
    private static final Map<GearMesh, float[]> BOUNDS = new WeakHashMap<>();
    private static final Vector3f A = new Vector3f(), B = new Vector3f(), C = new Vector3f(), D = new Vector3f(), N = new Vector3f(), E = new Vector3f();

    /** From pixels (16 a block, times 'scale') to blocks from the camera. */
    public static Matrix4f place(double x, double y, double z, float scale) {
        return new Matrix4f().translate((float) x, (float) y, (float) z).scale(scale / 16f);
    }

    /** The current place of a LiveMesh, in pixels. */
    public static Matrix4f at(LiveMesh mesh) {
        float[] o = mesh.where(0, 0, 0), x = mesh.where(1, 0, 0), y = mesh.where(0, 1, 0), z = mesh.where(0, 0, 1);
        return new Matrix4f(x[0] - o[0], x[1] - o[1], x[2] - o[2], 0, y[0] - o[0], y[1] - o[1], y[2] - o[2], 0,
                z[0] - o[0], z[1] - o[1], z[2] - o[2], 0, o[0], o[1], o[2], 1).scale(1 / 16f);
    }

    /**
     * Draws what 'pose' shows. tints: the colours (RGB) of the faces with tint 0, 1, 2 ..., or null when there are none; argb: over everything.
     * It leaves the LiveMesh full bright.
     */
    public static void draw(LiveMesh into, GearMesh mesh, GearMesh.Pose pose, Matrix4f place, int light, int[] tints, int argb) {
        if (argb >>> 24 == 0) return;
        if (tints == null) draw(into, pose, place, light, GearMesh.ANY_TINT, argb);
        else for (int tint = GearMesh.NO_TINT; tint < tints.length; tint++) draw(into, pose, place, light, tint, tint < 0 ? argb : times(argb, tints[tint]));
    }

    private static void draw(LiveMesh into, GearMesh.Pose pose, Matrix4f place, int light, int tint, int argb) {
        LIT.clear();
        GLOW.clear();
        pose.build(place, LIT, GLOW, tint);
        into.light(light);
        LIT.emit((x, y, z, u, v, nx, ny, nz) -> into.raw(x, y, z, u, v, nx, ny, nz, argb));
        into.light(LightCoordsUtil.FULL_BRIGHT);
        // straight up is where the game's two lamps shine brightest: a face that glows has no dark side
        GLOW.emit((x, y, z, u, v, nx, ny, nz) -> into.raw(x, y, z, u, v, 0, 1, 0, argb));
    }

    /** One plain face from its corners in pixels {x, y, z} * 4, in order round its edge, each with its own colour; seen from the side (nx, ny, nz). */
    public static void face(LiveMesh into, Matrix4f place, float[] p, int[] argb, float nx, float ny, float nz) {
        place.transformPosition(A.set(p[0], p[1], p[2]));
        place.transformPosition(B.set(p[3], p[4], p[5]));
        place.transformPosition(C.set(p[6], p[7], p[8]));
        place.transformPosition(D.set(p[9], p[10], p[11]));
        place.transformDirection(N.set(nx, ny, nz)).normalize();
        boolean turned = new Vector3f(B).sub(A).cross(E.set(D).sub(A)).dot(N) < 0;
        corner(into, A, 0, 0, argb[0]);
        if (turned) corner(into, D, 0, 1, argb[3]);
        else corner(into, B, 1, 0, argb[1]);
        corner(into, C, 1, 1, argb[2]);
        if (turned) corner(into, B, 1, 0, argb[1]);
        else corner(into, D, 0, 1, argb[3]);
    }

    private static void corner(LiveMesh into, Vector3f at, float u, float v, int argb) {
        into.raw(at.x, at.y, at.z, u, v, N.x, N.y, N.z, argb);
    }

    /** {least x, y, z, most x, y, z} of everything in a shape, in pixels. */
    public static float[] bounds(GearMesh mesh) {
        return BOUNDS.computeIfAbsent(mesh, m -> {
            QuadMesh all = GearMesh.sheet();
            m.pose().build(new Matrix4f(), all, all);
            if (all.size() == 0) return new float[6];
            float[] out = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f};
            all.emit((x, y, z, u, v, nx, ny, nz) -> {
                float[] p = {x, y, z};
                for (int i = 0; i < 3; i++) {
                    out[i] = Math.min(out[i], p[i]);
                    out[i + 3] = Math.max(out[i + 3], p[i]);
                }
            });
            return out;
        });
    }

    // ---- colours

    /** Two colours over each other: the alpha of the first, the product of the rest. */
    public static int times(int argb, int rgb) {
        int out = argb & 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= (argb >> s & 255) * (rgb >> s & 255) / 255 << s;
        return out;
    }

    /** A colour this opaque (0..1) and this bright (0..1). */
    public static int shade(int rgb, float alpha, float bright) {
        int out = Math.round(LiveMesh.clamp(alpha) * 255) << 24;
        float k = LiveMesh.clamp(bright);
        for (int s = 0; s <= 16; s += 8) out |= Math.round((rgb >> s & 255) * k) << s;
        return out;
    }

    public static int solid(int rgb) { return 0xFF000000 | rgb; }
}
