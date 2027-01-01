package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * The quench: the water, and the glowing blade that stands in it point down and leans as the steam pulls at it. Its foot is the middle of a
 * dial: two fine lines show how far it may lean to either side, and the dot in the small ring over it shows both ways at once (the harder
 * quenches pull it toward the smith and away too). Plain Java, no game classes.
 */
public final class BasinShape {
    private BasinShape() {}

    // ---- the inside of the basin (blocks)

    public static final float X0 = 3 / 16f, X1 = 13 / 16f, Z0 = 3 / 16f, Z1 = 13 / 16f, FLOOR = 4 / 16f;
    /** The water's surface with this much in it (0..3). */
    private static final float EMPTY = 4.5f / 16, FULL = 12.6f / 16;

    // ---- the blade

    private static final float BLADE_LONG = 1.06f, BLADE_WIDE = .5f, CELL_MOST = 1.06f / 12;
    /** This share of it is under water; before the quench it hangs this much higher, and sinks in over the first part of it. */
    private static final float UNDER = .37f, ABOVE = .36f, SINKS = .07f;
    /** How far it is turned at the most it may lean (degrees), and how it trembles near there. */
    public static final float LEAN = 24, TREMBLES_FROM = .6f, TREMBLE = 1.5f;

    // ---- the guides

    private static final float LINE = .009f, LINE_LONG = .80f, RING_UP = .22f, RING_SIZE = .22f;
    private static final int ARC = 8;

    // ---- colours

    private static final int WATER = 0x2E6CC0, WATER_LIGHT = 0xBFE2FF, GUIDE = 0xDDF0FF, GUIDE_NEAR = 0xFF3A2A, GUIDE_GOOD = 0x9DFFB4, INK = 0x0B0D14;
    private static final int TONGS = 0x4A4D56;

    public static final class In {
        /** 0..3, may lie between while it rises or falls. */
        public float water;
        public boolean billet, quenching, drawsWater = true;
        /** 0..1. */
        public float progress;
        /** To the smith's right (+), toward the smith (+). Both together 1: it cracks. */
        public float leanX, leanY;
        /** Does it pull toward the smith and away too? */
        public boolean bothWays;
        /** The shape of the blade, or null: a plain one. */
        public Blade blade;
        /** How hot it is now, and how hot it went in. */
        public float heat, heatBefore = .8f;
        public int metal;
        /** The colour of the spirit in it. */
        public int vein = 0x9FD8FF;
        public float time;
        public float eyeX, eyeY, eyeZ;
    }

    public static float surface(float water) {
        return LiveMesh.lerp(LiveMesh.clamp(water / 3), EMPTY, FULL);
    }

    /**
     * How the blade hangs: turned this far (degrees: toward the smith first, then to their right), its foot at this height, its upper end this far from the foot, its cells this
     * wide, and all of it still lifted this much (blocks). The tongs of the crane go by it too (ForgeStationParts).
     */
    public record Hold(float leanX, float leanY, float foot, float over, float cell, float lifted) {
        /** Where its upper end is: blocks from the middle of the block's floor. */
        public float gripX() { return -over * sin(leanX) * cos(leanY); }
        public float gripY() { return foot + lifted + over * cos(leanX) * cos(leanY); }
        public float gripZ() { return -over * sin(leanY); }

        private static float sin(float degrees) { return (float) Math.sin(Math.toRadians(degrees)); }
        private static float cos(float degrees) { return (float) Math.cos(Math.toRadians(degrees)); }
    }

    public static Hold hold(In in) {
        float sunk = in.quenching ? LiveMesh.smooth(0, SINKS, in.progress) : 1, near = (float) Math.hypot(in.leanX, in.leanY);
        float shake = in.quenching ? LiveMesh.smooth(TREMBLES_FROM, 1, near) * TREMBLE + .12f : 0;
        float leanX = in.leanX * LEAN + LiveMesh.sin(in.time * 2.7f) * shake, leanY = in.leanY * LEAN + LiveMesh.sin(in.time * 3.5f + 2) * shake * .7f;
        Blade blade = in.blade == null ? Blade.PLAIN : in.blade;
        float cell = blade.fit(BLADE_LONG, BLADE_WIDE, CELL_MOST), length = blade.columns * cell;
        return new Hold(leanX, leanY, in.water > .02f ? surface(in.water) : FLOOR + length * UNDER, length * (1 - UNDER), cell, ABOVE * (1 - sunk));
    }

