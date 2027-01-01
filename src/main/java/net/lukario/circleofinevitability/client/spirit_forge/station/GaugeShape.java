package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * The heat gauge beside the crucible: a frame of tempered steel with the colours of heat in it, a needle for the temperature, the
 * band it has to stay in as a bright bracket, how much is done as a thin line on its right, a lamp on top that fills with red while
 * the metal burns and a flame at its foot for the fuel. It always stands on the right of whoever looks at it, turned to them.
 * Plain Java, no game classes.
 */
public final class GaugeShape {
    private GaugeShape() {}

    // ---- where it stands (blocks)

    /** One pixel of the frame: 64 of them to a block, so the gauge is 1.4 blocks high. */
    private static final float PIXEL = 1 / 64f;
    /** Its foot above the floor; how far beside the middle of the station, and how far toward the viewer (never inside a neighbour). */
    private static final float FOOT = .62f, BESIDE = .66f, BEFORE = .52f;

    // ---- its parts (pixels from the frame's lower left; stations_fx.py paints the frame with the same numbers)

    private static final float WIDE = 28, HIGH = 88;
    private static final float SCALE_LEFT = 10, SCALE_RIGHT = 18, SCALE_FOOT = 16, SCALE_TOP = 72;
    private static final float DONE_LEFT = 22, DONE_RIGHT = 24;
    private static final float LAMP_Y = 80.5f, FLAME_Y = 7.5f, LAMP_SIZE = 8;
    private static final float NEEDLE_LONG = 14, NEEDLE_HIGH = 6.5f, NEEDLE_TIP = 13;

    // ---- colours

    private static final int BAND = 0xFFF4D2, BAND_GOOD = 0x9DFFB4, BAND_BAD = 0xFF6A4A, INK = 0x0A090E;
    /** How bright the colours are outside the band, and where the heat has not got to. */
    private static final float OUTSIDE = .42f;
    private static final int NEEDLE_COLOUR = 0xF2EEE6, NEEDLE_BURNS = 0xFF7A5A;
    private static final int LAMP_OFF = 0x4A2A2C, LAMP_ON = 0xFF2A1E, FLAME_OFF = 0x46434C, FLAME_ON = 0xFFA23A;
    private static final int MARK_ORANGE = 0xFF9A3A, MARK_WHITE = 0xFFFFF4;
    private static final int FRAME_BURNS = 0xFF6A50;

    /** The flame blinks with less fuel than this, in ticks. */
    private static final int FUEL_LOW = 200;

    /** What it shows. Temperatures 0..100, the rest 0..1. */
    public static final class In {
        /** 0 gone, 1 all there. */
        public float shown;
        public float temperature, bandCentre, bandHalf, progress, burn;
        /** False: a billet is only heated again, so there is no band to keep. */
        public boolean smelting;
        /** Ticks the fire still burns. */
        public int fuel;
        /** The colour of the spirit in the ingot. */
        public int vein = 0x9FD8FF;
        public float time;
        /** The eye of whoever looks, in the station's block. */
        public float eyeX, eyeY, eyeZ;
    }

    public static void draw(ForgePen pen, In in) {
        if (in.shown <= .01f) return;
        // the way to the viewer, level
        float dx = in.eyeX - .5f, dz = in.eyeZ - .5f, far = (float) Math.sqrt(dx * dx + dz * dz);
        if (far < .05f) {
            dx = 0;
            dz = -1;
            far = 1;
        }
        dx /= far;
        dz /= far;
        float before = Math.min(BEFORE, far * .4f);
        float x = .5f + dx * before + dz * BESIDE, z = .5f + dz * before - dx * BESIDE;          // the viewer's right is (dz, -dx)
        float burn = in.smelting ? LiveMesh.clamp(in.burn) : 0;
        float shake = burn * burn * .9f + (burn > .02f ? .12f : 0);
        float sx = LiveMesh.sin(in.time * 2.9f) * shake, sy = LiveMesh.sin(in.time * 3.7f + 1) * shake * .6f;
        float grown = LiveMesh.smooth(0, 1, in.shown);

        pen.push().move(x, FOOT, z).turnY((float) Math.toDegrees(Math.atan2(in.eyeX - x, in.eyeZ - z))).size(PIXEL * grown);
        pen.move(-WIDE / 2 + sx, sy, 0);
        frame(pen, in, burn);
        heat(pen, in, burn);
        pen.pop();
    }

