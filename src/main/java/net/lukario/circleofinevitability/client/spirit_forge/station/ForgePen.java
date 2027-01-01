package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * What the four forging minigames are drawn with: one sheet of small pictures, the colours of hot metal, and simple shapes put into
 * the three meshes of LiveLooks.Worn (solid: lit by the world, hides what is behind; soft: see-through, as bright as it is
 * coloured; glow: light added on top). Plain Java, no game classes: tools/model_gen/spirit_forge/stations_preview.py draws the same
 * shapes without the game, and stations_fx.py paints the sheet at the places named here.
 *
 * Everything is in blocks inside the station's own block, turned so that its front is north (-z): the smith stands there and looks
 * toward +z, so +x is on their left and -x on their right.
 */
public final class ForgePen {

    // ---- the sheet: textures/entity/spirit_forge/stations.png (stations_fx.py reads these lines)

    public static final String SHEET = "textures/entity/spirit_forge/stations.png";
    private static final int WIDE = 128, HIGH = 160;

    /** A picture on the sheet, as shares of it. */
    public record Spot(float u0, float v0, float u1, float v1) {
        /** A piece of it: from and to, 0..1 across and down. */
        Spot piece(float x0, float y0, float x1, float y1) {
            return new Spot(u0 + (this.u1 - u0) * x0, v0 + (this.v1 - v0) * y0, u0 + (this.u1 - u0) * x1, v0 + (this.v1 - v0) * y1);
        }
    }

    static final Spot WHITE = spot(0, 0, 8, 8), CELL = spot(8, 0, 8, 8), SIDE = spot(16, 0, 8, 8), BAR = spot(24, 0, 8, 8);
    static final Spot FLAME = spot(0, 8, 8, 8), LAMP = spot(8, 8, 8, 8), DOT = spot(16, 8, 8, 8), NOTCH = spot(24, 8, 8, 8);
    static final Spot MELT = spot(0, 16, 16, 16), WATER = spot(16, 16, 16, 16), GLOW = spot(32, 0, 32, 32), RING = spot(64, 0, 32, 32);
    static final Spot BEAM = spot(96, 0, 16, 16), SPARK = spot(112, 0, 16, 16), CORNERS = spot(96, 16, 16, 16);
    static final Spot NEEDLE = spot(80, 48, 16, 8), GAUGE = spot(0, 64, 28, 88), SCALE = spot(28, 64, 8, 56);
    // how many, the first one's place and size, and the step to the next
    static final Spot[] RUNES = row(5, 0, 32, 16, 16, 16, 0), HALOS = row(5, 0, 48, 16, 16, 16, 0);
    static final Spot[] PUFFS = row(4, 40, 64, 16, 16, 16, 0), CRACKS = row(3, 96, 48, 32, 5, 0, 5);

    private static Spot spot(int x, int y, int width, int height) {
        return new Spot(x / (float) WIDE, y / (float) HIGH, (x + width) / (float) WIDE, (y + height) / (float) HIGH);
    }

    private static Spot[] row(int count, int x, int y, int width, int height, int stepX, int stepY) {
        Spot[] spots = new Spot[count];
        for (int i = 0; i < count; i++) spots[i] = spot(x + stepX * i, y + stepY * i, width, height);
        return spots;
    }

    // ---- heat

    /** The metals cold: iron, diamond, netherite. */
    private static final int[] METALS = {0x5E626C, 0x4C7580, 0x453C44};
    /** The colours of heat; below the first the metal's own colour. A step in them lies at each of ForgeTuning's three bands: red, orange, white. */
    private static final float[] HEATS = {ForgeTuning.RED - .12f, ForgeTuning.RED - .02f, ForgeTuning.RED + .03f, ForgeTuning.ORANGE - .07f, ForgeTuning.ORANGE + .02f,
            ForgeTuning.WHITE - .08f, ForgeTuning.WHITE + .03f, 1f};
    private static final int[] GLOWS = {0x5C4C4E, 0x7C2016, 0xA8210F, 0xD63A14, 0xF4681C, 0xFF9A30, 0xFFD68A, 0xFFF8E6};

    /** The colour of the metal (0 iron, 1 diamond, 2 netherite) at this heat. */
    public static int hot(int metal, float heat) {
        int below = METALS[Math.clamp(metal, 0, METALS.length - 1)];
        if (heat <= 0) return below;
        float from = 0;
        for (int i = 0; i < HEATS.length; i++) {
            if (heat < HEATS[i]) return LiveMesh.mix(below, GLOWS[i], (heat - from) / (HEATS[i] - from));
            from = HEATS[i];
            below = GLOWS[i];
        }
        return below;
    }

    /** How much light hot metal gives, 0..1. */
    public static float shine(float heat) {
        return LiveMesh.smooth(.16f, .6f, heat);
    }

    /**
     * The same where less light falls (k below 1): cold metal is only darker there, glowing metal has the colour of less heat, so that
     * white hot metal has golden sides and not gray ones.
     */
    public static int hot(int metal, float heat, float k) {
        float own = shine(heat);
        return 0xFF000000 | LiveMesh.mix(shade(hot(metal, heat), k), shade(hot(metal, heat - (1 - k) * .62f), 1 - (1 - k) * .35f), own);
    }

