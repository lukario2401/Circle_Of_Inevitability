package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import static net.lukario.circleofinevitability.client.fate_spindle.LadiesAtlas.*;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.clamp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.cos;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.lerp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.mix;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.sin;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.smooth;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.tint;

/**
 * The three women of the Eternal Edict who stand behind the bearer of the unsealed Fate Spindle, cloth and hair and hands, built
 * anew every frame: the weaver without eyes, the gatherer without arms, the judge without a head. They are the women of the
 * pathway's Mythical Form (EternalEdictFxHigher), seen from much nearer and never still: taller, thinner, in linen that hangs in
 * folds, drags behind them and comes apart into threads before it reaches the ground.
 *
 * Plain Java, no game classes. One stands at the mesh's current place with her feet at 0, looking along +z, +x to HER LEFT, about
 * 2.6 blocks tall. LadiesPlaces says where; SpindleBearers draws her in the game, tools/model_gen/fate_spindle/ladies_preview.py
 * without it.
 */
final class LadiesFigure {

    /** As Turning.Lady.ordinal() on the server. */
    static final int GATHERER = 0, WEAVER = 1, JUDGE = 2;

    static final int LINEN = 0xF2F0EA, MOONLIT = 0xD8E2EE, RIVER = 0x8FB4D8, NIGHT_BLUE = 0x1A1C26, SHADE = 0x6E7A92, GOLD = 0xE0C070, PALE = 0xEDE9E6;

    /** How one of them stands this frame. */
    static final class Stance {
        /** A smooth clock in ticks. */
        float age;
        /** 0: one of the two behind, grey and thin. 1: she leads, solid and moonlit. In between while she steps forward. */
        float lit;
        /** How much of her there is at all, 0..1 (she comes, she goes, the camera is too near). */
        float seen = 1;
        /** How her cloth and hair hang back because she moves, in her own left / up / ahead (blocks). */
        float dragX, dragY, dragZ;
        /** Her work: this many pieces of this many are done. pulse: 1 at the moment one is done, 0 half a second later. */
        int done, of = 1;
        float pulse;
        /** The round of the turning, 0..5: her halo. */
        float round;
        /** 1 near, down to 0 far away: fewer loose ends. */
        float detail = 1;
        /** How light the world is where she stands, 0..1: what is drawn without the world's light is dimmed by it. */
        float world = 1;

        /** How opaque her cloth is, and the grey the two behind stand in. */
        float body() { return seen * lerp(lit, GHOST, SOLID); }

        /** So many of 'full' for her where she stands: fewer far away and on one who waits, in a few steps, so that nothing trembles as one comes near. */
        int some(int least, int full) { return Math.round(lerp(Math.round(detail * lerp(lit, .67f, 1) * 3) / 3f, least, full)); }

        int linen(float shade) { return mix(mix(0x000000, GREY, shade), mix(SHADOWED, LINEN, shade), lit); }
    }

    /** Opacity of one who waits, and of her who leads. */
    static final float GHOST = .54f, SOLID = .97f;
    /** What linen is on one who waits, and what it falls to in the folds of her who leads. */
    static final int GREY = 0x9AA6BA, SHADOWED = 0x59647E;

    private LadiesFigure() {}

    // =========================
    // Her body under the cloth
    // =========================

    /** Heights of the rings of the gown, from the neck to the ground, and half its width and depth there. */
    private static final float[] HIGH = {2.185f, 2.14f, 2.085f, 2.0f, 1.90f, 1.78f, 1.66f, 1.55f, 1.44f, 1.31f, 1.14f, .94f, .72f, .50f, .30f, .13f, .02f};
    private static final float[] WIDE = {.050f, .085f, .172f, .200f, .192f, .182f, .152f, .132f, .150f, .182f, .210f, .240f, .278f, .326f, .384f, .440f, .480f};
    private static final float[] DEEP = {.050f, .066f, .086f, .104f, .122f, .128f, .104f, .090f, .110f, .142f, .172f, .208f, .254f, .308f, .372f, .438f, .490f};
    /** Middle of the ring, ahead (+) or behind: breast and back, and the hem that trails. */
    private static final float[] AHEAD = {-.010f, -.012f, -.010f, .0f, .012f, .018f, .006f, .0f, -.006f, -.012f, -.012f, -.014f, -.022f, -.040f, -.070f, -.110f, -.150f};
    private static final int GOWN_COLUMNS = 36;
    /** Folds round the skirt. ladies.py paints none: the shading comes from the shape. */
    private static final int FOLDS = 9;

    static final float WAIST = 1.55f, SHOULDER_X = .152f, SHOULDER_Y = 2.012f;
    private static final float CHIN = 2.285f, HEAD = .335f;

    /** Her spine at this height: how far it is bent aside and ahead. Fills out[0], out[1]. */
    private static void spine(int lady, Stance s, float y, float[] out) {
        float up = Math.max(0, y) / 2.2f, sway = sin(s.age * .036f + lady * 2.1f);
        out[0] = (.022f * sway * up + .010f * sin(s.age * .023f + lady) ) + s.dragX * .10f * up;
        out[1] = up * up * lerp(s.lit, .015f, BOW[lady]) + .008f * sin(s.age * .029f + lady * 1.3f) * up + s.dragZ * .06f * up;
    }

    /** How far each bends forward over the bearer's shoulder while she leads (blocks at the neck). */
    private static final float[] BOW = {.10f, .20f, .05f};
    private static final float[] SPINE = new float[2];

    private static float fold(float turn, float k, float phase) {
        float warped = turn + .030f * sin(tau(turn) * 2 + phase) + .018f * sin(tau(turn) * 5 + phase * 2) + .02f * k * sin(tau(turn) + phase);
        float wave = .5f + .5f * cos(tau(warped) * FOLDS);
        return (float) Math.pow(wave, .75);
    }

    /** One height of her gown: where its middle is, half its width and depth to the crests of the folds, how deep they are, how far the hem trails. */
    private static final class Ring {
        float k, kk, x, z, wide, deep, folds, trails, lift;
    }

    private static final Ring RING = new Ring();

    /** The gown at this height into RING: the cloth is made from it, and the hair lies on it. */
    private static Ring ring(int lady, Stance s, float y) {
        Ring o = RING;
        float k = clamp((WAIST + .06f - y) / (WAIST + .06f)), kk = k * k;
        spine(lady, s, y, SPINE);
        o.k = k;
        o.kk = kk;
        // how the hem swings: behind her movement, and by itself
        o.x = SPINE[0] - s.dragX * kk * .9f + .035f * kk * sin(s.age * .05f + lady * 2 - 2.2f * k);
        o.z = SPINE[1] - s.dragZ * kk * .9f + .028f * kk * cos(s.age * .044f + lady - 2.0f * k) + ring(AHEAD, y);
        float breath = .004f * sin(s.age * .07f + lady);
        o.wide = bodyWide(y) + breath * (y > 1.6f && y < 2 ? 1 : 0);
        o.deep = bodyDeep(y) + breath;
        // gathered at the waist, pleated over the breast, deep folds toward the hem
        o.folds = .075f * smooth(1.86f, 1.60f, y) * smooth(1.1f, 1.5f, y) + .045f * smooth(2.1f, 1.95f, y) * smooth(1.5f, 1.7f, y) + .34f * (float) Math.pow(k, 1.15);
        o.trails = .16f * kk * k;
        o.lift = -s.dragY * kk * .4f;
        return o;
    }