    private static void frame(ForgePen pen, In in, float burn) {
        float pulse = .5f + .5f * LiveMesh.sin(in.time * .55f);
        pen.lit(.72f);
        int steel = LiveMesh.mix(0xFFFFFF, FRAME_BURNS, burn * (.65f + .35f * pulse)) | 0xFF000000;
        ForgePen.sign(pen.solid, ForgePen.GAUGE, steel, 0, 0, WIDE, HIGH, 0);
        // its thickness, seen from a little aside
        ForgePen.sign(pen.solid, ForgePen.GAUGE, ForgePen.shade(steel, .34f), .8f, -.8f, WIDE + .8f, HIGH - .8f, -1.4f);

        // the lamp: dark glass that fills from below while the metal burns
        float half = LAMP_SIZE / 2, level = burn <= 0 ? 0 : .12f + .88f * burn, middle = WIDE / 2;
        pen.bright(ForgePen.LAMP, LAMP_OFF, middle - half, LAMP_Y - half, middle + half, LAMP_Y + half, .3f);
        if (level > 0) {
            pen.bright(ForgePen.LAMP.piece(0, 1 - level, 1, 1), LiveMesh.mix(LAMP_ON, 0xFFC0A0, pulse * burn * .5f), middle - half, LAMP_Y - half,
                    middle + half, LAMP_Y - half + LAMP_SIZE * level, .6f);
            float halo = 13 + 17 * burn;
            ForgePen.sign(pen.glow, ForgePen.GLOW, ForgePen.clear(LAMP_ON, in.shown * burn * (.5f + .4f * pulse)), middle - halo, LAMP_Y - halo, middle + halo, LAMP_Y + halo, 1);
        }

        // the flame: it dies down with the last ten seconds of fuel, and blinks then
        float fire = in.fuel <= 0 ? 0 : in.fuel < FUEL_LOW ? .35f + .65f * (.5f + .5f * LiveMesh.sin(in.time * .6f)) : 1;
        float flicker = fire > 0 ? 1 + .08f * LiveMesh.sin(in.time * .7f) + .05f * LiveMesh.sin(in.time * 1.9f) : 1;
        half = LAMP_SIZE / 2 * .9f;
        pen.bright(ForgePen.FLAME, LiveMesh.mix(FLAME_OFF, FLAME_ON, fire), middle - half, FLAME_Y - half, middle + half, FLAME_Y - half + half * 2 * flicker, .3f);
        if (fire > 0) ForgePen.sign(pen.glow, ForgePen.GLOW, ForgePen.clear(FLAME_ON, in.shown * fire * .42f), middle - 10, FLAME_Y - 10, middle + 10, FLAME_Y + 10, 1);
    }

    /** How high this temperature is on the frame, in its pixels. */
    private static float at(float temperature) {
        return SCALE_FOOT + (SCALE_TOP - SCALE_FOOT) * LiveMesh.clamp(temperature / 100);
    }

    /** A piece of the colours of heat, from one height to another, this bright. */
    private static void colours(ForgePen pen, float from, float to, float light) {
        float high = SCALE_TOP - SCALE_FOOT;
        pen.bright(ForgePen.SCALE.piece(0, (SCALE_TOP - to) / high, 1, (SCALE_TOP - from) / high), ForgePen.shade(0xFFFFFF, light),
                SCALE_LEFT, from, SCALE_RIGHT, to, .3f);
    }

