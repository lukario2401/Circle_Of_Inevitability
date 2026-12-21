package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

/**
 * The Chaos Mist's Mist Sphere as faces, in model pixels (16 to a block, y down, front -z, as HandGear shapes are).
 * Plain Java, no game classes, so tools/tests/ChaosMistSphereTest can check it and
 * tools/model_gen/chaos_mist/preview.py can draw it without the game.
 *
 * What it is: a clear glass sphere with pale white fog shifting inside it.
 *   - The glass: a thin shell drawn twice, its outside (faint, with a few streaks) and its inside (fainter still), so the
 *     far wall shows through the near one and the sphere reads as round glass, not a ball.
 *   - The veil: a second, slightly smaller shell of patchy mist that turns slowly about a tilted axis, so the fog
 *     against the glass is always moving.
 *   - The fog: 4 to 8 soft lumps of mist (more the fuller the Gray bar) that drift inside on slow paths of their own,
 *     swelling and thinning as they go. They never leave the glass.
 *   - The core: a small pale glow in the middle that breathes, brighter the fuller the Gray bar.
 *   - Two highlights on the glass, a bright one up front and a faint rim light low at the back.
 * sphere(...) writes the glass, veil and fog into 'lit' (lit like the holder) and the core and highlights into 'glow'
 * (drawn full bright in the glow colour).
 *
 * The texture is textures/item/chaos_mist_model.png (64 x 64), painted by tools/model_gen/chaos_mist/sphere.py; the
 * zones below must match its ZONES.
 */
public final class SphereShape {

    public static final int TEXTURE_SIZE = 64;

    static final QuadMesh.Rect GLASS = zone(0, 0, 16, 16), GLASS_BACK = zone(16, 0, 16, 16),
            FOG = zone(32, 0, 16, 16), CORE = zone(48, 0, 16, 16),
            HIGHLIGHT = zone(0, 16, 16, 16), VEIL = zone(16, 16, 32, 16);

    /** Glass shell: bands round it (longitude) and from top to bottom (latitude). */
    public static final int GLASS_LON = 14, GLASS_LAT = 10;
    /** Veil shell. */
    public static final int VEIL_LON = 10, VEIL_LAT = 7;
    /** Each lump of fog (each of its layers). */
    public static final int FOG_LON = 7, FOG_LAT = 5;
    /**
     * Each lump is drawn as nested shells of faint mist, these sizes of the lump: the mist piles up toward its middle
     * and thins out at its edge, so a lump reads as soft fog, not a ball.
     */
    static final float[] FOG_LAYERS = {1f, .68f, .4f};
    /** The core is drawn the same way: a faint halo round a small bright heart. */
    static final float[] CORE_LAYERS = {1f, .72f, .46f, .24f};
    /** The core's own mesh is a little rounder than a lump's. */
    public static final int CORE_LON = 10, CORE_LAT = 7;
    /** Lumps of fog with an empty bar and how many more a full one adds. */
    public static final int FOG_MIN = 4, FOG_EXTRA = 4, FOG_MAX = FOG_MIN + FOG_EXTRA;

    /** The veil's radius, as a share of the sphere's. */
    public static final float VEIL_RADIUS = .82f;
    /** A lump's radius (share of the sphere's) and how much it swells and thins (share of its own). */
    public static final float FOG_RADIUS = .34f, FOG_BREATH = .25f;
    /** Lumps are drawn out along one axis into wisps, by up to this much (share of their radius). */
    public static final float FOG_STRETCH = .55f;
    /** No part of any lump comes closer to the glass than this share of the radius. */
    public static final float FOG_MARGIN = .08f;
    /** The core's radius: empty bar and full bar (shares of the sphere's), and how much it breathes. */
    public static final float CORE_RADIUS = .16f, CORE_FULL = .3f, CORE_BREATH = .15f;
    /** How fast the veil turns (degrees a tick at swirl 1). */
    public static final float VEIL_SPIN = 1.1f;
    /** The highlights sit this far out (share of the radius), so they never flicker into the glass. */
    public static final float HIGHLIGHT_LIFT = 1.012f;