    private static void gown(LiveMesh m, int lady, Stance s) {
        int rows = HIGH.length, columns = s.some(GOWN_COLUMNS / 2, GOWN_COLUMNS);
        float alpha = s.body();
        m.grid(rows, columns + 1);
        for (int r = 0; r < rows; r++) {
            float y = HIGH[r];
            Ring o = ring(lady, s, y);
            float k = o.k;
            // it comes apart before the ground; sooner on those who wait
            float gone = smooth(lerp(s.lit, .10f, -.05f), lerp(s.lit, 1.25f, .42f), y);
            for (int c = 0; c <= columns; c++) {
                float turn = c / (float) columns, a = tau(turn);
                float fold = fold(turn, k, lady * 1.7f);
                float out = 1 + o.folds * (fold - .55f) + .035f * k * sin(3 * a - s.age * .055f + 5 * k + lady);
                float back = Math.max(0, cos(a));                                   // 1 straight behind her
                float x = -sin(a) * o.wide * out + o.x;
                float z = -cos(a) * o.deep * out + o.z - o.trails * back;
                float lift = o.kk * (.030f * sin(2 * a + s.age * .05f + lady) + .012f * fold) + o.lift;
                float shade = lerp(clamp(k * 3), .74f + .26f * fold, .40f + .60f * fold) * (1 - .22f * bump(y, 1.55f, .05f)) * (1 - .14f * bump(y, 1.70f, .045f));
                m.point(r, c, x, Math.max(.0f, y + lift), z, GOWN.u(turn), GOWN.v(1 - y / HIGH[0]), tint(s.linen(shade), 1, alpha * gone));
            }
        }
        m.sheet(true, LiveMesh.FRONT);
        if (lady != JUDGE) return;
        // the collar stands open round nothing: low before, high behind, dark inside
        for (int pass = 0; pass < 2; pass++) {
            m.grid(COLLAR.length, 17);
            for (int r = 0; r < COLLAR.length; r++) {
                float q = r / (COLLAR.length - 1f);
                spine(lady, s, 2.18f, SPINE);
                for (int c = 0; c <= 16; c++) {
                    float a = tau(c / 16f), front = .5f - .5f * cos(a), wide = COLLAR[r] - .005f * pass, high = lerp(front, .135f, .045f);
                    float y = 2.150f + high * q + .006f * q * sin(a * 3 + 1);
                    float x = -sin(a) * wide * (1 + .10f * q) + SPINE[0], z = -cos(a) * wide - .014f - .030f * q * (1 - front) + .020f * q * front + SPINE[1];
                    int colour = pass == 0 ? s.linen(.72f + .28f * q) : mix(0x05060A, s.linen(.50f), clamp(q * 1.5f - .55f));
                    m.point(COLLAR.length - 1 - r, c, x, y, z, SLEEVE.u(c / 16f), SLEEVE.v(.3f - q * .2f), tint(colour, 1, alpha));
                }
            }
            m.sheet(true, pass == 0 ? LiveMesh.FRONT : LiveMesh.BACK);
        }
        flat(m, SPINE[0], 2.168f, SPINE[1] - .014f, .062f, BLACK, tint(0xFFFFFF, .25f, alpha));
    }

    private static final float[] COLLAR = {.060f, .063f, .070f, .082f, .098f};

    /** A flat round plate that looks up. */
    private static void flat(LiveMesh m, float x, float y, float z, float wide, Cell cell, int argb) {
        m.grid(2, 9);
        for (int c = 0; c <= 8; c++) {
            float a = tau(c / 8f);
            m.point(0, c, x, y, z, cell.u(.5f), cell.v(.5f), argb);
            m.point(1, c, x - sin(a) * wide, y, z - cos(a) * wide, cell.u(.5f - .5f * sin(a)), cell.v(.5f - .5f * cos(a)), argb);
        }
        m.sheet(true, LiveMesh.FRONT);
    }

    // =========================
    // Head and face
    // =========================

    /** Down the head from the crown to under the chin: half its width, how far it reaches ahead and behind (blocks, for HEAD = 1). */
    private static final float[] DOWN = {0, .04f, .13f, .25f, .37f, .47f, .57f, .67f, .77f, .87f, .95f, 1.0f};
    private static final float[] HEAD_WIDE = {0, .130f, .240f, .300f, .318f, .312f, .300f, .278f, .238f, .180f, .115f, .05f};
    private static final float[] HEAD_AHEAD = {0, .115f, .235f, .315f, .345f, .332f, .330f, .328f, .325f, .312f, .270f, .19f};
    private static final float[] HEAD_BEHIND = {0, .150f, .290f, .370f, .400f, .395f, .365f, .310f, .235f, .150f, .06f, -.05f};
    private static final int FACE_COLUMNS = 20;
    private static final float[] SPOT = new float[3];

    /** From a place on her head (blocks from the pivot in her neck) to her body's own places. Fills SPOT. */
    private static void onHead(int lady, Stance s, float x, float y, float z) {
        spine(lady, s, 2.2f, SPINE);
        float nod = (float) Math.toRadians(lady == WEAVER ? lerp(s.lit, 13, 27) + 2 * sin(s.age * .05f) : lerp(s.lit, 3, 8) + 2.5f * sin(s.age * .031f + 1));
        float tilt = (float) Math.toRadians(lady == WEAVER ? lerp(s.lit, 3, 7) + 1.5f * sin(s.age * .037f) : lerp(s.lit, -9, -13) + 2 * sin(s.age * .027f));
        float yc = y * cos(nod) - z * sin(nod), zc = y * sin(nod) + z * cos(nod);
        SPOT[0] = x * cos(tilt) - yc * sin(tilt) + SPINE[0];
        SPOT[1] = x * sin(tilt) + yc * cos(tilt) + 2.2f;
        SPOT[2] = zc + SPINE[1] - .004f;
    }

    private static final float[] NECK = {.046f, .044f, .046f, .060f}, FINGERS = {.088f, .098f, .092f, .072f};

    private static void head(LiveMesh m, int lady, Stance s) {
        float alpha = s.body();
        int skin = mix(0xA9B2C2, PALE, s.lit);
        // the neck
        m.grid(4, 11);
        for (int r = 0; r < 4; r++) {
            float y = 2.33f - r * .062f, wide = NECK[r];
            for (int c = 0; c <= 10; c++) {
                float a = tau(c / 10f);
                float x = -sin(a) * wide, z = -cos(a) * wide * 1.02f - .012f;
                onHead(lady, s, x, (y - 2.2f), z);
                float rest = clamp((2.27f - y) / .12f);
                spine(lady, s, y, SPINE);
                m.point(r, c, lerp(rest, SPOT[0], x + SPINE[0]), lerp(rest, SPOT[1], y), lerp(rest, SPOT[2], z + SPINE[1]), SKIN.u(c / 10f), SKIN.v(r / 3f), tint(skin, r == 0 ? .74f : .82f + .05f * r, alpha));
            }
        }
        m.sheet(true, LiveMesh.FRONT);
        Cell face = lady == WEAVER ? FACE_WEAVER : FACE_GATHERER;
        int rows = DOWN.length, columns = s.some(10, FACE_COLUMNS);
        m.grid(rows, columns + 1);
        for (int r = 0; r < rows; r++) {
            float v = DOWN[r];
            for (int c = 0; c <= columns; c++) {
                float a = tau(c / (float) columns), ahead = -cos(a), side = -sin(a);
                float reach = ahead > 0 ? HEAD_AHEAD[r] : HEAD_BEHIND[r];
                // the face is flatter than a ball
                float x = side * HEAD_WIDE[r] * (ahead > 0 ? 1 - .06f * ahead * ahead : 1), z = (ahead > 0 ? (float) Math.pow(ahead, .82) : ahead) * reach;
                float middle = Math.max(0, ahead) * (float) Math.exp(-side * side * 42);
                z += middle * .085f * bump(v, .60f, .10f) + middle * .040f * bump(v, .50f, .07f);                                       // the nose
                z += middle * .018f * bump(v, .80f, .04f);                                                                               // the mouth
                float socket = Math.max(0, ahead) * (float) Math.exp(-sq((Math.abs(side) - .42f) / .20f)) * bump(v, .47f, .055f);
                z -= socket * (lady == WEAVER ? .070f : .022f);
                onHead(lady, s, x * HEAD, CHIN - 2.2f + (1 - v) * HEAD, z * HEAD);
                float u = .5f + .5f * side * (ahead > 0 ? .92f : .92f + .08f * -ahead);
                // (behind there is no face: through the hair of one who waits it would be seen)
                m.point(r, c, SPOT[0], SPOT[1], SPOT[2], face.u(u), face.v(ahead > -.2f ? .02f + v * .96f : .02f), tint(skin, ahead > 0 ? 1 - .10f * v : .8f, alpha));
            }
        }
        m.sheet(true, LiveMesh.FRONT);
    }

    private static float bump(float v, float middle, float wide) {
        return (float) Math.exp(-sq((v - middle) / wide) * .5f);
    }

    // =========================
    // Hair
    // =========================

    /** Where the hair begins beside the face (degrees from straight ahead) at each of its rows down the head. */
    private static final float[] HAIR_DOWN = {-.005f, .06f, .15f, .27f, .39f, .51f, .63f, .75f};
    private static final float[] HAIRLINE = {0, 5, 27, 45, 56, 65, 73, 82};
    private static final int HAIR_COLUMNS = 14;

    private static float along(float[] keys, float[] values, float at) {
        if (at <= keys[0]) return values[0];
        for (int i = 1; i < keys.length; i++)
            if (at <= keys[i]) return lerp((at - keys[i - 1]) / (keys[i] - keys[i - 1]), values[i - 1], values[i]);
        return values[values.length - 1];
    }