    /** The metal of a Sequence, as IngotTier has it: iron to 7, diamond to 4, then netherite. */
    public static int metal(int sequence) {
        return sequence >= 7 || sequence < 0 ? 0 : sequence >= 4 ? 1 : 2;
    }

    // ---- the meshes

    public final LiveMesh solid, soft, glow;
    /** The game's packed light at the station, and how light the world is there, 0..1 (soft things are coloured by it). */
    private final int packed;
    public final float day;

    public ForgePen(LiveMesh solid, LiveMesh soft, LiveMesh glow, int packed, float day) {
        this.solid = solid;
        this.soft = soft;
        this.glow = glow;
        this.packed = packed;
        this.day = LiveMesh.clamp(day);
    }

    /** Solid faces added from now on are lit by the world, and by themselves as strongly as this (0..1). */
    public void lit(float own) {
        int block = Math.max(packed >> 4 & 15, Math.round(LiveMesh.clamp(own) * 15));
        solid.light(packed & 0xFF0000 | block << 4).even(own);
    }

    public ForgePen push() {
        solid.push();
        soft.push();
        glow.push();
        return this;
    }

    public ForgePen pop() {
        solid.pop();
        soft.pop();
        glow.pop();
        return this;
    }

    public ForgePen move(float x, float y, float z) {
        solid.move(x, y, z);
        soft.move(x, y, z);
        glow.move(x, y, z);
        return this;
    }

    public ForgePen turnX(float degrees) {
        solid.turnX(degrees);
        soft.turnX(degrees);
        glow.turnX(degrees);
        return this;
    }

    public ForgePen turnY(float degrees) {
        solid.turnY(degrees);
        soft.turnY(degrees);
        glow.turnY(degrees);
        return this;
    }

    public ForgePen turnZ(float degrees) {
        solid.turnZ(degrees);
        soft.turnZ(degrees);
        glow.turnZ(degrees);
        return this;
    }

    public ForgePen size(float k) {
        solid.size(k);
        soft.size(k);
        glow.size(k);
        return this;
    }

    // ---- colours

    /** This colour with this alpha (0..1). */
    public static int clear(int rgb, float alpha) {
        return LiveMesh.tint(rgb, 1, alpha);
    }

    /** A solid colour, made darker (k below 1). */
    public static int shade(int rgb, float k) {
        return LiveMesh.tint(rgb, k, 1);
    }