    private static void heat(ForgePen pen, In in, float burn) {
        float needle = at(in.temperature), glow = in.shown;
        if (in.smelting) {
            float low = at(in.bandCentre - in.bandHalf), high = at(in.bandCentre + in.bandHalf);
            boolean good = in.temperature >= in.bandCentre - in.bandHalf && in.temperature <= in.bandCentre + in.bandHalf;
            int band = good ? BAND_GOOD : burn > 0 ? BAND_BAD : BAND;
            colours(pen, SCALE_FOOT, low, OUTSIDE);
            colours(pen, low, high, 1);
            colours(pen, high, SCALE_TOP, OUTSIDE);
            ForgePen.sign(pen.glow, ForgePen.WHITE, ForgePen.clear(band, glow * (good ? .22f : .08f)), SCALE_LEFT, low, SCALE_RIGHT, high, .6f);
            bracket(pen, INK, low - .9f, high + .9f, 3.1f, .6f, .9f);
            bracket(pen, band, low, high, 1.5f, .9f, 0);
            if (good) ForgePen.sign(pen.glow, ForgePen.GLOW, ForgePen.clear(band, glow * .22f), SCALE_LEFT - 9, low - 7, SCALE_RIGHT + 9, high + 7, 1);
            // what is done
            float done = LiveMesh.clamp(in.progress), top = SCALE_FOOT + (SCALE_TOP - SCALE_FOOT) * done;
            if (done > 0) {
                pen.bright(ForgePen.WHITE, LiveMesh.mix(in.vein, 0xFFFFFF, .25f), DONE_LEFT, SCALE_FOOT, DONE_RIGHT, top, .3f);
                ForgePen.sign(pen.glow, ForgePen.GLOW, ForgePen.clear(in.vein, glow * .8f), DONE_LEFT - 3, top - 4, DONE_RIGHT + 3, top + 4, 1);
            }
        } else {
            colours(pen, SCALE_FOOT, needle, 1);
            colours(pen, needle, SCALE_TOP, OUTSIDE);
            mark(pen, at(ForgeTuning.ORANGE * ForgeTuning.REHEAT_AT), MARK_ORANGE, glow);
            mark(pen, at(ForgeTuning.WHITE * ForgeTuning.REHEAT_AT), MARK_WHITE, glow);
        }

        // the needle comes in from the left, its point on the colours
        float right = SCALE_RIGHT - 1, left = right - NEEDLE_LONG, foot = needle - NEEDLE_HIGH / 2;
        pen.bright(ForgePen.NEEDLE, LiveMesh.mix(NEEDLE_COLOUR, NEEDLE_BURNS, burn), left, foot, right, foot + NEEDLE_HIGH, 1.3f);
        int hot = ForgePen.hot(0, .3f + in.temperature / 100 * .7f);
        ForgePen.sign(pen.glow, ForgePen.GLOW, ForgePen.clear(hot, glow * .7f), left + NEEDLE_TIP - 6, needle - 6, left + NEEDLE_TIP + 6, needle + 6, 1.6f);
    }

    /** [ ] lying round a piece of the scale: two long sides and the turned in ends. 'more': that much larger all round, for its dark edge. */
    private static void bracket(ForgePen pen, int rgb, float low, float high, float wide, float z, float more) {
        float l = SCALE_LEFT - 1.6f - more, r = SCALE_RIGHT + 1.6f + more, end = 1.5f;
        pen.bright(ForgePen.WHITE, rgb, r - wide, low, r, high, z);
        pen.bright(ForgePen.WHITE, rgb, l, low, l + wide, high, z);
        for (int k = 0; k < 2; k++) {
            float y = k == 0 ? low : high - wide;
            pen.bright(ForgePen.WHITE, rgb, l + wide, y, l + wide + end, y + wide, z);
            pen.bright(ForgePen.WHITE, rgb, r - wide - end, y, r - wide, y + wide, z);
        }
    }

    /** A line across the scale that says: from here on it glows so. */
    private static void mark(ForgePen pen, float y, int rgb, float glow) {
        pen.bright(ForgePen.WHITE, INK, SCALE_LEFT - 1, y - 1.6f, SCALE_RIGHT + 3, y + 1.6f, .6f);
        pen.bright(ForgePen.WHITE, rgb, SCALE_LEFT, y - .7f, SCALE_RIGHT + 2, y + .7f, .9f);
        ForgePen.sign(pen.glow, ForgePen.GLOW, ForgePen.clear(rgb, glow * .6f), SCALE_RIGHT - 3, y - 4.5f, SCALE_RIGHT + 6, y + 4.5f, 1);
    }
}
