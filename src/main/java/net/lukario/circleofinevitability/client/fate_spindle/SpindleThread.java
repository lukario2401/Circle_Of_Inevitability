package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.client.fate_spindle.SpindlePen.Dye;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Face;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Look;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.chance;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.copRadius;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.mix;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.smooth;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.wrap;

/**
 * The Fate Spindle's threads. Every one is a line of points laid out round the axis (angle, distance, height), so it can go from
 * one way of lying to another without ever passing through the spindle:
 *   - Wound: over the cop and back at a slant, each crossing the others. WRAPS stay wound for good; the STRANDS come loose.
 *   - Loose: off the cop from its free end first, out into the air, where slow waves run along them as if under water. Two of
 *     them are drawn off to where nothing is, and thin out there. Loose thread shines by itself; the light runs down it as it
 *     leaves the cop.
 *   - Strung (while a fate is played): straight from the collar to the pins of the whorl, trembling.
 *   - The leader: the one that is wound up the shaft and goes on into the stitches of the eye. It is the first to tear.
 * What the women do to them: under the Gatherer drops of the river run down the threads and off the point; the Weaver's
 * grow into a small cloth on the outer side, over and under; under the Judge one thread is black with a red edge and hangs
 * straight down.
 * Plain Java, no game classes. Units, axes and the texture as SpindleShape says.
 */
final class SpindleThread {

    // the dyes (SpindlePen.Dye): cords 24 wide, three sides; the dim one is only ever wound: one side; see ZONES in spindle.py
    static final int SILVER = 0, WHITE = 1, DIM = 2, SHINE = 3, RIVER = 4, NIGHT = 5, FADE = 6, PULSE = 10;
    /** By the numbers above; FADE and PULSE go on for 4 and 3 steps, from strong to faint. */
    static final Dye[] DYES = {
            new Dye(0, 192, 8, false), new Dye(24, 192, 8, false), new Dye(48, 192, 8, false), new Dye(72, 192, 8, true),
            new Dye(96, 192, 8, true), new Dye(120, 192, 8, false),
            new Dye(168, 192, 0, true), new Dye(176, 192, 0, true), new Dye(184, 192, 0, true), new Dye(192, 192, 0, true),
            new Dye(200, 192, 0, true), new Dye(208, 192, 0, true), new Dye(216, 192, 0, true)};
    /** Ribbons of threads: wound (nothing between the threads), loose (a film of light between them), loose and wet. */
    private static final Dye[] BANDS = {new Dye(200, 144, 0, false), new Dye(136, 144, 0, true), new Dye(168, 144, 0, true)};
    static final QuadMesh.Rect DROP = QuadMesh.rect(48, 144, 24, 16);

    /** Points of a thread; far off every second one is left out. */
    private static final int LONG = 45;
    /** How many times a wound thread goes round while it goes down the cop and up again. */
    private static final float TURNS = 1.5f;
    /** The threads that stay wound, and half their width. */
    private static final int WRAPS = 13;
    private static final float WRAP_WIDE = .10f;
    /** Where the cop's outermost turns lie. */
    private static final float WOUND_FROM = 1.46f, WOUND_TO = 6.04f;
    /** The hand that holds it is behind the shaft, down to this height: what floats round there goes under it (else it runs into the arm). */
    private static final float UNDER_FIST = 1.9f;
    /** The first pin that holds strings (degrees; there are four, round the front), and how far apart the strings on one pin are tied. */
    private static final float STRUNG_FROM = 180, STRUNG_APART = 7;
    /** The part of a strand (0..1) that never leaves the cop. */
    private static final float BASE = .15f;

    /** How a strand that can come loose lies in the air. */
    private record Strand(int kind, float leaves, int way, float turns, float out, float ends, float wide, float phase) {}

    /** A ribbon of threads that goes round the spindle; a thread or a ribbon that streams off to one side; one that is drawn off for good. */
    private static final int ROUND = 0, STREAM = 1, OFF = 2, RIBBON = 4;