    public static void draw(ForgePen pen, In in) {
        float y = surface(in.water);
        float hot = !in.billet ? 0 : in.quenching ? in.heatBefore * (1 - LiveMesh.smooth(0, .95f, in.progress)) : in.heat;
        if (in.water > .02f && in.drawsWater) water(pen, in, y, hot);
        if (!in.billet) return;

        float sunk = in.quenching ? LiveMesh.smooth(0, SINKS, in.progress) : 1, near = (float) Math.hypot(in.leanX, in.leanY);
        Blade blade = in.blade == null ? Blade.PLAIN : in.blade;
        Hold hold = hold(in);
        float cell = hold.cell, over = hold.over, foot = hold.foot;

        if (in.quenching) guides(pen, in, foot, over, near);

        pen.push().move(.5f, foot + hold.lifted, .5f).turnZ(hold.leanX).turnX(-hold.leanY);
        // the tip down, its flat side to the smith
        pen.push().move(0, over, 0).turnZ(-90).turnX(90);
        float cool = in.quenching ? LiveMesh.clamp(in.progress * 1.05f) : 1;
        float heat = in.quenching ? in.heatBefore : in.heat;
        blade.draw(pen, cell, in.metal, heat, heat, in.quenching ? cool : 0);
        if (in.quenching) blade.vein(pen, cell, in.vein, .10f + .30f * in.progress + .06f * LiveMesh.sin(in.time * .15f), 1);
        pen.pop();
        tongs(pen, over, blade.halfThickness(cell));
        pen.pop();

        float shine = ForgePen.shine(hot);
        if (shine > .02f) {
            int light = ForgePen.hot(0, hot * .95f);
            ForgePen.disc(pen.glow, ForgePen.GLOW, .5f, foot + over * .45f + ABOVE * (1 - sunk), .5f, 1.15f, ForgePen.clear(light, shine * .34f));
        }
        if (in.quenching && sunk > .2f) boil(pen, in, y, shine);
    }

    // ---- the water