    /** How the sphere looks this frame: 'gray' 0..1 (the Gray bar), 'swirl' how fast the fog moves (1 calm). */
    public record Look(float gray, float swirl) {
        public static final Look CALM = new Look(0, 1);

        public Look {
            gray = Float.isNaN(gray) ? 0 : Math.max(0, Math.min(1, gray));
            swirl = Float.isNaN(swirl) ? 1 : Math.max(0, Math.min(8, swirl));
        }
    }

    private SphereShape() {}

    private static QuadMesh.Rect zone(int x, int y, int w, int h) {
        return QuadMesh.rect(x, y, w, h);
    }

    /** How many lumps of fog a sphere with this much Gray (0..1) holds. */
    public static int fogCount(float gray) {
        if (!(gray > 0)) return FOG_MIN;
        return FOG_MIN + Math.round(FOG_EXTRA * Math.min(1, gray));
    }

    /** The radii (x, y, z) of lump 'i' at 'age', for a sphere of radius 'radius'. */
    public static float[] fogRadii(int i, float age, float swirl, float radius) {
        float t = age * swirl;
        float base = radius * FOG_RADIUS * (1 - .12f * (i % 3));
        float[] r = {
                base * (1 + FOG_BREATH * (float) Math.sin(t * .045f + i * 1.7f)),
                base * (1 + FOG_BREATH * (float) Math.sin(t * .038f + i * 2.3f + 1)),
                base * (1 + FOG_BREATH * (float) Math.sin(t * .052f + i * .9f + 2))};
        // drawn out into a wisp along one axis (which one goes round the lumps), slowly pulling in and out
        r[i % 3] *= 1 + FOG_STRETCH * (.6f + .4f * (float) Math.sin(t * .03f + i * 1.1f));
        return r;
    }

    /**
     * Where lump 'i' is at 'age' (relative to the centre): each drifts on a slow path of its own (three sines with
     * unrelated speeds), kept far enough in that it never pokes through the glass.
     */
    public static float[] fogCentre(int i, float age, float swirl, float radius) {
        float t = age * swirl;
        double g = i * 2.39996;                                  // the golden angle: lumps start spread round the sphere
        float x = (float) Math.sin(t * (.021 + .006 * (i % 4)) + g);
        float y = (float) Math.sin(t * (.017 + .005 * (i % 3)) + g * 1.3 + 1) * .8f;
        float z = (float) Math.sin(t * (.025 + .004 * (i % 5)) + g * .7 + 2);
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        float[] r = fogRadii(i, age, swirl, radius);
        float biggest = Math.max(r[0], Math.max(r[1], r[2]));
        float reach = Math.max(0, radius * (1 - FOG_MARGIN) - biggest);
        float scale = length > 1.0E-6f ? reach * Math.min(1, length) / length : 0;
        return new float[]{x * scale, y * scale, z * scale};
    }

    /** The core's radius at 'age'. */
    public static float coreRadius(float age, float gray, float radius) {
        float size = CORE_RADIUS + (CORE_FULL - CORE_RADIUS) * Math.max(0, Math.min(1, gray));
        return radius * size * (1 + CORE_BREATH * (float) Math.sin(age * .08f));
    }