    /**
     * leaves: the angle at which it leaves the cop; way: which way it was wound; turns: how far it still goes round once loose;
     * out and ends: how far from the axis and at what height its end floats. All that streams goes to the outer side, as if there
     * were a current there. None ends behind the shaft above the cop: the hand is there.
     */
    private static final Strand[] STRANDS = {
            new Strand(ROUND | RIBBON, 20, 1, .92f, 3.5f, -1.7f, .50f, 0),
            new Strand(ROUND | RIBBON, -30, -1, 1.30f, 4.2f, 9.2f, .42f, 2.1f),
            new Strand(STREAM | RIBBON, 110, 1, .24f, 7.0f, -1.0f, .62f, 4.2f),
            new Strand(STREAM, 85, 1, .33f, 8.0f, -3.6f, .062f, 4.6f),
            new Strand(STREAM, -70, -1, .40f, 6.6f, 2.2f, .058f, 3.5f),
            new Strand(OFF, 135, 1, .16f, 13.0f, -2.2f, .070f, 4.0f),
            new Strand(OFF, -95, -1, .26f, 10.5f, 8.6f, .066f, 5.4f),
            new Strand(ROUND, -120, 1, .36f, 3.6f, -2.6f, .060f, 1.1f),
            new Strand(ROUND, -120, -1, .62f, 3.4f, 10.2f, .066f, .6f),  // the Judge's
    };
    private static final int JUDGES = 8;

    private SpindleThread() {}

    static void threads(SpindlePen pen) {
        Look look = pen.look;
        Still still = Still.of(look, pen.fine);
        if (still != null) {
            still.draw(pen);
            if (still.whole) return;
        } else {
            SpindleShape.core(pen);
            for (int i = 0; i < WRAPS; i++) wrapped(pen, i);
        }
        for (int i = 0; i < STRANDS.length; i++) strand(pen, i);
        leader(pen);
        if (look.weave() > .02f) cloth(pen, smooth(0, 1, look.weave()) * Math.min(1, look.loose() * 1.4f));
        if (look.gather() > .02f && look.loose() > .2f) falling(pen, look.gather());
    }

    // ---- wound

    /** The angle of a wound thread that starts at 'start', t (0..1) of the way along it. */
    private static float woundAngle(float start, int way, float t) {
        return start + way * 360 * TURNS * t;
    }

    /** Its height: down the cop and up again, turning back softly at both ends. */
    private static float woundHeight(float shift, float t) {
        float s = wrap(t + shift, 1) * 2, tri = s < 1 ? s : 2 - s;
        return mix(WOUND_FROM, WOUND_TO, mix(tri, smooth(0, 1, tri), .3f));
    }

    /** How far off the cop's body it lies: threads that slant one way lie over those that slant the other, and each a hair over the last. */
    private static float woundLift(int n, int way, float shift, float t) {
        if (n >= WRAPS) return .002f * (n - WRAPS);              // what comes loose lies under what stays
        return .03f + .0022f * n + (wrap(t + shift, 1) < .5f == way > 0 ? .055f : 0);
    }

    /** How much wider the cop grows for each pixel down, here. */
    private static float copSlope(float y, float fat) {
        return (copRadius(y + .15f, fat) - copRadius(y - .15f, fat)) / .3f;
    }

    private static final int[] WRAP_DYES = {SILVER, WHITE, SILVER, DIM, SILVER, WHITE, WHITE, SILVER, DIM, SILVER, WHITE, SILVER, DIM};

    private static void wrapped(SpindlePen pen, int n) {
        int step = pen.fine ? 1 : 2, points = (LONG - 1) / step + 1;
        float fat = SpindleShape.fat(pen.look), start = 360f * n / WRAPS + 8 * (chance(n) - .5f);
        for (int i = 0; i < points; i++) {
            float t = i * step / (LONG - 1f), y = woundHeight(0, t);
            pen.point(i, woundAngle(start, 1, t) + 2.5f * (float) Math.sin(t * 17 + n), copRadius(y, fat) + woundLift(n, 1, 0, t), y);
            pen.wide[i] = WRAP_WIDE * (.8f + .3f * chance(n + 40));
            pen.slope[i] = copSlope(y, fat);
            pen.dye[i] = WRAP_DYES[n];
        }
        tremble(pen, points, n);
        pen.strip(points, DYES, 9 * n);
        // now and then a glint runs along it
        if (pen.fine && n % 2 == 0) pulse(pen, points, new Run(.010f, chance(n + 60), 1.3f, .15f, 2.4f, pen.look.play() > .3f ? 0 : 1), true);
    }