    private static void water(ForgePen pen, In in, float y, float hot) {
        float light = .30f + .70f * pen.day, stir = in.quenching ? 1 - in.progress * .7f : .25f, shine = ForgePen.shine(hot);
        LiveMesh m = pen.soft;
        int n = 7;
        m.grid(n, n);
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                float u = c / (n - 1f), v = r / (n - 1f), x = LiveMesh.lerp(u, X1, X0), z = LiveMesh.lerp(v, Z1, Z0), d = (float) Math.hypot(x - .5f, z - .5f);
                float wave = LiveMesh.sin(in.time * .09f + u * 4 - v * 3) * .5f + LiveMesh.sin(in.time * .35f - d * 26) * stir * .8f;
                int colour = LiveMesh.mix(WATER, WATER_LIGHT, .12f + .14f * wave);
                if (shine > 0) colour = LiveMesh.mix(colour, 0xFF9A48, shine * .5f * LiveMesh.smooth(.42f, .04f, d));
                m.point(r, c, x, y + wave * .006f, z, LiveMesh.lerp(u, ForgePen.WATER.u0(), ForgePen.WATER.u1()), LiveMesh.lerp(v, ForgePen.WATER.v0(), ForgePen.WATER.v1()),
                        LiveMesh.tint(colour, Math.max(light, shine * .8f), .74f));
            }
        }
        m.sheet(false, LiveMesh.FRONT);
        if (shine > .02f) ForgePen.plate(pen.glow, ForgePen.GLOW, ForgePen.clear(ForgePen.hot(0, hot * .9f), shine * .6f), X0, Z0, X1, Z1, y + .008f);
    }

    /** Steam, rings on the water and drops where the metal goes in. */
    private static void boil(ForgePen pen, In in, float y, float shine) {
        float strength = LiveMesh.smooth(1, .25f, in.progress) * .8f + .2f * (1 - in.progress);
        for (int i = 0; i < 3; i++) {
            float age = in.time / 22 + i / 3f, t = age - (float) Math.floor(age), r = .05f + .30f * t;
            ForgePen.plate(pen.glow, ForgePen.RING, ForgePen.clear(WATER_LIGHT, strength * .34f * (1 - t)), .5f - r, .5f - r, .5f + r, .5f + r, y + .010f + i * .001f);
        }
        pen.steam(.5f, y + .02f, .5f, in.time, 20, strength, .27f, .72f);
        for (int i = 0; i < 9; i++) {
            float age = in.time / (9 + i % 3) + i / 9f, t = age - (float) Math.floor(age);
            int life = (int) Math.floor(age) * 23 + i * 3;
            float a = ForgePen.chance(life) * 6.283f, far = .05f + .2f * t * ForgePen.chance(life + 1);
            ForgePen.disc(pen.soft, ForgePen.DOT, .5f + LiveMesh.cos(a) * far, y + .02f + (.1f + .14f * ForgePen.chance(life + 2)) * 4 * t * (1 - t), .5f + LiveMesh.sin(a) * far, .022f,
                    LiveMesh.tint(WATER_LIGHT, .4f + .6f * pen.day, strength * .8f));
        }
        pen.sparks(.5f, y + .1f, .5f, .07f, .05f, in.time, 5, shine * .8f, 0xFFB060);
    }

    /** The tongs that hold it. */
    private static void tongs(ForgePen pen, float top, float half) {
        pen.lit(.1f);
        int light = ForgePen.shade(TONGS, 1), dark = ForgePen.shade(TONGS, .72f);
        float t = .018f, h = Math.max(half, .012f);
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (h + t / 2);
            ForgePen.box(pen.solid, -.045f, top - .11f, z - t / 2, .045f, top - .045f, z + t / 2, ForgePen.BAR, light, ForgePen.BAR, dark, true);
            ForgePen.box(pen.solid, -.016f, top - .05f, z - t / 2, .016f, top + .05f, z + t / 2, ForgePen.BAR, light, ForgePen.BAR, dark, true);
        }
        ForgePen.box(pen.solid, -.022f, top + .04f, -h - t, .022f, top + .075f, h + t, ForgePen.BAR, light, ForgePen.BAR, dark, true);
    }

    // ---- how far it may lean

    private static void guides(ForgePen pen, In in, float foot, float over, float near) {
        side(pen, foot, in.leanX);

        // the ring over it: a dot that wanders, the edge is where it cracks. Across is to the right, up and down is away and toward
        float y = foot + over + RING_UP, dx = in.eyeX - .5f, dy = in.eyeY - y, dz = in.eyeZ - .5f, far = (float) Math.sqrt(dx * dx + dz * dz), all = (float) Math.sqrt(far * far + dy * dy);
        if (far < .05f) return;
        float rx = dz / far, rz = -dx / far, ux = -dx * dy / (far * all), uy = far / all, uz = -dz * dy / (far * all);           // the viewer's right and up
        int c = ring(near);
        float size = RING_SIZE * (1 + .08f * LiveMesh.smooth(.7f, 1, near) * LiveMesh.sin(in.time * .9f));
        // the smith's own right is -x, so what they see is mirrored for whoever stands behind the basin
        float across = in.leanX * (rx < 0 ? 1 : -1) * size * .42f, down = in.leanY * (dz < 0 ? 1 : -1) * size * .42f * (in.bothWays ? 1 : .35f);
        float px = .5f + rx * across - ux * down, py = y - uy * down, pz = .5f + rz * across - uz * down;
        ForgePen.disc(pen.soft, ForgePen.RING, .5f, y, .5f, size, ForgePen.clear(c, .85f));
        ForgePen.disc(pen.glow, ForgePen.GLOW, .5f, y, .5f, size * 1.1f, ForgePen.clear(c, .16f));
        ForgePen.disc(pen.glow, ForgePen.GLOW, px, py, pz, .15f, ForgePen.clear(c, .9f));
        pen.lit(1);
        pen.solid.disc(px, py, pz, -.004f, .052f, .052f, ForgePen.DOT.u0(), ForgePen.DOT.v0(), ForgePen.DOT.u1(), ForgePen.DOT.v1(), 0xFF000000 | LiveMesh.mix(c, 0xFFFFFF, .5f));
    }

    private static int ring(float near) {
        return near < .5f ? LiveMesh.mix(GUIDE_GOOD, GUIDE, near * 2) : LiveMesh.mix(GUIDE, GUIDE_NEAR, LiveMesh.smooth(.5f, .9f, near));
    }

    /** The two lines, and a fine arc between their ends that is brightest where the blade points. */
    private static void side(ForgePen pen, float foot, float lean) {
        float edge = (float) Math.toRadians(LEAN);
        for (int s = -1; s <= 1; s += 2) {
            float close = LiveMesh.smooth(.45f, .95f, lean * s), a = edge * s, sx = -(float) Math.sin(a), cy = (float) Math.cos(a), from = .09f, wide = LINE * (1 + close * .9f);
            int c = LiveMesh.mix(GUIDE, GUIDE_NEAR, close);
            float x0 = .5f + sx * from, y0 = foot + cy * from, x1 = .5f + sx * LINE_LONG, y1 = foot + cy * LINE_LONG;
            ForgePen.line(pen.soft, x0, y0, .5f, x1, y1, .5f, wide * 2.2f, ForgePen.clear(INK, .30f));
            ForgePen.line(pen.glow, ForgePen.WHITE, x0, y0, .5f, x1, y1, .5f, wide, wide, ForgePen.clear(c, .25f), ForgePen.clear(c, 1));
            if (close > 0) ForgePen.line(pen.glow, ForgePen.BEAM, x0, y0, .5f, x1, y1, .5f, .05f, .09f, 0, ForgePen.clear(GUIDE_NEAR, close * .8f));
        }
        LiveMesh m = pen.glow;
        m.strand(ARC + 1);
        for (int i = 0; i <= ARC; i++) {
            float at = i * 2f / ARC - 1, a = edge * at, hit = LiveMesh.smooth(.35f, 0, Math.abs(at - lean));
            m.knot(i, .5f - (float) Math.sin(a) * LINE_LONG, foot + (float) Math.cos(a) * LINE_LONG, .5f, LINE * .7f, ForgePen.clear(GUIDE, .22f + .6f * hit));
        }
        m.sew(ForgePen.WHITE.u0(), ForgePen.WHITE.v0(), ForgePen.WHITE.u1(), ForgePen.WHITE.v1());
    }
}
