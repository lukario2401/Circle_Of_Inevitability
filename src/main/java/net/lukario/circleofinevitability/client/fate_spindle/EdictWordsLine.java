package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.client.fate_spindle.LadiesAtlas.*;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.MOONLIT;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.SHADE;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.clamp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.cos;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.lerp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.mix;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.sin;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.smooth;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.tint;

/**
 * One law in the air: its words sewn letter by letter with a silver thread (EdictWordsLetters), first large before whoever hears them,
 * then hanging over the bearer, bent a little round them, loose ends swinging; at the end of its time every letter comes undone
 * and falls as the thread it was. A law that binds everyone is underlined with a second thread. Broken, it is jerked, and red for a moment.
 * It is read against any sky: silver thread with a dark rim by night and under a roof, by day dark thread with a pale one.
 *
 * Plain Java, no game classes: SpindleBearers keeps one for each law and draws it in the game; tools/model_gen/fate_spindle/ladies_preview.py
 * without it.
 */
final class EdictWordsLine {

    /** Rows no wider than this (units of the letters: an x is 10 high), and how far apart they are. */
    private static final float WIDEST = 285, ROW = 20.5f;
    static final int MOST_ROWS = 3;
    /** Ticks to sew it: a few to begin, some for each letter, no more than so many. */
    private static final float BEGINS = 8, EACH = .95f, MOST_SEWING = 58;
    /** It is read for so long before those who hear it, and then glides to its place over the bearer. */
    private static final float READ = 26, GLIDES = 22;
    /** Ticks it takes to come undone, and a jerk of it when it is broken. */
    static final float UNDONE = 34, JERKED = 18;
    private static final int RED = 0xB03A4A, INK = 0x1A1C26, DAY_INK = 0x1C2236, DAY_RIM = 0xF4F8FF;

    /** Before the eyes: blocks away, above the middle of the view, how wide at the most, and how large a letter at the most. */
    static final float NEAR = 3.0f;
    private static final float NEAR_UP = .86f, NEAR_WIDE = 3.7f, NEAR_SIZE = .0150f;
    /** Over the bearer: blocks above their feet, how large, round what radius (blocks) it is bent, grown so much with the distance. */
    private static final float OVER = 3.34f, SIZE = .0220f, BENT = 4.0f, GROWS_FROM = 9, GROWS_MOST = 2.2f;
    /** The bearer, out of their own eyes: hung before them, just over what they see looking straight ahead. */
    private static final float OWN_AHEAD = 3.6f, OWN_UP = 2.52f, OWN_SIZE = .0135f;

    final String words;
    final boolean everyone;
    final int slot;
    final int rows;
    /** Every stroke's points: x y x y, in units, the middle of the line at 0, its lowest row's foot at 0. */
    private final List<float[]> strokes = new ArrayList<>();
    /** For each stroke: which letter, in how long a thread it begins, that letter's middle, its foot. */
    private int[] letterOf;
    private float[] begins, middles, feet;
    private final float length, widest;
    /** Half as wide as each row is. */
    private final float[] halves = new float[MOST_ROWS];
    private final int letters;
    private final float seed;

    /** Ticks since it was spoken; since it began to come undone (-1: it stands); since it was last broken. */
    int age;
    int undone = -1;
    float jerk, jerkO;
    /** 0: silver thread, 1: dark thread (the bright sky is behind it). Never for long in between: grey on grey can't be read. */
    float ink, inkO;
    private static final float DYES = 14;
    /** This viewer hears it spoken (or only sees it stand), and when it leaves them for the bearer. */
    boolean heard;
    float leaves;
    /** Ticks it still stands (SpindleBearers counts them), and how many rows hang under it, gliding there when one of them is gone. */
    int left = Integer.MAX_VALUE;
    float under, underO;
    private boolean hung, dyed;