    /** While it is played even the wound threads shiver. */
    private static void tremble(SpindlePen pen, int points, int n) {
        float play = pen.look.play();
        if (play < .02f) return;
        for (int i = 0; i < points; i++) {
            float by = 1 + play * .018f * (1 + (float) Math.sin(pen.age * 2.3f + i * 1.9f + n));
            pen.line[i][0] *= by;
            pen.line[i][2] *= by;
        }
    }

    /**
     * How a bright spot runs along a thread: how fast (of the thread, for a pixel of Look.run), where it began, how long it is under
     * way (1: the thread's length), how far before the thread's beginning it starts, how many points long it is each way, and how faint.
     */
    private record Run(float speed, float began, float round, float before, float half, int faint) {
        /** Which point it has come to. */
        float at(float run, int points) {
            return (wrap(run * speed + began, round) - before) * (points - 1);
        }

        int from(float middle) {
            return Math.max(0, (int) Math.ceil(middle - half - 1));
        }

        int to(float middle, int points) {
            return Math.min(points - 1, (int) Math.floor(middle + half + 1));
        }

        /** How strong it is on the piece after point 'i' (0 strong .. 2 faint), or -1: not there. */
        int strength(int i, float middle) {
            float far = Math.abs(i + .5f - middle) / half;
            return far >= 1 ? -1 : Math.min(2, (int) (far * 3) + faint);
        }
    }

    /** A bright spot on the line that lies in the pen. */
    private static void pulse(SpindlePen pen, int points, Run run, boolean wound) {
        float middle = run.at(pen.look.run(), points);
        int from = run.from(middle), to = run.to(middle, points);
        if (!pen.keeps() && to - from < 1) return;
        for (int i = 0; i < points; i++) {
            int strength = i < from || i >= to ? -1 : run.strength(i, middle);
            pen.dye[i] = strength < 0 ? -1 : PULSE + strength;
            if (wound) {
                pen.line[i][0] *= 1.012f;
                pen.line[i][2] *= 1.012f;
            } else pen.wide[i] = pen.wide[i] * 1.15f + .012f;
        }
        if (pen.keeps()) pen.glints.add(Glint.along(pen, points, run));
        else if (wound) pen.strip(points, DYES, 0);
        else pen.cord(points, DYES, 0);
    }

    /** A spot that runs along a thread which lies still: every piece of it in every strength, built once. */
    record Glint(Run run, Face[][] pieces) {
        static Glint along(SpindlePen pen, int points, Run run) {
            Face[][] pieces = new Face[3][];
            for (int strength = 0; strength < 3; strength++) {
                for (int i = 0; i < points; i++) pen.dye[i] = PULSE + strength;
                pieces[strength] = pen.apart(() -> pen.strip(points, DYES, 0));
            }
            return new Glint(run, pieces);
        }

        void draw(SpindlePen pen) {
            int points = pieces[0].length + 1;
            float middle = run.at(pen.look.run(), points);
            for (int i = run.from(middle); i < run.to(middle, points); i++) {
                int strength = run.strength(i, middle);
                if (strength >= 0) pieces[strength][i].draw(pen, pen.glow);
            }
        }
    }

    /**
     * All thread that lies still, built once: most of the time that is most of the spindle, and laying a thread out point by point
     * is dear. WOUND is every thread of a sealed spindle, LEFT what stays on the cop once the rest is in the air. While thread comes
     * loose or is wound on, and while it is played, every thread is laid out anew each frame.
     */
    private static final class Still {
        private static final Still[] WOUND = {new Still(Look.SEALED, true, false), new Still(Look.SEALED, true, true)};
        private static final Still[] LEFT = {new Still(new Look(1, 1, 0, 0, 0, 0, 0, 0, 0, 0), false, false), new Still(new Look(1, 1, 0, 0, 0, 0, 0, 0, 0, 0), false, true)};

        private final Face[] faces;
        private final Glint[] glints;
        /** These are all the threads there are. */
        final boolean whole;

        private Still(Look look, boolean whole, boolean fine) {
            List<Face> all = new ArrayList<>();
            SpindlePen pen = SpindlePen.keeping(all, look, fine);
            SpindleShape.core(pen);
            for (int i = 0; i < WRAPS; i++) wrapped(pen, i);
            if (whole) {
                for (int i = 0; i < STRANDS.length; i++) strand(pen, i);
                leader(pen);
            }
            this.faces = all.toArray(new Face[0]);
            this.glints = pen.glints.toArray(new Glint[0]);
            this.whole = whole;
        }