    /** A number that is always the same for the same i, 0..1. */
    public static float chance(int i) {
        int n = i * 374761393 + 668265263;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 0xFFFF) / 65536f;
    }

    // ---- shapes

    /** One face: its corners from the top left, down, right and up again, as its front is looked at. */
    static void face(LiveMesh mesh, Spot s, int argb, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        mesh.grid(2, 2);
        mesh.point(0, 0, ax, ay, az, s.u0, s.v0, argb);
        mesh.point(1, 0, bx, by, bz, s.u0, s.v1, argb);
        mesh.point(1, 1, cx, cy, cz, s.u1, s.v1, argb);
        mesh.point(0, 1, dx, dy, dz, s.u1, s.v0, argb);
        mesh.sheet(false, LiveMesh.FRONT);
    }

    /** A face that lies flat and is seen from above. */
    static void plate(LiveMesh mesh, Spot s, int argb, float x0, float z0, float x1, float z1, float y) {
        face(mesh, s, argb, x1, y, z1, x1, y, z0, x0, y, z0, x0, y, z1);
    }

    /** A face that stands and is seen from +z (what faces the viewer once the pen is turned to them). */
    static void sign(LiveMesh mesh, Spot s, int argb, float x0, float y0, float x1, float y1, float z) {
        face(mesh, s, argb, x0, y1, z, x0, y0, z, x1, y0, z, x1, y1, z);
    }

    /**
     * As sign(...), for the solid mesh, but always as bright as it is painted. Signs in layers go here and not into the soft mesh: that one is
     * sorted by the middles of its faces, so which of two signs close together lies on top would change with the view; here depth decides.
     */
    void bright(Spot s, int rgb, float x0, float y0, float x1, float y1, float z) {
        if (x1 <= x0 || y1 <= y0) return;
        lit(1);
        sign(solid, s, rgb | 0xFF000000, x0, y0, x1, y1, z);
    }

    /** The four thin sides of a rectangle lying flat, 'wide' broad, inside its edge. */
    static void frame(LiveMesh mesh, int argb, float x0, float z0, float x1, float z1, float y, float wide) {
        plate(mesh, WHITE, argb, x0, z0, x1, z0 + wide, y);
        plate(mesh, WHITE, argb, x0, z1 - wide, x1, z1, y);
        plate(mesh, WHITE, argb, x0, z0 + wide, x0 + wide, z1 - wide, y);
        plate(mesh, WHITE, argb, x1 - wide, z0 + wide, x1, z1 - wide, y);
    }

    /** A box, its top with one picture and its four sides with another; 'under' draws its bottom too. */
    static void box(LiveMesh mesh, float x0, float y0, float z0, float x1, float y1, float z1, Spot top, int topColour, Spot side, int sideColour, boolean under) {
        face(mesh, top, topColour, x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1);
        face(mesh, side, sideColour, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        face(mesh, side, sideColour, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        face(mesh, side, sideColour, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        face(mesh, side, sideColour, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        if (under) face(mesh, top, sideColour, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    /** A bar as it is cast: its top narrower than its foot. It lies along x, its middle over 0, 0. */
    static void ingot(LiveMesh mesh, float length, float width, float height, int colour) {
        ingot(mesh, length, width, height, colour, shade(colour, .86f), shade(colour, .74f));
    }

    static void ingot(LiveMesh mesh, float length, float width, float height, int colour, int side, int end) {
        float x = length / 2, z = width / 2, tx = x * .86f, tz = z * .68f;
        face(mesh, BAR, colour, tx, height, tz, tx, height, -tz, -tx, height, -tz, -tx, height, tz);
        face(mesh, BAR, side, tx, height, -tz, x, 0, -z, -x, 0, -z, -tx, height, -tz);
        face(mesh, BAR, side, -tx, height, tz, -x, 0, z, x, 0, z, tx, height, tz);
        face(mesh, BAR, end, -tx, height, -tz, -x, 0, -z, -x, 0, z, -tx, height, tz);
        face(mesh, BAR, end, tx, height, tz, x, 0, z, x, 0, -z, tx, height, -tz);
        face(mesh, BAR, end, -x, 0, z, -x, 0, -z, x, 0, -z, x, 0, z);
    }

    /** A line, always broadside to the viewer. */
    static void line(LiveMesh mesh, Spot s, float x0, float y0, float z0, float x1, float y1, float z1, float wide0, float wide1, int from, int to) {
        mesh.strand(2);
        mesh.knot(0, x0, y0, z0, wide0, from);
        mesh.knot(1, x1, y1, z1, wide1, to);
        mesh.sew(s.u0, s.v0, s.u1, s.v1);
    }

    static void line(LiveMesh mesh, float x0, float y0, float z0, float x1, float y1, float z1, float wide, int argb) {
        line(mesh, WHITE, x0, y0, z0, x1, y1, z1, wide, wide, argb, argb);
    }

    /** A picture that faces the viewer. */
    static void disc(LiveMesh mesh, Spot s, float x, float y, float z, float size, int argb) {
        mesh.disc(x, y, z, size, s.u0, s.v0, s.u1, s.v1, argb);
    }

    // ---- what rises: steam and sparks, the same for everyone who looks at the same time

    /** How long a puff of steam rises, in ticks. */
    private static final float PUFF_LIVES = 34;

    /**
     * Steam from a place: 'count' puffs in all, each rising 'high' and drifting apart. 'strength' 0..1 is how thick it is.
     */
    void steam(float x, float y, float z, float time, int count, float strength, float spread, float high) {
        if (strength <= .01f) return;
        float light = .42f + .58f * day;
        for (int i = 0; i < count; i++) {
            float age = time / PUFF_LIVES + i / (float) count, t = age - (float) Math.floor(age);
            int life = (int) Math.floor(age) * 31 + i * 7;
            float a = chance(life) * 6.283f, far = spread * (.25f + .75f * chance(life + 1)) * (.5f + t);
            float alpha = LiveMesh.smooth(0, .14f, t) * LiveMesh.smooth(1, .4f, t) * strength * .9f;
            float up = high * (float) Math.pow(t, .8);
            disc(soft, PUFFS[(int) (chance(life + 2) * PUFFS.length)], x + LiveMesh.cos(a + t) * far, y + up, z + LiveMesh.sin(a + t) * far,
                    .09f + .2f * t + .05f * chance(life + 3), LiveMesh.tint(0xF2F6FA, light, alpha));
        }
    }

    /** How long a spark flies, in ticks. */
    private static final float SPARK_LIVES = 26;

    /** Sparks that float up from a patch of hot metal (half as wide and deep as it is). */
    void sparks(float x, float y, float z, float halfX, float halfZ, float time, int count, float strength, int rgb) {
        if (strength <= .01f) return;
        for (int i = 0; i < count; i++) {
            float age = time / SPARK_LIVES * (.8f + .4f * chance(i * 17)) + i / (float) count, t = age - (float) Math.floor(age);
            int life = (int) Math.floor(age) * 53 + i * 11;
            if (chance(life + 4) > strength) continue;
            float sway = LiveMesh.sin(time * .2f + i * 2) * .03f * t;
            disc(glow, SPARK, x + (chance(life) * 2 - 1) * halfX + sway, y + t * (.16f + .22f * chance(life + 2)), z + (chance(life + 1) * 2 - 1) * halfZ,
                    .034f * (1.1f - t), clear(rgb, LiveMesh.smooth(1, .45f, t)));
        }
    }
}