    /**
     * The sphere of radius 'radius' (pixels) centred on (cx, cy, cz) as it looks at 'age' (ticks): glass, veil and
     * fog into 'lit', the core and the highlights into 'glow'.
     */
    public static void sphere(QuadMesh lit, QuadMesh glow, float cx, float cy, float cz, float radius, float age, Look look) {
        if (look == null) look = Look.CALM;
        float[] none = Turn.identity();

        // the far wall seen from inside, then the near wall from outside
        shell(lit, GLASS_BACK, cx, cy, cz, radius, radius, radius, GLASS_LON, GLASS_LAT, none, false);
        shell(lit, GLASS, cx, cy, cz, radius, radius, radius, GLASS_LON, GLASS_LAT, none, true);

        // the veil turning inside the glass, both sides
        float[] veilTurn = Turn.axisAngle(.35f, 1f, .2f, age * look.swirl() * VEIL_SPIN);
        float vr = radius * VEIL_RADIUS;
        shell(lit, VEIL, cx, cy, cz, vr, vr, vr, VEIL_LON, VEIL_LAT, veilTurn, false);
        shell(lit, VEIL, cx, cy, cz, vr, vr, vr, VEIL_LON, VEIL_LAT, veilTurn, true);

        // the drifting lumps of fog
        int count = fogCount(look.gray());
        for (int i = 0; i < count; i++) {
            float[] at = fogCentre(i, age, look.swirl(), radius);
            float[] r = fogRadii(i, age, look.swirl(), radius);
            float[] turn = Turn.axisAngle(i % 2 == 0 ? 1 : -.4f, .6f, i % 3 - 1f, age * look.swirl() * (.7f + .2f * i));
            for (float layer : FOG_LAYERS)
                shell(lit, FOG, cx + at[0], cy + at[1], cz + at[2], r[0] * layer, r[1] * layer, r[2] * layer,
                        FOG_LON, FOG_LAT, turn, true);
        }

        // the core, breathing
        float core = coreRadius(age, look.gray(), radius);
        for (float layer : CORE_LAYERS)
            shell(glow, CORE, cx, cy, cz, core * layer, core * layer, core * layer, CORE_LON, CORE_LAT, none, true);

        // highlights: a bright spot up front on the left, a faint rim light low at the back
        patch(glow, HIGHLIGHT, cx, cy, cz, radius * HIGHLIGHT_LIFT, .16f, .36f, -2.35f, -1.6f);
        patch(glow, HIGHLIGHT, cx, cy, cz, radius * HIGHLIGHT_LIFT, .7f, .82f, .5f, 1.4f);
    }

    /** A point on a unit sphere: 'lat' 0 (top, -y) .. 1 (bottom), 'lon' in radians. */
    static float[] onSphere(float lat, double lon) {
        double theta = Math.PI * lat;
        float s = (float) Math.sin(theta);
        return new float[]{s * (float) Math.cos(lon), -(float) Math.cos(theta), s * (float) Math.sin(lon)};
    }

    /**
     * An ellipsoid of radii (rx, ry, rz) round (cx, cy, cz), turned by 'turn', in 'lon' x 'lat' faces: looking out
     * ('outward') or in. The texture rect wraps once round it.
     */
    static void shell(QuadMesh mesh, QuadMesh.Rect rect, float cx, float cy, float cz, float rx, float ry, float rz,
                      int lon, int lat, float[] turn, boolean outward) {
        float du = rect.width() / lon, dv = rect.height() / lat;
        for (int i = 0; i < lat; i++)
            for (int j = 0; j < lon; j++) {
                float[] a = put(onSphere(i / (float) lat, 2 * Math.PI * j / lon), rx, ry, rz, turn, cx, cy, cz);
                float[] b = put(onSphere(i / (float) lat, 2 * Math.PI * (j + 1) / lon), rx, ry, rz, turn, cx, cy, cz);
                float[] c = put(onSphere((i + 1) / (float) lat, 2 * Math.PI * (j + 1) / lon), rx, ry, rz, turn, cx, cy, cz);
                float[] d = put(onSphere((i + 1) / (float) lat, 2 * Math.PI * j / lon), rx, ry, rz, turn, cx, cy, cz);
                // which way it faces: out from the centre through the middle of the face
                float mx = (a[0] + b[0] + c[0] + d[0]) / 4 - cx, my = (a[1] + b[1] + c[1] + d[1]) / 4 - cy,
                        mz = (a[2] + b[2] + c[2] + d[2]) / 4 - cz;
                float s = outward ? 1 : -1;
                mesh.quad(a, b, c, d, QuadMesh.rect(rect.u() + du * j, rect.v() + dv * i, du, dv), mx * s, my * s, mz * s);
            }
    }