    private static float bodyWide(float y) { return ring(WIDE, y); }

    private static float bodyDeep(float y) { return ring(DEEP, y); }

    private static float ring(float[] values, float y) {
        if (y >= HIGH[0]) return values[0];
        for (int i = 1; i < HIGH.length; i++)
            if (y >= HIGH[i]) return lerp((y - HIGH[i]) / (HIGH[i - 1] - HIGH[i]), values[i], values[i - 1]);
        return values[HIGH.length - 1];
    }

    private static void hair(LiveMesh m, int lady, Stance s) {
        boolean river = lady == GATHERER;
        Cell cell = river ? HAIR_RIVER : HAIR_NIGHT;
        float alpha = s.body() * (river ? .96f : 1), phase = river ? 2.3f : 0;
        int colour = river ? mix(0x8D9DB4, 0xFFFFFF, s.lit) : mix(0x7A8296, 0xFFFFFF, s.lit);
        // over the head and down the back as one sheet; hers who gathers goes on along the ground
        int onHead = HAIR_DOWN.length, falls = river ? 14 : 11, rows = onHead + falls;
        float end = river ? .05f : .78f;
        int columns = s.some(7, HAIR_COLUMNS);
        m.grid(rows, columns + 1);
        for (int r = 0; r < rows; r++) {
            float q = r < onHead ? 0 : (r - onHead + 1) / (float) falls;                           // 0 at the nape, 1 at the ends
            float down = r / (rows - 1f);
            for (int c = 0; c <= columns; c++) {
                float t = c / (float) columns, side = t * 2 - 1;
                float x, y, z, gone = 1;
                if (r < onHead) {
                    float v = HAIR_DOWN[r], line = HAIRLINE[r] + 1.5f * sin(c * 3.1f + r);
                    float a = (float) Math.toRadians(line + t * (360 - 2 * line));
                    float wide = along(DOWN, HEAD_WIDE, v) * HEAD + .015f + .010f * v, reach = (cos(a) > 0 ? along(DOWN, HEAD_AHEAD, v) : along(DOWN, HEAD_BEHIND, v)) * HEAD + .016f + .010f * v;
                    float strand = .0035f * sin(c * 2.4f + phase);
                    if (r == 0) {                                                             // the parting, a line: both halves begin in it
                        wide = -strand;
                        reach = .055f;
                    }
                    // parted in the middle: it dips where the two halves meet
                    onHead(lady, s, sin(a) * (wide + strand), CHIN - 2.2f + (1 - v) * HEAD + (r == 0 ? .010f - (cos(a) > 0 ? .020f : -.014f) * cos(a) : .006f), cos(a) * (reach + strand));
                    x = SPOT[0];
                    y = SPOT[1];
                    z = SPOT[2];
                } else {
                    y = lerp(river ? Math.min(1, q * 1.34f) : q, 2.30f, end);
                    float run = river ? clamp((q - .745f) / .255f) : 0;                            // what already lies on the ground
                    float open = lerp(q, 1.62f, river ? 1.35f : 1.05f);
                    float hug = smooth(2.32f, 2.10f, y), angle = side * open, away = Math.max(0, cos(angle));
                    // it lies on the crests of the folds, wherever the skirt swings: never in the cloth
                    Ring o = ring(lady, s, y);
                    float crest = 1 + .45f * o.folds + .035f * o.k, gap = (river ? .030f + .055f * q : .026f + .030f * q) + .010f * sin(c * 2.4f + phase) * q;
                    float wide = lerp(hug, .112f, o.wide * crest + gap), deep = lerp(hug, .125f, o.deep * crest + gap + .012f);
                    float wave = (float) Math.pow(q, 1.25) * sin(s.age * .055f - q * 5 + side * 1.6f + phase);
                    x = -sin(angle) * wide + o.x + wave * .045f - s.dragX * q * .30f;
                    z = -cos(angle) * deep + lerp(hug, -.012f + SPINE[1], o.z) - o.trails * away - .030f * q * (1 + wave) - s.dragZ * q * .45f;
                    if (hug > .999f) {                                                        // whatever sways it, it stays outside the cloth
                        float least = .026f + .024f * q, ex = (x - o.x) / (o.wide * crest + least), ez = (z - o.z + o.trails * away) / (o.deep * crest + least), in = (float) Math.sqrt(ex * ex + ez * ez);
                        if (in < 1 && in > .2f) {
                            x = o.x + (x - o.x) / in;
                            z = o.z - o.trails * away + (z - o.z + o.trails * away) / in;
                        }
                    }
                    x *= 1 + run * 1.15f;
                    z -= run * (.95f - .25f * side * side);
                    y += .012f * sin(c * 1.9f) * q + o.lift + (run > 0 ? .05f * (1 - run) + .022f * sin(s.age * .09f - run * 7 + side * 3) + .015f : 0);
                    // it stays above a head turned down
                    onHead(lady, s, 0, .02f, -.10f);
                    float near = clamp(1 - q * 4.2f);
                    x = lerp(near * .8f, x, x + SPOT[0] - o.x * .5f);
                    z = Math.min(z, lerp(near, z, SPOT[2] - .02f * (1 - Math.abs(side))));
                    gone = river ? 1 - .92f * run * run : 1;
                    gone *= lerp(s.lit, smooth(.05f, .95f, y + (river ? .12f : -.15f)), 1);
                }
                float light = .74f + .26f * (.5f + .5f * sin(c * 2.35f + q * 2 + phase));
                m.point(r, c, x, Math.max(.02f, y), z, cell.u(.03f + t * .94f), cell.v(down), tint(colour, light, alpha * gone));
            }
        }
        m.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);
        for (int side = -1; side <= 1; side += 2) lock(m, lady, s, side, cell, colour, alpha, river);
        int loose = Math.round(lerp(s.detail, 2, river ? 9 : 7));
        for (int i = 0; i < loose; i++) looseStrand(m, lady, s, i, loose, cell, colour, alpha * .92f, river);
    }

    /** A lock that falls before the shoulder. */
    private static void lock(LiveMesh m, int lady, Stance s, int side, Cell cell, int colour, float alpha, boolean river) {
        int rows = 12, cols = 6;
        float end = river ? .62f : 1.18f;
        m.grid(rows, cols);
        for (int r = 0; r < rows; r++) {
            float q = r / (rows - 1f);
            float y = lerp(q, 2.50f, end), wave = q * sin(s.age * .06f - q * 4 + side + (river ? 2 : 0));
            // (it grows out from under the rest: were it to fade in, the skin behind it would show through where the hair ought to be)
            float wide = lerp(q, .034f, river ? .060f : .050f) * (q > .85f && !river ? lerp((q - .85f) / .15f, 1, .4f) : 1) * lerp(smooth(0, .2f, q), .3f, 1);
            spine(lady, s, y, SPINE);
            float outX, outZ;
            float over = smooth(2.32f, 2.08f, y);
            onHead(lady, s, side * lerp(smooth(0, .2f, q), .088f, .104f), clamp(y - 2.2f), .052f - .01f * q - .02f * smooth(.2f, 0, q));
            float bodyX = side * (.105f + .025f * smooth(1.6f, 1.2f, y) + (river ? .05f * q : 0)), bodyZ = bodyDeep(y) * (float) Math.sqrt(Math.max(.1, 1 - sq(bodyX / (bodyWide(y) + .02f)))) + ring(AHEAD, y) + .030f + .05f * smooth(1.4f, .6f, y);
            outX = lerp(over, SPOT[0], bodyX + SPINE[0]);
            outZ = lerp(over, SPOT[2], bodyZ + SPINE[1]);
            y = lerp(over, SPOT[1], y);
            for (int c = 0; c < cols; c++) {
                float t = c / (cols - 1f) - .5f;
                float x = outX + t * wide * 2 + wave * .022f - s.dragX * q * .35f;
                float z = outZ + .030f * cos(t * 3) - .018f + wave * .014f - s.dragZ * q * .25f - side * t * .03f;
                float light = .70f + .3f * cos(t * 3.2f);
                m.point(r, c, x, y, z, cell.u(.5f + side * .22f + t * .34f), cell.v(river ? q * .7f : .25f + .75f * q), tint(colour, light, alpha * lerp(s.lit, smooth(.35f, 1.1f, y), 1)));
            }
        }
        m.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);
    }

    /** One thin strand that floats free of the rest: it takes the helmet out of the hair. */
    private static void looseStrand(LiveMesh m, int lady, Stance s, int i, int all, Cell cell, int colour, float alpha, boolean river) {
        int rows = 9;
        float turn = (i + .5f) / all * 2 - 1, own = i * 2.399f, long_ = river ? 1.35f + .3f * sin(own * 3) : .95f + .35f * sin(own * 3);
        m.grid(rows, 2);
        onHead(lady, s, -sin(turn * 1.9f) * .108f, .20f + .10f * cos(own), -cos(turn * 1.9f) * .122f);
        float ox = SPOT[0], oy = SPOT[1], oz = SPOT[2];
        for (int r = 0; r < rows; r++) {
            float q = r / (rows - 1f), wave = sin(s.age * .052f + own - q * 3.6f), out = q * (1.1f - .35f * q);
            float x = ox - sin(turn * 1.35f) * (.24f * out + .05f * q) + wave * .06f * q - s.dragX * q * .95f;
            float z = oz - cos(turn * 1.35f) * (.30f * out + .06f) + cos(s.age * .047f + own - q * 3) * .05f * q - s.dragZ * q * 1.15f;
            float y = oy - long_ * (q * .55f + q * q * .45f) + .03f * wave * q - s.dragY * q * .5f;
            float wide = .019f * (1 - .65f * q) * lerp(smooth(0, .16f, q), .12f, 1);
            float across = own;
            for (int c = 0; c < 2; c++) {
                float d = (c - .5f) * 2 * wide;
                float u = cell.u(.12f + .1f * (i % 7) + c * .09f);
                m.point(r, c, x + cos(across) * d, y, z + sin(across) * d, u, cell.v(.1f + q * .88f), tint(colour, .9f, alpha * (1 - .5f * q) * smooth(-.02f, .12f, q)));
            }
        }
        m.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);
    }

    // =========================
    // Arms and hands
    // =========================

    private static final float UPPER = .375f, LOWER = .365f;
    private static final float[] ELBOW = new float[3], WRIST = new float[3];

    /** Where the elbow is when the wrist is there. side: +1 her left. Fills ELBOW and WRIST (held within reach). */
    private static void reach(float sx, float sy, float sz, float wx, float wy, float wz, float side, float poleDown, float poleBack) {
        float dx = wx - sx, dy = wy - sy, dz = wz - sz, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), most = (UPPER + LOWER) * .985f;
        if (d > most) {
            dx *= most / d;
            dy *= most / d;
            dz *= most / d;
            d = most;
        }
        WRIST[0] = sx + dx;
        WRIST[1] = sy + dy;
        WRIST[2] = sz + dz;
        float a = (UPPER * UPPER - LOWER * LOWER + d * d) / (2 * d), h = (float) Math.sqrt(Math.max(0, UPPER * UPPER - a * a));
        float px = side * .75f, py = -poleDown, pz = -poleBack, dot = (px * dx + py * dy + pz * dz) / (d * d);
        px -= dx * dot;
        py -= dy * dot;
        pz -= dz * dot;
        float p = (float) Math.sqrt(px * px + py * py + pz * pz);
        ELBOW[0] = sx + dx * a / d + px / p * h;
        ELBOW[1] = sy + dy * a / d + py / p * h;
        ELBOW[2] = sz + dz * a / d + pz / p * h;
    }

    /** The rounding of a shoulder, a quarter of a ball in so many rows, and how wide it is. */
    private static final int ROUND = 4;
    private static final float SHOULDER = .069f;

    /** A sleeve from the shoulder to the wrist: narrow above, wide at the hand, where its lower side hangs down. */
    private static void sleeve(LiveMesh m, int lady, Stance s, int side, float bell) {
        spine(lady, s, SHOULDER_Y, SPINE);
        float sx = side * SHOULDER_X + SPINE[0], sy = SHOULDER_Y, sz = SPINE[1], alpha = s.body();
        int rows = 14 + ROUND, cols = s.some(6, 12), inside = rows - 7;
        for (int pass = 0; pass < 2; pass++) {                                              // outside, then its darker inside from the elbow on
            int first = pass == 0 ? 0 : inside;
            float lx = 0, ly = 0, lz = 0;
            m.grid(rows - first, cols + 1);
            for (int r = 0; r < rows; r++) {
                float q = Math.max(0, r - ROUND) / (rows - 1f - ROUND), t = q * 2;
                // along the arm, rounded at the elbow
                float ax, ay, az, bx, by, bz;
                if (t < 1) {
                    ax = lerp(t, sx, ELBOW[0]);
                    ay = lerp(t, sy, ELBOW[1]);
                    az = lerp(t, sz, ELBOW[2]);
                } else {
                    ax = lerp(t - 1, ELBOW[0], WRIST[0]);
                    ay = lerp(t - 1, ELBOW[1], WRIST[1]);
                    az = lerp(t - 1, ELBOW[2], WRIST[2]);
                }
                float bend = smooth(.55f, 1.45f, t);
                bx = lerp(bend, ELBOW[0] - sx, WRIST[0] - ELBOW[0]);
                by = lerp(bend, ELBOW[1] - sy, WRIST[1] - ELBOW[1]);
                bz = lerp(bend, ELBOW[2] - sz, WRIST[2] - ELBOW[2]);
                float round = Math.max(0, 1 - Math.abs(t - 1)) * .06f;
                ax -= (ELBOW[0] - (sx + WRIST[0]) / 2) * round;
                ay -= (ELBOW[1] - (sy + WRIST[1]) / 2) * round;
                az -= (ELBOW[2] - (sz + WRIST[2]) / 2) * round;
                float bl = (float) Math.sqrt(bx * bx + by * by + bz * bz);
                bx /= bl;
                by /= bl;
                bz /= bl;
                // two ways across the arm, carried down it from ring to ring, so that the cloth never winds round it (her arms never point straight ahead at the shoulder)
                if (r == 0) {
                    lx = by;
                    ly = -bx;
                    lz = 0;
                }
                float dot = lx * bx + ly * by + lz * bz;
                lx -= bx * dot;
                ly -= by * dot;
                lz -= bz * dot;
                float ll = Math.max(1.0E-4f, (float) Math.sqrt(lx * lx + ly * ly + lz * lz));
                lx /= ll;
                ly /= ll;
                lz /= ll;
                if (r < first) continue;
                float ux = by * lz - bz * ly, uy = bz * lx - bx * lz, uz = bx * ly - by * lx;
                float open = smooth(1.0f, 2.0f, t), wide = lerp(smooth(0, .6f, t), SHOULDER, .050f) + bell * open * open;
                if (r < ROUND) {                                                            // a round shoulder that lies in the body's own slope: no hole, no edge
                    float over = (float) (Math.PI / 2) * (ROUND - r) / ROUND;
                    ax = sx - bx * SHOULDER * sin(over);
                    ay = sy - by * SHOULDER * sin(over);
                    az = sz - bz * SHOULDER * sin(over);
                    wide = Math.max(.002f, SHOULDER * cos(over));
                }
                if (pass > 0 && r == first) wide = .002f;                                    // the inside ends in the dark, not in the sky behind her
                for (int c = 0; c <= cols; c++) {
                    float a = tau(c / (float) cols), cu = cos(a), sl = sin(a);
                    float low = Math.max(0, -(ly * sl + uy * cu)), hang = low * low * open * open * bell * 2.6f;
                    float crease = 1 + .10f * sin(a * 4 + r * 1.3f + side) * open + .05f * sin(r * 2.1f + a * 2) * (1 - open) * smooth(.1f, .5f, t);
                    float x = ax + (lx * sl + ux * cu) * wide * crease - s.dragX * hang * 1.4f, y = ay + (ly * sl + uy * cu) * wide * crease - hang + .010f * sin(s.age * .06f + a) * open,
                            z = az + (lz * sl + uz * cu) * wide * crease - s.dragZ * hang * 1.4f + .02f * hang * sin(s.age * .05f + side);
                    // (under the arm it is darker)
                    float shade = pass == 0 ? .82f + .18f * (crease - .85f) / .3f - .16f * low * (1 - open) : lerp((r - first) / (rows - 1f - first), .16f, .56f);
                    m.point(r - first, c, x, y, z, SLEEVE.u(c / (float) cols), SLEEVE.v(q), tint(s.linen(clamp(shade)), 1, alpha));
                }
            }
            m.sheet(true, pass == 0 ? LiveMesh.FRONT : LiveMesh.BACK);
        }
    }

    /** What her empty sleeves are, along them: how far out (blocks) and how wide. Bound off with a cord, the end stands open like a cut flower. */
    private static final float[] STUMP = {0, .055f, .090f, .112f, .122f, .134f, .158f}, STUMP_WIDE = {SHOULDER, .064f, .050f, .027f, .021f, .030f, .050f};
    /** The way they point, out and down (and to which side). */
    private static final float STUMP_X = .82f, STUMP_Y = -.55f, STUMP_Z = .16f;

    private static void stump(LiveMesh m, Stance s, int side) {
        spine(GATHERER, s, SHOULDER_Y, SPINE);
        float sx = side * SHOULDER_X + SPINE[0], sy = SHOULDER_Y, sz = SPINE[1], bx = side * STUMP_X, by = STUMP_Y, bz = STUMP_Z, alpha = s.body();
        float lx = by, ly = -bx, ll = (float) Math.sqrt(lx * lx + ly * ly);
        lx /= ll;
        ly /= ll;
        float ux = -bz * ly, uy = bz * lx, uz = bx * ly - by * lx;
        int cols = s.some(7, 14), rows = ROUND + STUMP.length;
        for (int pass = 0; pass < 2; pass++) {
            int first = pass == 0 ? 0 : rows - 3;
            m.grid(rows - first, cols + 1);
            for (int r = first; r < rows; r++) {
                float along, wide;
                if (r < ROUND) {
                    float over = (float) (Math.PI / 2) * (ROUND - r) / ROUND;
                    along = -SHOULDER * sin(over);
                    wide = Math.max(.002f, SHOULDER * cos(over));
                } else {
                    along = STUMP[r - ROUND];
                    wide = STUMP_WIDE[r - ROUND] * (pass == 0 ? 1 : .96f);
                }
                float q = Math.max(0, r - ROUND) / (rows - 1f - ROUND), pleats = smooth(.1f, .5f, q);
                if (pass > 0 && r == first) wide = .002f;
                for (int c = 0; c <= cols; c++) {
                    float a = tau(c / (float) cols), cu = cos(a), sl = sin(a), fold = sin(a * 7 + side);
                    float w = wide * (1 + .13f * pleats * fold), out = along + (r == rows - 1 ? .012f * sin(a * 3 + side + s.age * .04f) : 0);
                    float shade = pass > 0 ? lerp((r - first) / 2f, .12f, .5f) : (.92f + .08f * fold * pleats) * (1 - .42f * bump(q, .60f, .10f)) - .12f * Math.max(0, -(ly * sl + uy * cu)) * (1 - pleats);
                    m.point(r - first, c, sx + bx * out + (lx * sl + ux * cu) * w, sy + by * out + (ly * sl + uy * cu) * w, sz + bz * out + uz * cu * w, SLEEVE.u(c / (float) cols), SLEEVE.v(.05f + .55f * q),
                            tint(s.linen(clamp(shade)), 1, alpha));
                }
            }
            m.sheet(true, pass == 0 ? LiveMesh.FRONT : LiveMesh.BACK);
        }
        // the cord it is bound off with
        m.grid(3, cols + 1);
        for (int r = 0; r < 3; r++) for (int c = 0; c <= cols; c++) {
            float a = tau(c / (float) cols), out = STUMP[3] + .010f * (r - .4f), w = .0285f + (r == 1 ? .005f : 0);
            m.point(r, c, sx + bx * out + (lx * sin(a) + ux * cos(a)) * w, sy + by * out + (ly * sin(a) + uy * cos(a)) * w, sz + bz * out + uz * cos(a) * w, WIRE.u(c * 3 % 14 / 14f), WIRE.v(r / 2f), tint(0xFFFFFF, lerp(s.lit, .7f, 1), alpha));
        }
        m.sheet(true, LiveMesh.FRONT);
    }

    /** A tapering rod through three to five places with an oval section; wide lies along (sx, sy, sz). */
    private static void rod(LiveMesh m, float[] path, float[] wide, float[] thick, float sx, float sy, float sz, int cols, Cell cell, int argb) {
        int rows = wide.length;
        m.grid(rows, cols + 1);
        for (int r = 0; r < rows; r++) {
            int a = Math.max(0, r - 1) * 3, b = Math.min(rows - 1, r + 1) * 3;
            float tx = path[b] - path[a], ty = path[b + 1] - path[a + 1], tz = path[b + 2] - path[a + 2], tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            tx /= tl;
            ty /= tl;
            tz /= tl;
            float dot = sx * tx + sy * ty + sz * tz, wx = sx - tx * dot, wy = sy - ty * dot, wz = sz - tz * dot, wl = (float) Math.sqrt(wx * wx + wy * wy + wz * wz);
            wx /= wl;
            wy /= wl;
            wz /= wl;
            float nx = wy * tz - wz * ty, ny = wz * tx - wx * tz, nz = wx * ty - wy * tx;
            for (int c = 0; c <= cols; c++) {
                float t = tau((c + .5f) / cols), cs = cos(t), sn = sin(t);
                m.point(r, c, path[r * 3] + wx * cs * wide[r] + nx * sn * thick[r], path[r * 3 + 1] + wy * cs * wide[r] + ny * sn * thick[r], path[r * 3 + 2] + wz * cs * wide[r] + nz * sn * thick[r],
                        cell.u(c / (float) cols), cell.v(r / (rows - 1f)), argb);
            }
        }
        m.sheet(true, LiveMesh.FRONT);
    }

    private static final float[] TIPS = new float[5 * 3 * 2];

    /**
     * A long thin hand at WRIST. (ax, ay, az): the way it points; (px, py, pz): the way its palm looks. curl: how far its fingers
     * are bent (0 straight, 1 a fist); spread: how far they stand apart. The tips of its fingers go into TIPS.
     */
    private static void hand(LiveMesh m, Stance s, int side, float ax, float ay, float az, float px, float py, float pz, float curl, float spread) {
        float al = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= al;
        ay /= al;
        az /= al;
        float dot = px * ax + py * ay + pz * az;
        px -= ax * dot;
        py -= ay * dot;
        pz -= az * dot;
        float pl = (float) Math.sqrt(px * px + py * py + pz * pz);
        px /= pl;
        py /= pl;
        pz /= pl;
        // toward the thumb: palm x along, on her left the other way
        float ox = (py * az - pz * ay) * -side, oy = (pz * ax - px * az) * -side, oz = (px * ay - py * ax) * -side;
        float wx = WRIST[0], wy = WRIST[1], wz = WRIST[2];
        int skin = tint(mix(0xA9B2C2, PALE, s.lit), .97f, s.body());
        float back = .04f, palm = .082f;
        rod(m, new float[]{wx - ax * back, wy - ay * back, wz - az * back, wx + ax * .012f, wy + ay * .012f, wz + az * .012f, wx + ax * .052f, wy + ay * .052f, wz + az * .052f, wx + ax * palm, wy + ay * palm, wz + az * palm},
                new float[]{.019f, .021f, .031f, .029f}, new float[]{.015f, .014f, .013f, .010f}, ox, oy, oz, 8, SKIN, skin);
        for (int f = 0; f < 5; f++) {
            boolean thumb = f == 4;
            float off = thumb ? .022f : (1.5f - f) * .0145f, fan = thumb ? .85f : (1.5f - f) * spread * .16f, start = thumb ? .022f : palm - .006f;
            float long_ = thumb ? .078f : FINGERS[f], thick = thumb ? .0088f : .0074f;
            float dx = ax + ox * fan, dy = ay + oy * fan, dz = az + oz * fan, dl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= dl;
            dy /= dl;
            dz /= dl;
            float x = wx + ax * start + ox * off, y = wy + ay * start + oy * off, z = wz + az * start + oz * off;
            float[] path = new float[12];
            float bent = 0;
            for (int j = 0; j < 4; j++) {
                path[j * 3] = x;
                path[j * 3 + 1] = y;
                path[j * 3 + 2] = z;
                bent += (j == 0 ? .55f : .95f) * curl * (thumb ? .5f : 1) * 1.35f + (thumb ? 0 : .06f * sin(s.age * .07f + f + side));
                float piece = long_ * (j == 0 ? .42f : j == 1 ? .33f : .25f), cb = cos(bent), sb = sin(bent);
                x += (dx * cb + px * sb) * piece;
                y += (dy * cb + py * sb) * piece;
                z += (dz * cb + pz * sb) * piece;
            }
            System.arraycopy(path, 9, TIPS, (side > 0 ? 0 : 15) + f * 3, 3);
            rod(m, path, new float[]{thick * 1.1f, thick, thick * .86f, thick * .35f}, new float[]{thick, thick * .95f, thick * .8f, thick * .3f}, ox, oy, oz, s.some(3, 5), SKIN, skin);
        }
    }

    // =========================
    // The weaver
    // =========================

    private static void weaver(LiveMesh solid, LiveMesh soft, LiveMesh glow, Stance s) {
        gown(solid, WEAVER, s);
        head(solid, WEAVER, s);
        hair(solid, WEAVER, s);
        for (int side = 1; side >= -1; side -= 2) {
            spine(WEAVER, s, SHOULDER_Y, SPINE);
            // her hands pass each other before her, up and down, as over a loom
            float beat = s.age * .085f + (side > 0 ? 0 : (float) Math.PI);
            float x = lerp(s.lit, side * .235f, side * (.225f + .045f * sin(beat))), y = lerp(s.lit, 1.30f, 1.80f + .055f * cos(beat)), z = lerp(s.lit, .10f, .47f + .035f * sin(beat));
            reach(side * SHOULDER_X + SPINE[0], SHOULDER_Y, SPINE[1], x + SPINE[0], y, z + SPINE[1], side, lerp(s.lit, .2f, 1.1f), lerp(s.lit, 1, .15f));
            sleeve(solid, WEAVER, s, side, lerp(s.lit, .064f, .050f));
            hand(solid, s, side, lerp(s.lit, side * .12f, -side * .35f), lerp(s.lit, -1, .62f), lerp(s.lit, .18f, .72f),
                    lerp(s.lit, -side, -side * .85f), lerp(s.lit, 0, .1f), lerp(s.lit, .1f, -.35f), lerp(s.lit, .22f, .26f + .10f * sin(beat)), lerp(s.lit, .5f, 1.5f));
        }
        if (s.lit < .02f) return;
        float a = s.seen * smooth(.35f, 1, s.lit), bright = lerp(s.pulse, .82f, 1);
        // threads from finger to finger, crossing; drops run along them
        for (int i = 0; i < 9; i++) {
            int l = i % 5, r = (i * 2 + 1) % 5, n = 9;
            float lx = TIPS[l * 3], ly = TIPS[l * 3 + 1], lz = TIPS[l * 3 + 2], rx = TIPS[15 + r * 3], ry = TIPS[15 + r * 3 + 1], rz = TIPS[15 + r * 3 + 2];
            strand(soft, glow, n, .0105f, tint(mix(MOONLIT, 0xFFFFFF, .5f), bright, a * .95f), a * .12f, (j, q, out) -> {
                float sag = 4 * q * (1 - q);
                out[0] = lerp(q, lx, rx);
                out[1] = lerp(q, ly, ry) - sag * (.012f + .010f * sin(s.age * .11f + j * .8f));
                out[2] = lerp(q, lz, rz) + sag * .018f * sin(s.age * .09f + r);
            });
            float at = (s.age * .014f + i * .37f) % 1;
            LadiesAtlas.disc(soft, lerp(at, lx, rx), lerp(at, ly, ry) - .048f * at * (1 - at), lerp(at, lz, rz), .030f, DROP, tint(0xFFFFFF, 1, a * .9f * smooth(0, .15f, at) * smooth(1, .85f, at)));
        }
        // what is woven: a narrow cloth that grows down from her hands, a hand's breadth for each weave that came true
        float grown = clamp((s.done + 1 - s.pulse) / Math.max(1f, s.of)), long_ = .10f + .62f * grown;
        spine(WEAVER, s, 1.7f, SPINE);
        float top = 1.775f, wide = .118f;
        int rows = 10, warps = 11;
        soft.grid(rows, 9);
        for (int r = 0; r < rows; r++) {
            float q = r / (rows - 1f);
            for (int c = 0; c <= 8; c++) {
                float t = c / 8f;
                soft.point(r, c, SPINE[0] + (t - .5f) * wide * 2, top - q * long_, SPINE[1] + .50f + drape(s, q, t, long_), VEIL.u(t), VEIL.v(q), tint(mix(MOONLIT, 0xFFFFFF, .35f), bright, a * .66f));
            }
        }
        soft.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);
        for (int w = 0; w < warps; w++) {                                                     // its warp hangs on below it and frays
            float t = w / (warps - 1f), more = .10f + .10f * (float) Math.abs(Math.sin(w * 2.7));
            strand(soft, glow, 8, .0075f, tint(MOONLIT, bright, a * .85f), a * .12f, (j, q, out) -> {
                float d = q * (long_ + more) + .02f, k = d / long_;
                out[0] = SPINE[0] + (t - .5f) * wide * 2 + .012f * Math.max(0, k - 1) * sin(s.age * .08f + t * 9) * 3;
                out[1] = top + .02f - d;
                out[2] = SPINE[1] + .502f + drape(s, k, t, long_);
            });
        }
    }

    private static float drape(Stance s, float q, float t, float long_) {
        return .035f * q * sin(s.age * .06f - q * 3 + t * 2.2f) - .05f * q * q - s.dragZ * q * .4f * long_;
    }

    // =========================
    // The gatherer
    // =========================

    private static void gatherer(LiveMesh solid, LiveMesh soft, LiveMesh glow, Stance s) {
        gown(solid, GATHERER, s);
        head(solid, GATHERER, s);
        hair(solid, GATHERER, s);
        for (int side = 1; side >= -1; side -= 2) stump(solid, s, side);                      // her sleeves end at the shoulder, bound off, and that is all
        if (s.lit < .02f) return;
        // where her arms would be the river runs into her: over the ground, up both sides of whoever stands before her, and in
        float a = s.seen * smooth(.25f, 1, s.lit), bright = lerp(s.pulse, .85f, 1);
        int each = Math.round(lerp(s.detail, 3, 6));
        for (int side = 1; side >= -1; side -= 2) {
            float sg = side;
            for (int i = 0; i < each; i++) {
                float own = i * 1.7f + (side > 0 ? 0 : .9f), wide = (i - (each - 1) / 2f) / each;
                int colour = i % 3 == 0 ? mix(RIVER, 0xFFFFFF, .25f) : i % 3 == 1 ? mix(MOONLIT, 0xFFFFFF, .5f) : RIVER;
                strand(soft, glow, 18, i % 3 == 1 ? .012f : .022f, tint(colour, bright, a * .80f), a * .16f, (j, q, out) -> stream(s, sg, wide, own, q, out));
            }
            for (int i = 0; i < 7; i++) {                                                     // drops go up along it, the newest one large and bright
                float at = 1 - (s.age * .011f + i / 7f + (side > 0 ? 0 : .07f)) % 1, own = i * 2.1f;
                stream(s, sg, (i % 3 - 1) * .3f, own, at, SPOT);
                float shown = smooth(0, .08f, at) * smooth(1, .85f, at);
                LadiesAtlas.disc(soft, SPOT[0], SPOT[1], SPOT[2], .052f, DROP, tint(0xFFFFFF, 1, a * shown));
            }
            if (s.pulse > .01f) {
                stream(s, sg, 0, 0, s.pulse, SPOT);
                LadiesAtlas.disc(soft, SPOT[0], SPOT[1], SPOT[2], .11f, DROP, tint(0xFFFFFF, 1, a));
                LadiesAtlas.disc(glow, SPOT[0], SPOT[1], SPOT[2], .34f, MOON, tint(RIVER, 1, a * .6f));
            }
        }
        // one bead on a thread round her neck for each thread she has gathered
        for (int i = 0; i < Math.min(s.done, 12); i++) {
            float t = s.of <= 1 ? 0 : i / (Math.min(s.of, 12) - 1f) * 2 - 1, y = 1.975f - .13f * (1 - t * t);
            spine(GATHERER, s, y, SPINE);
            float born = i == s.done - 1 ? 1 - s.pulse : 1;
            LadiesAtlas.disc(soft, SPINE[0] + t * .115f, y, SPINE[1] + bodyDeep(y) + .042f - .055f * t * t, .040f * born, DROP, tint(0xFFFFFF, 1, a));
        }
    }

    /** The water at her shoulder (q 0) back along itself to the ground before her (q 1). */
    private static void stream(Stance s, float side, float wide, float own, float q, float[] out) {
        spine(GATHERER, s, 2, SPINE);
        float w = wide * smooth(0, .5f, q), ripple = q * (1 - .4f * q);
        // out from the shoulder, round before her, down to the ground
        float a = q * 2.15f;
        float x = SHOULDER_X + STUMP_X * .15f + .66f * (float) Math.sin(Math.min(a, 1.9f)) * (1 - .10f * q) - .10f * q * q, z = 1.12f * (1 - (float) Math.cos(a * .72f)) * .98f;
        float y = SHOULDER_Y + STUMP_Y * .15f - .10f * q - 1.72f * (float) Math.pow(q, 2.1);
        out[0] = SPINE[0] + side * (x + w * .20f) + .045f * ripple * sin(s.age * .06f - q * 7 + own);
        out[1] = Math.max(.05f, y + w * .16f + .050f * ripple * cos(s.age * .055f - q * 6 + own * 1.3f));
        out[2] = SPINE[1] + STUMP_Z * .15f + z + w * .10f + .03f * ripple * sin(s.age * .05f - q * 5 + own * 2);
    }

    // =========================
    // The judge
    // =========================

    /** How long her knife is from the pommel to the point (blocks). */
    static final float KNIFE = 1.18f;
    /** Which way the flat of it looks. */
    private static final float FLAT_X = .50f, FLAT_Z = .87f;

    private static void judge(LiveMesh solid, LiveMesh soft, LiveMesh glow, Stance s) {
        gown(solid, JUDGE, s);
        float t = s.lit * s.lit * (3 - 2 * s.lit), alpha = s.body();
        spine(JUDGE, s, SHOULDER_Y, SPINE);
        float bx = SPINE[0], bz = SPINE[1], breath = .012f * sin(s.age * .045f);
        // waiting she stands like a figure on a tomb, both hands laid on the pommel of a knife that points at the ground; leading she lifts it over the bearer
        float strike = s.pulse * (1 - s.pulse) * 4 * s.lit;                                       // at each judgement it dips and comes back
        float hx = lerp(t, 0, -.30f), hy = lerp(t, 1.665f, 2.56f) + breath - .20f * strike, hz = lerp(t, .235f, .24f) + .12f * strike;
        float lift = (float) Math.sin(Math.PI * clamp(t)) * .16f;
        hz += lift;
        float dx = lerp(t, 0, -.27f), dy = lerp(t, -1, .84f), dz = lerp(t, .02f, .48f) + .9f * lift + strike * .9f, dl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= dl;
        dy /= dl;
        dz /= dl;
        // the knife's grip is in the right hand
        float ox = lerp(t, -.082f, -.018f), oy = lerp(t, .138f, 0), oz = lerp(t, -.030f, -.035f);
        reach(-SHOULDER_X + bx, SHOULDER_Y, bz, hx + bx + ox, hy + oy, hz + bz + oz, -1, lerp(t, .5f, .1f), lerp(t, .1f, .5f));
        float rx = WRIST[0] - bx - ox, ry = WRIST[1] - oy, rz = WRIST[2] - bz - oz;
        sleeve(solid, JUDGE, s, -1, .046f);
        hand(solid, s, -1, lerp(t, .88f, .55f), lerp(t, -.16f, .35f), lerp(t, .34f, .75f), lerp(t, -.1f, .55f), lerp(t, -.95f, -.55f), lerp(t, .10f, .1f), lerp(t, .42f, .92f), lerp(t, .35f, .2f));
        knife(solid, glow, s, rx + bx, ry, rz + bz, dx, dy, dz, alpha);
        // the left hand lies over it, or is held out: no further
        float lx = lerp(t, .080f, .27f), ly = lerp(t, 1.825f, 1.83f) + breath, lz = lerp(t, .215f, .50f);
        reach(SHOULDER_X + bx, SHOULDER_Y, bz, lx + bx, ly, lz + bz, 1, lerp(t, .5f, .9f), .1f);
        sleeve(solid, JUDGE, s, 1, .046f);
        hand(solid, s, 1, lerp(t, -.88f, .10f), lerp(t, -.16f, .90f), lerp(t, .36f, .35f), lerp(t, .1f, -.05f), lerp(t, -.95f, -.25f), lerp(t, .10f, 1), lerp(t, .45f, .10f), lerp(t, .35f, .9f));
        // what goes up from her collar: the threads her head was hung on, cut
        int n = Math.round(lerp(s.detail, 4, 11));
        float a = s.seen * lerp(s.lit, .55f, .95f);
        int cut = mix(mix(MOONLIT, 0xFFFFFF, .4f), 0x8496B8, .55f * s.world * s.world);
        for (int i = 0; i < n; i++) {
            float turn = i * 2.399f, long_ = .30f + .20f * (float) Math.abs(Math.sin(i * 1.9)) + .10f * s.lit;
            strand(soft, glow, 9, .0085f, tint(cut, lerp(s.world, .55f, 1), a), a * .07f * s.lit * (1 - .7f * s.world), (j, q, out) -> {
                float r = .042f + .060f * q + .03f * sin(turn * 3) * q;
                out[0] = bx + sin(turn) * r + .055f * q * sin(s.age * .05f + turn - q * 3.5f) - s.dragX * q * .5f;
                out[1] = 2.20f + long_ * q;
                out[2] = bz - .01f + cos(turn) * r + .05f * q * cos(s.age * .043f + turn * 2 - q * 3) - s.dragZ * q * .5f;
            }, 1);
        }
    }

    /**
     * The silver-black knife: one edge silver, its back black, a thin fuller between them, a guard like a cut thread's two ends. The grip
     * is at (x, y, z), it points along (dx, dy, dz).
     */
    private static void knife(LiveMesh m, LiveMesh glow, Stance s, float x, float y, float z, float dx, float dy, float dz, float alpha) {
        // across the blade, toward the edge: so that its flat looks ahead and a little aside, and shows from before her and from her side
        float ex = dy * FLAT_Z, ey = dz * FLAT_X - dx * FLAT_Z, ez = -dy * FLAT_X;
        float el = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
        ex /= el;
        ey /= el;
        ez /= el;
        float nx = dy * ez - dz * ey, ny = dz * ex - dx * ez, nz = dx * ey - dy * ex;
        float[] at = {-.085f, .105f, .115f, .40f, .72f, .90f, 1.0f, KNIFE - .085f};
        float[] edge = {0, 0, .040f, .043f, .047f, .044f, .032f, .0f}, back = {0, 0, .034f, .033f, .031f, .026f, .015f, 0};
        int rows = at.length - 2;
        for (int side = 1; side >= -1; side -= 2) {
            for (int half = 0; half < 2; half++) {                                            // the silver half, the black half
                m.grid(rows, 2);
                for (int r = 0; r < rows; r++) {
                    float d = at[r + 2], out = half == 0 ? edge[r + 2] : -back[r + 2], ridge = .0085f * (r == rows - 1 ? 0 : 1) * side;
                    boolean leftFirst = side > 0 == (half == 0);
                    for (int c = 0; c < 2; c++) {
                        boolean outer = (c == 1) == leftFirst;
                        float o = outer ? out : 0, up = outer ? 0 : ridge;
                        Cell cell = half == 0 ? SILVER : BLACK;
                        m.point(rows - 1 - r, c, x + dx * d + ex * o + nx * up, y + dy * d + ey * o + ny * up, z + dz * d + ez * o + nz * up,
                                cell.u(outer ? .95f : .05f), cell.v(d % 1), tint(0xFFFFFF, half == 0 ? lerp(s.lit, .8f, 1) : lerp(s.lit, 1.0f, 1), alpha));
                    }
                }
                m.sheet(false, LiveMesh.FRONT);
            }
        }
        int white = tint(0xFFFFFF, lerp(s.lit, .8f, 1), alpha);
        rod(m, new float[]{x - dx * .085f, y - dy * .085f, z - dz * .085f, x, y, z, x + dx * .115f, y + dy * .115f, z + dz * .115f}, new float[]{.0125f, .0145f, .0125f}, new float[]{.010f, .012f, .010f},
                ex, ey, ez, 6, WIRE, white);
        float g = .108f;
        rod(m, new float[]{x + dx * (g + .022f) - ex * .095f, y + dy * (g + .022f) - ey * .095f, z + dz * (g + .022f) - ez * .095f, x + dx * g - ex * .04f, y + dy * g - ey * .04f, z + dz * g - ez * .04f,
                        x + dx * g + ex * .045f, y + dy * g + ey * .045f, z + dz * g + ez * .045f, x + dx * (g + .022f) + ex * .10f, y + dy * (g + .022f) + ey * .10f, z + dz * (g + .022f) + ez * .10f},
                new float[]{.004f, .011f, .011f, .004f}, new float[]{.005f, .012f, .012f, .005f}, dx, dy, dz, 6, SILVER, white);
        rod(m, new float[]{x - dx * .115f, y - dy * .115f, z - dz * .115f, x - dx * .098f, y - dy * .098f, z - dz * .098f, x - dx * .078f, y - dy * .078f, z - dz * .078f}, new float[]{.004f, .017f, .008f},
                new float[]{.004f, .017f, .008f}, ex, ey, ez, 6, SILVER, white);
        if (s.lit < .3f) return;
        // moonlight along the edge, and one glint that runs up it
        float a = s.seen * smooth(.3f, 1, s.lit), run = (s.age * .012f) % 1.6f;
        glow.strand(6);
        for (int i = 0; i < 6; i++) {
            float q = i / 5f, d = lerp(q, .13f, KNIFE - .10f), o = i == 5 ? 0 : .046f;
            glow.knot(i, x + dx * d + ex * o, y + dy * d + ey * o, z + dz * d + ez * o, .030f, tint(MOONLIT, 1, a * (.34f + .5f * s.pulse)));
        }
        sew(glow, SOFT);
        if (run < 1) LadiesAtlas.disc(glow, x + dx * lerp(run, .13f, KNIFE - .1f) + ex * .045f, y + dy * lerp(run, .13f, KNIFE - .1f) + ey * .045f, z + dz * lerp(run, .13f, KNIFE - .1f) + ez * .045f,
                .17f, GLINT, tint(0xFFFFFF, 1, a * sin((float) Math.PI * run)));
        // a judgement done cuts one notch of light into the black back
        for (int i = 0; i < Math.min(s.done, 6); i++) {
            float d = .24f + i * .11f;
            glow.strand(2);
            for (int c = 0; c < 2; c++) glow.knot(c, x + dx * (d + c * .03f) - ex * (.006f + c * .024f), y + dy * (d + c * .03f) - ey * (.006f + c * .024f), z + dz * (d + c * .03f) - ez * (.006f + c * .024f), .012f, tint(0xFFFFFF, 1, a * .9f));
            sew(glow, SOFT);
        }
    }

    // =========================
    // Threads, and the light round her
    // =========================

    @FunctionalInterface
    interface Path {
        /** The place q (0..1) of the way along, point j. */
        void at(int j, float q, float[] out);
    }

    private static final float[] KNOT = new float[3];

    private static void strand(LiveMesh soft, LiveMesh glow, int n, float wide, int argb, float shine, Path path) {
        strand(soft, glow, n, wide, argb, shine, path, 0);
    }

    /** A thread, and the faint light round it. fades: 1 = gone at its far end. */
    private static void strand(LiveMesh soft, LiveMesh glow, int n, float wide, int argb, float shine, Path path, float fades) {
        for (int pass = 0; pass < (shine > .01f ? 2 : 1); pass++) {
            LiveMesh m = pass == 0 ? soft : glow;
            m.strand(n);
            for (int j = 0; j < n; j++) {
                float q = j / (n - 1f), left = 1 - fades * q * q;
                path.at(j, q, KNOT);
                float alpha = pass == 0 ? (argb >>> 24) / 255f * left : shine * left;
                m.knot(j, KNOT[0], KNOT[1], KNOT[2], pass == 0 ? wide * (1 - .4f * fades * q) : wide * 2.2f + .030f, tint(pass == 0 ? argb : MOONLIT, 1, alpha));
            }
            sew(m, pass == 0 ? STRAND : SOFT);
        }
    }

    /** What lights her who leads: a pool on the ground, a pale moon behind her head that gains one more ring of stitches each round. */
    private static void light(LiveMesh soft, LiveMesh glow, int lady, Stance s) {
        float a = s.seen * s.lit * s.lit, day = a * lerp(s.world, 1, .50f);                   // (light on top of daylight only blinds)
        if (a < .01f) return;
        float k = 1 + .05f * s.round, high = 2.45f;
        spine(lady, s, high, SPINE);
        float x = SPINE[0], z = SPINE[1] - .26f;
        LadiesAtlas.behind(glow, SPINE[0], 1.35f, SPINE[1] - .06f, .75f, 3.5f, MOON, tint(0x9FB6D6, 1, day * (.26f + .035f * s.round + .25f * s.pulse)));
        LadiesAtlas.behind(glow, x, high, z + .16f, .45f, 1.5f * k, MOON, tint(MOONLIT, 1, day * (.34f + .05f * s.round + .25f * s.pulse)));
        soft.grid(2, 2);
        glow.grid(2, 2);
        for (int i = 0; i < 4; i++) {                                                         // the pool of light she stands in
            int r = i / 2, c = i % 2;
            glow.point(r, c, (c - .5f) * 2.6f, .03f, (r - .5f) * 2.6f, MOON.u(c), MOON.v(r), tint(0xA9C0DE, 1, day * .34f));
        }
        glow.sheet(false, LiveMesh.FRONT);
        // rings of stitches, each turning the other way
        int rings = 1 + Math.round(s.round);
        for (int i = 0; i < rings; i++) {
            float wide = .335f + .052f * i, born = i == rings - 1 && i > 0 ? clamp(1 - (rings - 1 - s.round)) : 1, turn = s.age * (i % 2 == 0 ? .16f : -.11f) + i * 17;
            int stitches = 15 + i * 3;
            float shine = a * born * lerp(i / 5f, .95f, .60f), dark = .55f * shine * s.world * s.world;
            for (int n = 0; n < stitches; n++) {
                float from = (n * 360f / stitches + turn), length = 360f / stitches * (n % 5 == 0 ? .75f : .52f);
                for (int pass = dark > .03f ? 0 : 1; pass < 2; pass++) {                       // against a bright sky each stitch has a shadow
                soft.strand(3);
                for (int j = 0; j < 3; j++) {
                    float t = (float) Math.toRadians(from + length * j / 2);
                    soft.knot(j, x + cos(t) * wide, high + sin(t) * wide, z + .02f * sin(t * 3 + i), (i == 0 ? .017f : .011f) * (pass == 0 ? 2.2f : 1),
                            pass == 0 ? tint(0x33415F, 1, dark) : tint(n % 5 == 0 && i == 0 ? mix(MOONLIT, GOLD, .55f) : mix(MOONLIT, 0xFFFFFF, .4f), 1, shine));
                }
                sew(soft, pass == 0 ? SOFT : STRAND);
                }
            }
        }
    }

    /** Long threads that have come loose from her and drift behind, slowly, as in water. */
    private static void drifting(LiveMesh soft, int lady, Stance s) {
        int n = Math.round(lerp(s.detail, 2, 7));
        float a = s.seen * lerp(s.lit, .30f, .62f);
        for (int i = 0; i < n; i++) {
            float own = i * 2.399f + lady, from = .35f + 1.6f * ((i * .618f) % 1), side = i % 2 == 0 ? 1 : -1, long_ = .75f + .5f * (float) Math.abs(Math.sin(own * 2));
            spine(lady, s, from, SPINE);
            float x0 = SPINE[0] + side * bodyWide(from) * .95f, z0 = SPINE[1] - bodyDeep(from) * .35f;
            soft.strand(12);
            for (int j = 0; j < 12; j++) {
                float q = j / 11f, wave = sin(s.age * .028f + own - q * 4.4f), up = cos(s.age * .021f + own * 2 - q * 3.7f);
                soft.knot(j, x0 + side * (.42f * q * long_ + .10f * wave * q) - s.dragX * q * 1.6f, Math.max(.04f, from - .10f * q + .16f * up * q - s.dragY * q), z0 - .55f * long_ * q - .10f * q * wave - s.dragZ * q * 1.8f,
                        .0085f * (1 - .4f * q), tint(mix(MOONLIT, 0xFFFFFF, .3f), lerp(s.world, .5f, 1), a * smooth(0, .12f, q) * (1 - q * q)));
            }
            sew(soft, STRAND);
        }
    }

    // =========================
    // All of her
    // =========================

    static void draw(LiveMesh solid, LiveMesh soft, LiveMesh glow, int lady, Stance s) {
        if (s.seen < .01f) return;
        light(soft, glow, lady, s);
        drifting(soft, lady, s);
        switch (lady) {
            case WEAVER -> weaver(solid, soft, glow, s);
            case GATHERER -> gatherer(solid, soft, glow, s);
            case JUDGE -> judge(solid, soft, glow, s);
            default -> {}
        }
    }

    // =========================
    // Numbers
    // =========================

    private static float tau(float turns) { return turns * (float) (Math.PI * 2); }

    private static float sq(float v) { return v * v; }
}