        /** What lies still in this look, or null when nothing does. */
        static Still of(Look look, boolean fine) {
            if (look.play() > 0) return null;
            if (look.loose() == 0 && look.open() < .10f) return WOUND[fine ? 1 : 0];
            return look.loose() > .996f && look.loose() < 1.004f ? LEFT[fine ? 1 : 0] : null;
        }

        void draw(SpindlePen pen) {
            for (Face face : faces) face.draw(pen);
            for (Glint glint : glints) glint.draw(pen);
        }
    }

    // ---- loose

    /**
     * A thread that can come loose. 'off' (0..1) of it has left the cop, from its free end on; the rest is still wound. So the
     * place where it leaves the cop goes round and round while it unwinds, and winding it on is the same backwards.
     */
    private static void strand(SpindlePen pen, int n) {
        Strand s = STRANDS[n];
        Look look = pen.look;
        int step = pen.fine ? 1 : 2, points = (LONG - 1) / step + 1;
        float fat = SpindleShape.fat(look), age = pen.age, shift = .05f + .3f * chance(n + 80);
        float order = n / (float) STRANDS.length, off = Math.max(0, Math.min(1, look.loose() * 1.35f - .35f * order));
        float start = s.leaves - s.way * 360 * TURNS * BASE;
        float judged = n == JUDGES ? smooth(0, 1, look.judge()) : 0, wet = look.gather(), play = smooth(0, 1, look.play());
        boolean ribbon = (s.kind & RIBBON) != 0, stream = (s.kind & STREAM) != 0, gone = (s.kind & OFF) != 0, taut = play > .5f;
        // what streams on the outer side is what the Weaver weaves with; under the Judge every thread hangs stiller
        float woven = stream && n != 3 ? smooth(0, 1, look.weave()) : 0, calm = (1 - .8f * judged) * (1 - .45f * look.judge()) * off;
        float[] twist = pen.twist;

        // the string it becomes: from the collar to one of the whorl's pins, two or three to a pin, none of them on the hand's side
        float pin = 360f / SpindleShape.PINS, string = wrap(look.spun() + pin / 2, pin) + STRUNG_FROM + pin * (n % 4) + STRUNG_APART * (n / 4 - 1);
        string += 360 * Math.round((woundAngle(start, s.way, .5f) - string) / 360);     // the nearest turn, so that it doesn't race round

        if (ribbon && off < .02f && play < .02f) return;            // wound, it is under everything else
        float leaves = off < .02f ? 2 : 1 - off * (1 - BASE), from = woundAngle(start, s.way, leaves), by = woundHeight(shift, leaves);
        float base = copRadius(by, fat), size = (float) Math.pow(off, .6), out = base + (s.out - base) * size, ends = mix(by, s.ends, size);
        for (int i = 0; i < points; i++) {
            float t = i * step / (LONG - 1f), wy = woundHeight(shift, t), y = wy;
            float a = woundAngle(start, s.way, t), r = copRadius(wy, fat) + woundLift(WRAPS + n, s.way, shift, t);
            boolean loose = t > leaves;
            float u = loose ? (t - leaves) / (1 - leaves) : 0;
            if (loose) {
                // at first it still goes the way it was wound, so that it leaves the cop without a kink
                float still = 1 - smooth(0, .24f, u), wave = calm * (float) Math.pow(u, .75), la = from + (a - from) * still, ly = (y - by) * still, lr;
                if (gone || stream) {
                    // out on the current: a long wave runs along it, wider the further out
                    la += s.way * 360 * s.turns * off * (float) Math.pow(u, gone ? .55f : .7f)
                            + wave * (stream ? 11 : 6) * (float) Math.sin(age * .036f + s.phase - u * 5.6f);
                    lr = mix(base, out, (float) Math.pow(u, gone ? 1.2f : 1.05f)) + wave * .30f * (float) Math.sin(age * .029f + s.phase * 2 - u * 6.5f);
                    ly += mix(by, ends, smooth(-.35f, 1.1f, u) * 1.08f - .08f) + wave * (.85f * (float) Math.sin(age * .041f + s.phase - u * 6.8f)
                            + .24f * (float) Math.sin(age * .071f + s.phase - u * 13));
                } else {
                    la += s.way * 360 * s.turns * off * u + wave * 12 * (float) Math.sin(age * .031f + s.phase - u * 5.2f);
                    lr = mix(base, out, smooth(0, .55f, u)) + wave * .40f * (float) Math.sin(age * .044f + s.phase * 3 - u * 7.3f);
                    ly += mix(by, ends, (float) Math.pow(u, 1.2f)) + wave * .60f * (float) Math.sin(age * .038f + s.phase - u * 7.4f);
                }
                if (judged > 0) {                               // one turn round, then a plumb line past the iron
                    float fall = smooth(.34f, .56f, u);
                    la = mix(la, from + s.way * 250 * Math.min(.56f, u) / .56f, judged);
                    lr = mix(lr, mix(base, 3.2f, smooth(0, .40f, u)), judged);
                    ly = mix(ly, mix(by + 1.2f * u, mix(3.4f, 14.6f, (u - .34f) / .66f), fall), judged);
                }
                if (ly < UNDER_FIST) ly = mix(ly, UNDER_FIST + .12f * (ly - UNDER_FIST), smooth(.10f, .60f, (float) Math.sin(Math.toRadians(la))));
                a = la;
                r = lr;
                y = ly;
            }
            if (play > 0) {
                float sr = mix(.80f, SpindleShape.WHORL_RADIUS + .12f, t), sy = mix(-2.55f, SpindleShape.WHORL_Y, t);
                float beat = .055f * play * (float) Math.sin(Math.PI * t) * (float) Math.sin(age * 2.6f + n * 1.9f);
                a = mix(a, string, play) + (float) Math.toDegrees(beat / Math.max(.8f, sr));
                r = mix(r, sr, play);
                y = mix(y, sy, play);
            }
            pen.point(i, a, r, y);
            pen.slope[i] = copSlope(wy, fat);
            boolean shines = loose && u > .02f || taut;
            if (ribbon && !taut) {
                // it opens where it is free and closes to a point at its end
                float open = loose ? mix(.55f, 1, smooth(0, .3f, u) * off) * (1 - .85f * smooth(.62f, 1, u)) : .55f;
                pen.wide[i] = s.wide * open * (1 - .6f * play) * (loose ? 1 - woven * smooth(0, .2f, u) : 1);
                pen.dye[i] = woven > .98f && loose ? -1 : shines ? wet > .5f && t < wet * 1.1f ? 2 : 1 : 0;
                twist[i] = !loose ? 0 : off * (stream ? 55 * u + 38 * (float) Math.sin(age * .025f + u * 5.5f + s.phase) * smooth(0, .3f, u)
                        : s.way * 120 * u + 34 * (float) Math.sin(age * .027f + u * 5 + s.phase) * smooth(0, .3f, u));
                continue;
            }
            float thin = gone ? .85f * smooth(.3f, 1, u) : .65f * smooth(.5f, 1, u), wide = mix(s.wide, .12f, judged);
            pen.wide[i] = mix(loose ? mix(WRAP_WIDE * .8f, wide * (1 - thin), smooth(0, .12f, u)) * (1 - woven) : WRAP_WIDE * .9f, .045f, play);
            if (judged > 0 && loose && t < judged * 1.02f && !taut) pen.dye[i] = NIGHT;
            else if (!shines) pen.dye[i] = n % 3 == 0 ? WHITE : SILVER;
            else if (woven > .98f && !taut) pen.dye[i] = -1;
            else if (gone && !taut && u > .5f) pen.dye[i] = u > .97f ? -1 : FADE + Math.min(3, (int) ((u - .5f) / .12f));
            else pen.dye[i] = wet > .3f && n % 2 == 1 && t < wet * 1.1f ? RIVER : SHINE;
        }
        boolean wound = leaves > 1 && play < .02f;
        if (ribbon && !taut) {
            pen.lie(points, twist);
            pen.band(points, BANDS, 5 * n - (stream ? age * .10f : 0));
        } else if (wound) pen.strip(points, DYES, 5 * n);
        else pen.cord(points, DYES, 5 * n);

        if (wet > .05f && off > .3f && !taut && !ribbon) drops(pen, points, n, wet);
        if (play > .05f && pen.fine) blur(pen, points, play);
        if (!pen.fine || judged > .3f || woven > .3f || ribbon && !taut) return;
        pulse(pen, points, new Run(taut ? .035f : .012f, chance(n + 90), 1.25f, .12f, 2.6f, wound ? 1 : 0), wound);
    }