    EdictWordsLine(String words, boolean everyone, int slot, boolean heard) {
        this.words = words;
        this.everyone = everyone;
        this.slot = slot;
        this.heard = heard;
        seed = words.hashCode() % 1000 * .37f + slot;
        String plain = EdictWordsLetters.plain(words.strip());
        List<String> parts = rows(plain);
        rows = parts.size();
        float at = 0, far = 1;
        int n = 0;
        List<float[]> info = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            String row = parts.get(r);
            float x = -width(row) / 2, foot = (rows - 1 - r) * ROW;
            far = Math.max(far, -x * 2);
            halves[r] = -x;
            for (int i = 0; i < row.length(); i++) {
                EdictWordsLetters.Letter letter = EdictWordsLetters.sewn(row.charAt(i));
                for (float[] stroke : letter.strokes()) {
                    float[] put = new float[stroke.length];
                    for (int j = 0; j < stroke.length; j += 2) {
                        put[j] = stroke[j] + x;
                        put[j + 1] = stroke[j + 1] + foot;
                    }
                    strokes.add(put);
                    info.add(new float[]{n, at, x + letter.width() * .42f, foot});
                    at += length(put) + 2;
                }
                x += letter.width();
                n++;
            }
        }
        length = Math.max(1, at);
        letters = Math.max(1, n);
        widest = far;
        int all = info.size();
        letterOf = new int[all];
        begins = new float[all];
        middles = new float[all];
        feet = new float[all];
        for (int i = 0; i < all; i++) {
            letterOf[i] = (int) info.get(i)[0];
            begins[i] = info.get(i)[1];
            middles[i] = info.get(i)[2];
            feet[i] = info.get(i)[3];
        }
        leaves = sewing() + READ;
    }

    private static float width(String row) {
        float w = 0;
        for (int i = 0; i < row.length(); i++) w += EdictWordsLetters.sewn(row.charAt(i)).width();
        return w;
    }

    /** Its words; one that is wider than a row in pieces. */
    private static List<String> words(String plain) {
        List<String> out = new ArrayList<>();
        for (String word : plain.split(" +")) {
            int from = 0;
            for (int to = 2; to <= word.length(); to++) {
                if (width(word.substring(from, to)) <= WIDEST) continue;
                out.add(word.substring(from, to - 1));
                from = to - 1;
            }
            if (from < word.length()) out.add(word.substring(from));
        }
        return out;
    }

    /** As few rows as it fits in, about equally long; what is too long for all of them ends in dots. */
    private static List<String> rows(String plain) {
        float all = width(plain);
        int want = Math.clamp((int) Math.ceil(all / WIDEST), 1, MOST_ROWS);
        float target = Math.min(WIDEST, all / want * 1.08f + 12);
        List<String> out = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : words(plain)) {
            if (!row.isEmpty() && width(row + " " + word) > (out.size() < want - 1 ? target : WIDEST)) {
                out.add(row.toString());
                row.setLength(0);
                if (out.size() == MOST_ROWS) {
                    out.set(MOST_ROWS - 1, out.get(MOST_ROWS - 1) + "...");
                    return out;
                }
            }
            if (!row.isEmpty()) row.append(' ');
            row.append(word);
        }
        if (!row.isEmpty() || out.isEmpty()) out.add(row.toString());
        return out;
    }

    private static float length(float[] p) {
        float l = 0;
        for (int i = 2; i < p.length; i += 2) l += (float) Math.hypot(p[i] - p[i - 2], p[i + 1] - p[i - 1]);
        return l;
    }

    // =========================
    // Every tick
    // =========================

    private float sewing() { return Math.min(MOST_SEWING, BEGINS + letters * EACH); }

    /** bright: daylight is behind it. False: there is nothing of it left. */
    boolean tick(boolean bright) {
        inkO = ink;
        ink = !dyed ? bright ? 1 : 0 : clamp(ink + (bright ? 1 : -1) / DYES);
        if (!dyed) inkO = ink;                                              // (its age says nothing: it is a tick old or more when this game hears of it)
        dyed = true;
        age++;
        jerkO = jerk;
        jerk = Math.max(0, jerk - 1 / JERKED);
        if (undone >= 0) {
            undone++;
            underO = under;                                                 // nobody counts the rows under it any more: it falls from where it is
        }
        return undone <= UNDONE;
    }

    /** So many rows hang under it now. */
    void hangsOver(int rowsBelow) {
        underO = under;
        under = hung ? under + (rowsBelow - under) * .16f : rowsBelow;
        if (!hung) underO = under;
        hung = true;
    }

    /** It is broken. */
    void jerks() { jerk = jerkO = 1; }

    /** Its time is over: it comes undone. */
    void ends() {
        if (undone < 0) undone = 0;
    }

    /** Half as high as its rows stand (units): its middle over its foot. */
    float high() { return rows * ROW * .5f; }

    /** It is still being read before the eyes of whoever hears it. */
    boolean isRead(float partial) { return heard && age + partial < leaves + GLIDES * .8f; }

    /** Another law is spoken: this one makes room before the eyes. */
    void makesRoom() { leaves = Math.min(leaves, age); }

    /** Someone who comes later, or into sight, finds it hanging. */
    void hangsAlready() {
        age = Math.max(age, 400);
        leaves = 0;
        heard = false;
    }

    // =========================
    // Where it is
    // =========================

    /** Where a line is for this viewer now: its place, the way it looks (yaw, pitch of the viewer), its size and bend, how strong it is. */
    static final class Place {
        double x, y, z;
        float yaw, pitch, size, bent, alpha;
    }

    /**
     * Works it out. The camera: place and yaw, pitch (softened, so that the words lag a little behind the view); the bearer's feet, height and body; own:
     * the viewer is the bearer in their own eyes; below: rows of the laws that hang under this one; room: how much of the way before the eyes is free (1: all
     * of it, less before a wall, and the words come nearer and are smaller, so that they look the same).
     */
    Place place(double cx, double cy, double cz, float yaw, float pitch, double bx, double by, double bz, float tall, boolean own, float below, float room, float partial) {
        Place out = new Place();
        double dx = bx - cx, dz = bz - cz, away = Math.sqrt(dx * dx + dz * dz);
        float grown = own ? 1 : (float) Math.clamp(away / GROWS_FROM, 1, GROWS_MOST);
        float size = (own ? OWN_SIZE : SIZE) * grown, up = (below * ROW + slot * 5) * size;
        double ox, oy, oz;
        if (own) {
            double a = Math.toRadians(yaw);
            ox = cx - Math.sin(a) * OWN_AHEAD;
            oy = cy + OWN_UP + up;
            oz = cz + Math.cos(a) * OWN_AHEAD;
        } else {
            ox = bx;
            oy = by + OVER * (tall / 1.8) + up;
            oz = bz;
        }
        float faces = own ? yaw : away < .3 ? yaw : (float) Math.toDegrees(Math.atan2(-dx, dz));
        float t = age + partial, glide = !heard ? 1 : smooth(leaves, leaves + GLIDES, t);
        out.x = ox;
        out.y = oy;
        out.z = oz;
        out.yaw = faces;
        out.pitch = own ? -20 : 0;
        out.size = size;
        out.bent = own ? 4.5f : BENT * grown;
        out.alpha = own ? .62f : 1;
        if (glide < 1) {
            double a = Math.toRadians(yaw), b = Math.toRadians(pitch), sy = Math.sin(a), co = Math.cos(a), sp = Math.sin(b), cp = Math.cos(b);
            float large = Math.min(NEAR_SIZE, NEAR_WIDE / widest) * room;
            double lift = NEAR_UP * room - (rows - 1) * ROW * large * .5, ahead = NEAR * room;
            // ahead and up of the view
            double nx = cx - sy * cp * ahead - sy * sp * lift, ny = cy - sp * ahead + cp * lift, nz = cz + co * cp * ahead + co * sp * lift;
            // it rises on its way, so it goes over heads and not through them
            double over = Math.sin(Math.PI * glide) * .5;
            out.x = nx + (ox - nx) * glide;
            out.y = ny + (oy - ny) * glide + over;
            out.z = nz + (oz - nz) * glide;
            float turn = (faces - yaw) % 360;
            turn = turn > 180 ? turn - 360 : turn < -180 ? turn + 360 : turn;
            out.yaw = yaw + turn * glide;
            out.pitch = lerp(glide, pitch, out.pitch);
            out.size = lerp(glide, large, size);
            out.bent = lerp(glide, 9, out.bent);
            out.alpha = lerp(glide, 1, out.alpha);
        }
        return out;
    }

    // =========================
    // The thread
    // =========================

    private static final float[] SPOT = new float[3];

    /** Draws it at that place, the camera at cx, cy, cz. detail: 1 near, 0 far; world: how light it is there, 0..1. */
    void draw(LiveMesh soft, LiveMesh glow, Place at, double cx, double cy, double cz, float partial, float detail, float world) {
        if (strokes.isEmpty()) return;
        float t = age + partial, sewn = clamp((t - 2) / sewing()), head = sewn * length;
        float loose = undone < 0 ? 0 : (undone + partial) / UNDONE, red = lerp(partial, jerkO, jerk), k = at.size, turn = at.bent / k;
        // a straight look at it: +x to the viewer's right, +z toward them
        soft.push().move(at.x - cx, at.y - cy, at.z - cz).turnY(180 - at.yaw).turnX(-at.pitch).size(k);
        glow.push().move(at.x - cx, at.y - cy, at.z - cz).turnY(180 - at.yaw).turnX(-at.pitch).size(k);
        int step = detail < .45f ? 2 : 1;
        // never thinner than a pixel or two of the usual screen, or it would flicker
        float thick = Math.max(1, .0021f * (float) Math.sqrt(sq(at.x - cx) + sq(at.y - cy) + sq(at.z - cz)) / k / 1.6f);
        float day = lerp(partial, inkO, ink);
        int thread = mix(mix(mix(MOONLIT, 0xFFFFFF, .55f), DAY_INK, day), RED, red * .92f), rim = mix(mix(INK, DAY_RIM, day), mix(0x3A1018, 0xF6DCDC, day), red);
        for (int pass = 0; pass < 2; pass++) {
            // first the rim of the thread, a hair behind it, so that the words are read against any sky; then the thread
            float wide = (pass == 0 ? 6.4f : lerp(day, 1.85f, 2.15f)) * thick, back = pass == 0 ? -1.0f : 0;
            for (int i = 0; i < strokes.size(); i++) {
                float[] p = strokes.get(i);
                float shown = head - begins[i];
                if (shown <= 0) break;
                float own = letterOf[i] / (float) letters, gone = loose <= 0 ? 0 : clamp((loose - (1 - own) * .42f - .06f * sin(i * 5.1f)) / .52f);
                if (gone >= 1) continue;
                float a = at.alpha * smooth(1, .55f, gone) * (pass == 0 ? lerp(world, .55f, .92f) : 1);
                int n = p.length / 2, points = (n - 1 + step - 1) / step + 1;
                LiveMesh m = soft;
                m.strand(points);
                float run = 0, lx = p[0], ly = p[1];
                for (int j = 0; j < points; j++) {
                    int q = Math.min(n - 1, j * step) * 2;
                    float x = p[q], y = p[q + 1], d = (float) Math.hypot(x - lx, y - ly);
                    if (run + d > shown && d > 0) {                                          // here the needle is
                        float part = Math.max(0, shown - run) / d;
                        x = lx + (x - lx) * part;
                        y = ly + (y - ly) * part;
                    }
                    lx = x;
                    ly = y;
                    run = Math.min(shown, run + d);
                    where(i, x, y, run, gone, red, t, turn);
                    float thin = .82f + .18f * sin(run * .5f + i);
                    m.knot(j, SPOT[0], SPOT[1], SPOT[2] + back, wide * thin, tint(pass == 0 ? rim : thread, 1, a));
                }
                sew(m, pass == 0 ? SOFT : STRAND);
                if (pass == 0) continue;
                // from the end of a letter the thread goes on to the next, thin, on the far side of the air
                boolean last = i + 1 == strokes.size();
                if (!last && letterOf[i + 1] != letterOf[i] && feet[i + 1] == feet[i] && shown > run && gone <= 0 && detail > .3f) {
                    float[] next = strokes.get(i + 1);
                    float ax = p[p.length - 2], ay = p[p.length - 1], bx = next[0], by = next[1], far = Math.abs(bx - ax) + Math.abs(by - ay);
                    m.strand(5);
                    for (int j = 0; j < 5; j++) {
                        float q = j / 4f;
                        where(i, lerp(q, ax, bx), lerp(q, ay, by) - far * .10f * 4 * q * (1 - q), 0, 0, red, t, turn);
                        m.knot(j, SPOT[0], SPOT[1], SPOT[2] - .6f, .75f, tint(mix(SHADE, thread, .45f), 1, a * .55f));
                    }
                    sew(m, SOFT);
                }
                // a loose end hangs from it here and there
                boolean lastOfLetter = last || letterOf[i + 1] != letterOf[i];
                int chance = Math.floorMod((int) (seed * 7) + letterOf[i] * 31, 7);
                if (lastOfLetter && chance < 3 && shown > run && detail > .25f) {
                    float long_ = (7 + 9 * chance) * smooth(0, 40, shown - run) * (1 - gone), ex = p[p.length - 2], ey = p[p.length - 1], ph = i * 1.9f;
                    m.strand(7);
                    for (int j = 0; j < 7; j++) {
                        float q = j / 6f;
                        where(i, ex + (2.2f * sin(t * .055f + ph - q * 2.2f) + 1.4f * sin(ph * 3)) * q * (1 + long_ * .05f), ey - long_ * q, 0, 0, red, t, turn);
                        m.knot(j, SPOT[0], SPOT[1], SPOT[2] + 1.3f * q * cos(t * .05f + ph), 1.05f * (1 - .35f * q), tint(thread, .92f, a * (1 - .55f * q)));
                    }
                    sew(m, STRAND);
                }
            }
        }
        if (everyone) underline(soft, at, head, loose, red, t, turn, thick, day);
        if (red > .02f || t < sewing() + 14 && heard) shine(glow, at, sewn, red, t, turn);
        if (sewn < 1 && sewn > 0) needle(soft, glow, at, head, t, turn);
        soft.pop();
        glow.pop();
    }

    /** A law that binds its writer too: a second thread winds along under every row of it, and turns up in a loop at either end. */
    private void underline(LiveMesh m, Place at, float head, float loose, float red, float t, float turn, float thick, float day) {
        float a = at.alpha * (1 - smooth(.1f, .8f, loose)) * smooth(0, 1, head / length * 1.4f - .4f);
        if (a <= .01f) return;
        for (int r = 0; r < rows; r++) {
            float foot = (rows - 1 - r) * ROW, half = halves[r] + 7;
            int n = Math.clamp((int) (half * 2 / 5), 12, 72);
            for (int pass = 0; pass < 2; pass++) {
                m.strand(n);
                for (int j = 0; j < n; j++) {
                    float q = j / (n - 1f), x = lerp(q, -half, half), end = Math.abs(q * 2 - 1), loop = smooth(1 - 16 / half, 1, end), wave = sin(x * .16f + r * 2);
                    // the last bit of it curls up beside the words
                    where(0, x - Math.signum(x) * 5 * loop * loop, foot - 4.6f + 1.15f * wave + 9 * loop * loop, 0, 0, red, t, turn);
                    m.knot(j, SPOT[0], SPOT[1], SPOT[2] + .8f * cos(x * .16f + r * 2) + (pass == 0 ? -.6f : .2f), (pass == 0 ? 4.6f : 1.35f) * thick,
                            tint(pass == 0 ? mix(INK, DAY_RIM, day) : mix(mix(0x9DBBE0, 0x3B5A8C, day), RED, red), 1, a * smooth(1, .985f, end) * (pass == 0 ? .7f : 1)));
                }
                sew(m, pass == 0 ? SOFT : STRAND);
            }
        }
    }

    /** Light on the words while they are spoken, and red light when they are broken. */
    private void shine(LiveMesh glow, Place at, float sewn, float red, float t, float turn) {
        float spoken = heard ? smooth(sewing() + 14, sewing(), t) * .30f : 0, a = at.alpha * (spoken * (1 - .8f * ink) + red * .60f * (1 - .5f * ink));
        if (a < .01f) return;
        for (int r = 0; r < rows; r++) {
            float foot = (rows - 1 - r) * ROW, from = Float.MAX_VALUE, to = -Float.MAX_VALUE;
            for (int i = 0; i < strokes.size() && begins[i] < sewn * length; i++) {
                if (feet[i] != foot) continue;
                from = Math.min(from, middles[i]);
                to = Math.max(to, middles[i]);
            }
            if (from > to) continue;
            where(0, (from + to) / 2, foot + 6, 0, 0, 0, t, turn);
            glow.disc(SPOT[0], SPOT[1], SPOT[2] - 3, (to - from) * 1.35f + 50, 74, MOON.u0(), MOON.v0(), MOON.u1(), MOON.v1(), tint(mix(0x8FB0DA, RED, red), 1, a));
        }
    }

    /** The point where it is being sewn: a glint, and the thread that is still to come, trailing after it. */
    private void needle(LiveMesh soft, LiveMesh glow, Place at, float head, float t, float turn) {
        int i = 0;
        while (i + 1 < strokes.size() && begins[i + 1] <= head) i++;
        float[] p = strokes.get(i);
        float left = head - begins[i], x = p[0], y = p[1], dx = 1, dy = 0;
        for (int j = 2; j < p.length && left > 0; j += 2) {
            float d = (float) Math.hypot(p[j] - p[j - 2], p[j + 1] - p[j - 1]), part = d == 0 ? 0 : Math.min(1, left / d);
            x = lerp(part, p[j - 2], p[j]);
            y = lerp(part, p[j - 1], p[j + 1]);
            if (d > 0) {
                dx = (p[j] - p[j - 2]) / d;
                dy = (p[j + 1] - p[j - 1]) / d;
            }
            left -= d;
        }
        where(i, x, y, 0, 0, 0, t, turn);
        float nx = SPOT[0], ny = SPOT[1], nz = SPOT[2];
        LadiesAtlas.disc(glow, nx, ny, nz + 1, 17, GLINT, tint(0xFFFFFF, 1, at.alpha));
        soft.strand(2);                                                                     // the needle itself
        soft.knot(0, nx - dx * 2, ny - dy * 2, nz + 1, 1.6f, tint(0xFFFFFF, 1, at.alpha));
        soft.knot(1, nx + dx * 9, ny + dy * 9, nz + 5, .5f, tint(MOONLIT, 1, at.alpha));
        sew(soft, SOFT);
        soft.strand(10);
        for (int j = 0; j < 10; j++) {
            float q = j / 9f;
            soft.knot(j, nx + 52 * q + 5 * sin(t * .3f - q * 4), ny - 26 * q * q + 7 * sin(t * .22f + 1 - q * 5) * q, nz + 16 * q, .95f, tint(mix(MOONLIT, 0xFFFFFF, .3f), 1, at.alpha * .75f * (1 - q)));
        }
        sew(soft, STRAND);
    }

    /**
     * Where a point of a letter is now (units, before the bend is undone into SPOT): it sways; jerked, it jumps; undone, the letter becomes the thread it was
     * sewn with, hanging from where it stood, and slides down. run: how far along its stroke the point is.
     */
    private void where(int i, float x, float y, float run, float gone, float red, float t, float turn) {
        float sway = .55f * sin(t * .05f + x * .035f + seed), z = 1.3f * sin(t * .038f + x * .022f + seed);
        y += sway;
        if (red > 0) {
            x += red * 2.6f * sin(letterOf[i] * 7.3f + t * 1.9f) * red;
            y += red * 3.4f * sin(letterOf[i] * 4.1f + t * 2.3f) * red;
        }
        if (gone > 0) {
            float s = smooth(0, .75f, gone), hang = feet[i] + 13 - run * .95f, hx = middles[i] + 1.7f * sin(run * .22f + i + t * .06f) + 2 * sin(i * 2.3f);
            x = lerp(s, x, hx);
            y = lerp(s, y, hang) - 34 * gone * gone * gone;
            z += 5 * gone * sin(run * .12f + i * 1.7f);
        }
        float a = x / turn, r = turn + z;
        SPOT[0] = sin(a) * r;
        SPOT[1] = y;
        SPOT[2] = cos(a) * r - turn;
    }

    private static double sq(double v) { return v * v; }

}