    /** A curved patch of the sphere, latitudes lat0..lat1 (0 top .. 1 bottom) and longitudes lon0..lon1, facing out. */
    static void patch(QuadMesh mesh, QuadMesh.Rect rect, float cx, float cy, float cz, float radius,
                      float lat0, float lat1, float lon0, float lon1) {
        int rows = 2, cols = 3;
        float du = rect.width() / cols, dv = rect.height() / rows;
        float[] none = Turn.identity();
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) {
                float la = lat0 + (lat1 - lat0) * i / rows, lb = lat0 + (lat1 - lat0) * (i + 1) / rows;
                double oa = lon0 + (lon1 - lon0) * j / (double) cols, ob = lon0 + (lon1 - lon0) * (j + 1) / (double) cols;
                float[] a = put(onSphere(la, oa), radius, radius, radius, none, cx, cy, cz);
                float[] b = put(onSphere(la, ob), radius, radius, radius, none, cx, cy, cz);
                float[] c = put(onSphere(lb, ob), radius, radius, radius, none, cx, cy, cz);
                float[] d = put(onSphere(lb, oa), radius, radius, radius, none, cx, cy, cz);
                float mx = (a[0] + c[0]) / 2 - cx, my = (a[1] + c[1]) / 2 - cy, mz = (a[2] + c[2]) / 2 - cz;
                mesh.quad(a, b, c, d, QuadMesh.rect(rect.u() + du * j, rect.v() + dv * i, du, dv), mx, my, mz);
            }
    }

    private static float[] put(float[] unit, float rx, float ry, float rz, float[] turn, float cx, float cy, float cz) {
        float[] p = Turn.apply(turn, unit[0] * rx, unit[1] * ry, unit[2] * rz);
        p[0] += cx;
        p[1] += cy;
        p[2] += cz;
        return p;
    }

    /** Small 3 x 3 turn helpers (row major; a point p goes to M p), the same maths as the die's. */
    static final class Turn {
        private Turn() {}

        static float[] identity() {
            return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        }

        /** A turn of 'degrees' about the axis (ax, ay, az) (need not be unit length), right-handed. */
        static float[] axisAngle(float ax, float ay, float az, float degrees) {
            float length = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            if (!(length > 1.0E-6f)) return identity();
            ax /= length;
            ay /= length;
            az /= length;
            double a = Math.toRadians(degrees);
            float c = (float) Math.cos(a), s = (float) Math.sin(a), t = 1 - c;
            return new float[]{
                    t * ax * ax + c, t * ax * ay - s * az, t * ax * az + s * ay,
                    t * ax * ay + s * az, t * ay * ay + c, t * ay * az - s * ax,
                    t * ax * az - s * ay, t * ay * az + s * ax, t * az * az + c};
        }

        static float[] apply(float[] m, float x, float y, float z) {
            return new float[]{m[0] * x + m[1] * y + m[2] * z, m[3] * x + m[4] * y + m[5] * z, m[6] * x + m[7] * y + m[8] * z};
        }
    }

    // ---- in the hand

    /** The sphere's radius in pixels: in third person, and in your own first-person view (a little bigger, it is closer). */
    public static final float RADIUS = 2.4f, FIRST_PERSON_RADIUS = 2.7f;
    /** How far the sphere sits into the fingers: share of its diameter above the bottom of the hand. */
    public static final float GRIP = .24f;
    /** How far in front of the arm's centre it sits (pixels, toward -z, the front). */
    public static final float FORWARD = 1.7f;
    /** How far it bobs up and down as it floats a little in the fingers (pixels) and how fast (radians a tick). */
    public static final float BOB = .18f, BOB_SPEED = .06f;

    /**
     * Where the sphere's centre sits in the arm's pixels (HandGear: y down, the hand is the bottom of the arm, front
     * -z): under the middle of the hand, a little forward, sunk GRIP of its diameter into the fingers, bobbing gently.
     */
    public static float[] inHand(boolean rightArm, boolean slim, float radius, float age) {
        float width = slim ? 3 : 4;
        float minX = rightArm ? 1 - width : -1, maxX = minX + width;
        float bob = BOB * (float) Math.sin(age * BOB_SPEED);
        return new float[]{(minX + maxX) / 2, 10 + 2 * radius * (.5f - GRIP) + bob, -FORWARD};
    }
}