    /** What the eye sees of a string that trembles too fast: a thin lens of light either side of it, seen from the front. */
    private static void blur(SpindlePen pen, int points, float play) {
        int half = (points - 1) / 2;
        float[][] left = new float[half + 1][3], right = new float[half + 1][3];
        for (int i = 0; i <= half; i++) {
            float[] p = pen.line[i * 2];
            float r = Math.max(.01f, (float) Math.hypot(p[0], p[2])), w = .15f * play * (float) Math.sin(Math.PI * i / half);
            float ax = -p[2] / r * w, az = p[0] / r * w;
            left[i][0] = p[0] - ax;
            left[i][1] = right[i][1] = p[1];
            left[i][2] = p[2] - az;
            right[i][0] = p[0] + ax;
            right[i][2] = p[2] + az;
        }
        Dye faint = DYES[FADE + 3];
        for (int i = 0; i < half; i++)
            pen.both(pen.glow, QuadMesh.rect(faint.u(), faint.v() + 8 * (i % 4), 8, 8), left[i], right[i], right[i + 1], left[i + 1]);
    }

    /** The part of the leader (0..1) that stays wound up the shaft; it lets go on the outer side, away from the hand. */
    private static final float LEADER_HOLDS = .50f;

    /** The thread that is wound up the shaft and sews the eye shut. Torn, it lets go of the shaft halfway up and drifts off it. */
    private static void leader(SpindlePen pen) {
        Look look = pen.look;
        int step = pen.fine ? 1 : 2, points = (LONG - 1) / step + 1;
        float free = smooth(.11f, .30f, look.open()), age = pen.age;
        float a0 = leaderAngle(LEADER_HOLDS), y0 = leaderHeight(LEADER_HOLDS), r0 = SpindleShape.shaftRadius(y0) + .09f;
        for (int i = 0; i < points; i++) {
            float t = i * step / (LONG - 1f);
            // up the shaft in slow turns, once round the waist of the collar, then over the frame's foot into the corner of the eye
            float climb = Math.min(1, t / .72f), on = smooth(.72f, 1, t), a = leaderAngle(t), y = leaderHeight(t);
            float r = mix(SpindleShape.shaftRadius(y) + .09f, .64f, smooth(.86f, 1, climb));
            if (on > 0) {                                       // 100 + 1170 = 1270 = 190 degrees: the outer side
                a = mix(1270, 1270 - 26, on);
                r = mix(.64f, 2.62f, (float) Math.pow(on, .8));
                y = mix(-2.88f, SpindleEye.EYE_Y + .22f, smooth(.1f, 1, on)) + .25f * (float) Math.sin(Math.PI * on);
            }
            float u = Math.max(0, (t - LEADER_HOLDS) / (1 - LEADER_HOLDS)), here = free * smooth(0, .10f, u);
            if (here > 0) {                                     // from where it still holds on: first the way it was wound, then out
                float wave = (float) Math.pow(u, .8);
                float la = a0 + 26 * (float) Math.pow(u, .5f) - 30 * u * u + wave * 12 * (float) Math.sin(age * .036f - u * 5);
                float lr = r0 + 4.3f * (float) Math.pow(u, 1.12f) + .32f * wave * (float) Math.sin(age * .050f - u * 7);
                float ly = y0 - 1.0f * smooth(0, .8f, u) + 1.5f * smooth(.45f, 1.1f, u) + .42f * wave * (float) Math.sin(age * .041f - u * 6);
                a = mix(a, la, here);
                r = mix(r, lr, here);
                y = mix(y, ly, here);
            }
            pen.point(i, a, r, y);
            pen.wide[i] = .07f * (1 - .7f * here * smooth(.55f, 1, t));
            pen.dye[i] = here > .5f ? SHINE : WHITE;
        }
        pen.cord(points, DYES, 0);
    }

    private static float leaderAngle(float t) {
        return 100 + 360 * 3.25f * Math.min(1, t / .72f);
    }

    private static float leaderHeight(float t) {
        float climb = Math.min(1, t / .72f);
        return mix(1.5f, -2.88f, smooth(0, 1, climb) * .35f + climb * .65f);
    }

    // ---- the Gatherer's water

    /** Drops that run along the thread that lies in the pen, toward its end. */
    private static void drops(SpindlePen pen, int points, int n, float wet) {
        for (int k = 0; k < 2; k++) {
            float t = wrap(pen.look.run() * (.006f + .002f * chance(n + 7 * k)) + k * .5f + chance(n + 110), 1);
            float at = mix(BASE + .08f, .97f, t) * (points - 1);
            int i = Math.min(points - 2, (int) at);
            float in = at - i, size = (.17f + .09f * chance(n + k * 3)) * wet * smooth(0, .12f, t) * (1 - smooth(.9f, 1, t));
            float[] p = pen.line[i], q = pen.line[i + 1];
            drop(pen, mix(p[0], q[0], in), mix(p[1], q[1], in) + size * .75f, mix(p[2], q[2], in), size);
        }
    }

    /** Drops that gather on the point of the iron and fall. */
    private static void falling(SpindlePen pen, float wet) {
        for (int k = 0; k < 3; k++) {
            float t = wrap(pen.age * .024f + k / 3f, 1), grow = smooth(0, .3f, t), fall = Math.max(0, t - .34f) / .66f;
            drop(pen, 0, SpindleShape.POINT + .18f + 4.2f * fall * fall, 0, .23f * wet * grow * (1 - smooth(.8f, 1, fall)));
        }
    }

    /** A drop's outline: radius, height (of its size); and the rows of its zone. */
    private static final float[][] DROP_SIDE = {{0, -2.0f, 0}, {.46f, -.85f, 5}, {.94f, .05f, 9}, {.78f, .66f, 13}, {0, 1.0f, 16}};
    private static final int DROP_SIDES = 5;

    private static void drop(SpindlePen pen, float x, float y, float z, float size) {
        if (size < .02f) return;
        float[] a = new float[3], b = new float[3], c = new float[3], d = new float[3];
        for (int k = 0; k < DROP_SIDES; k++) {
            double one = 2 * Math.PI * k / DROP_SIDES, two = 2 * Math.PI * (k + 1) / DROP_SIDES;
            for (int i = 0; i + 1 < DROP_SIDE.length; i++) {
                float[] p = DROP_SIDE[i], q = DROP_SIDE[i + 1];
                on(a, x, y, z, size, p, one);
                on(b, x, y, z, size, p, two);
                on(c, x, y, z, size, q, two);
                on(d, x, y, z, size, q, one);
                float out = q[1] - p[1];
                pen.quad(pen.glow, QuadMesh.rect(DROP.u() + 4 * k, DROP.v() + p[2], 4, q[2] - p[2]), a, b, c, d,
                        out * (float) Math.cos((one + two) / 2), p[0] - q[0], out * (float) Math.sin((one + two) / 2));
            }
        }
    }

    private static void on(float[] into, float x, float y, float z, float size, float[] ring, double angle) {
        into[0] = x + size * ring[0] * (float) Math.cos(angle);
        into[1] = y + size * ring[1];
        into[2] = z + size * ring[0] * (float) Math.sin(angle);
    }

    // ---- the Weaver's cloth

    /** Its long threads, the ones across, and how far the long ones hang out past the last of those. */
    private static final int LONG_THREADS = 11, CROSS = 11, FRINGE = 4;
    /** How far it reaches from the axis, how high it is at the cop and at its far edge, how far it curls toward the front. */
    private static final float CLOTH_FROM = .9f, CLOTH_TO = 5.3f, CLOTH_TOP = 1.75f, CLOTH_LOW = 5.8f, CLOTH_CURL = 30;
    private static final float CLOTH_THREAD = .088f, CLOTH_OVER = .035f;

    /** True where the pattern is: an almond in the middle of the cloth, an eye again. */
    private static boolean pattern(float i, float k) {
        float far = Math.abs(i - (CROSS + 1) / 2f) / 4.6f + Math.abs(k - (LONG_THREADS - 1) / 2f) / 3.6f;
        return far < 1.05f && far > .62f || far < .22f;
    }

    /** The cloth that grows off the cop: 'grown' 0..1. Its threads go over and under each other. */
    private static void cloth(SpindlePen pen, float grown) {
        float[] p = new float[3], q = new float[3], n = new float[3];
        float across = (CLOTH_TO - CLOTH_FROM) / (CROSS + .5f), reach = grown * (CROSS + FRINGE);
        int step = pen.fine ? 1 : 2;
        // the long threads, from the cop outward
        for (int k = 0; k < LONG_THREADS; k += step) {
            float at = k / (LONG_THREADS - 1f);
            int points = 0;
            for (int i = 0; i <= CROSS + FRINGE; i++) {
                float s = Math.min(i, reach);
                clothAt(pen, s, at, across, pen.line[points], n, p, q);
                float up = i > 0 && i <= CROSS ? ((i + k) % 2 == 0 ? CLOTH_OVER : -CLOTH_OVER) : 0;
                float size = Math.max(1.0E-5f, SpindlePen.distance(q, pen.line[points]));
                for (int d = 0; d < 3; d++) pen.across[points][d] = (q[d] - pen.line[points][d]) / size;
                for (int d = 0; d < 3; d++) pen.line[points][d] += n[d] * up;
                if (i > CROSS) {                                // the fringe: each end drifts its own way
                    float free = (i - CROSS) / (float) FRINGE, sway = (float) Math.sin(pen.age * .05f + k * 2.1f - free * 2);
                    pen.line[points][1] += free * (.42f * sway + .5f * (at - .5f));
                    for (int d = 0; d < 3; d++) pen.line[points][d] += n[d] * free * .5f * (float) Math.sin(pen.age * .043f + k * 1.3f);
                }
                pen.wide[points] = CLOTH_THREAD * (i > CROSS ? 1 - .75f * (i - CROSS) / FRINGE : 1);
                pen.dye[points] = i < CROSS && pattern(i + .5f, k) ? DIM : k % 2 == 0 ? SHINE : WHITE;
                points++;
                if (i >= reach) break;
            }
            if (points > 1) pen.tape(points, DYES, 4 * k);
        }
        // the threads across, each there once the long ones have reached it
        for (int i = 1; i <= CROSS; i += step) {
            if (i > reach - .5f) break;
            for (int k = 0; k < LONG_THREADS + 2; k++) {
                float at = k == 0 ? -.05f : k == LONG_THREADS + 1 ? 1.05f : (k - 1) / (LONG_THREADS - 1f);
                clothAt(pen, i, at, across, pen.line[k], n, p, q);
                float up = k > 0 && k <= LONG_THREADS ? ((i + k - 1) % 2 != 0 ? CLOTH_OVER : -CLOTH_OVER) : 0;
                float size = Math.max(1.0E-5f, SpindlePen.distance(p, pen.line[k]));
                for (int d = 0; d < 3; d++) pen.across[k][d] = (p[d] - pen.line[k][d]) / size;
                for (int d = 0; d < 3; d++) pen.line[k][d] += n[d] * up;
                pen.wide[k] = CLOTH_THREAD * .95f;
                pen.dye[k] = pattern(i, k - .5f) ? DIM : WHITE;
            }
            pen.tape(LONG_THREADS + 2, DYES, 6 * i);
        }
    }

    /** A spot of the cloth: 's' cross threads out, 'at' (0..1) down; and the way the cloth faces there. */
    private static void clothAt(SpindlePen pen, float s, float at, float across, float[] into, float[] n, float[] p, float[] q) {
        clothAt(pen, s, at, across, into);
        clothAt(pen, s + .5f, at, across, p);
        clothAt(pen, s, at + .1f, across, q);
        float ax = p[0] - into[0], ay = p[1] - into[1], az = p[2] - into[2], bx = q[0] - into[0], by = q[1] - into[1], bz = q[2] - into[2];
        n[0] = ay * bz - az * by;
        n[1] = az * bx - ax * bz;
        n[2] = ax * by - ay * bx;
        float size = Math.max(1.0E-5f, (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]));
        for (int d = 0; d < 3; d++) n[d] /= size;
    }

    private static void clothAt(SpindlePen pen, float s, float at, float across, float[] into) {
        float r = CLOTH_FROM + across * s, far = (r - CLOTH_FROM) / (CLOTH_TO - CLOTH_FROM), age = pen.age;
        float a = 180 + CLOTH_CURL * far + far * 13 * (float) Math.sin(age * .042f - far * 4.2f + at * .8f);
        float top = mix(CLOTH_TOP, CLOTH_TOP - .5f, far), low = mix(CLOTH_LOW, CLOTH_LOW - 1.1f, far);
        float y = mix(top, low, at) + far * .42f * (float) Math.sin(age * .035f - far * 3.4f);
        double turn = Math.toRadians(a);
        into[0] = r * (float) Math.cos(turn);
        into[1] = y;
        into[2] = r * (float) Math.sin(turn);
    }
}
