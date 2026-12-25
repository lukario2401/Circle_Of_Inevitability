package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.lukario.circleofinevitability.client.fate_spindle.LadiesAtlas.*;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.MOONLIT;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.RIVER;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.clamp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.cos;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.lerp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.mix;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.sin;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.smooth;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.tint;

/**
 * The small River of Fate of one bearer: it wells up at their heel, winds out, runs once and a bit round them and away over the ground to where
 * they look, a few blocks wide, a skin of water with threads and drops of fate in it. Low (nothing of it stands higher than
 * an ankle but where it takes a thread or heals), and it lies on whatever ground there is, down steps too. What has left the
 * bearer goes on the way they looked when it left, so the river bends behind every turn like water out of a hose.
 *
 * Plain Java, no game classes: SpindleBearers feeds it place, look and ground, and draws it in the game;
 * tools/model_gen/fate_spindle/ladies_preview.py without it.
 */
final class RiverCourse {

    /** The height of the ground at x, z, looked for from a little above 'near' downward; NaN where there is none. */
    @FunctionalInterface
    interface Ground {
        double at(double x, double z, double near);
    }

    /** Blocks between two points of the course, the length of the ring round the bearer in points, and its radius from first to last. */
    static final float STEP = .5f;
    static final int RING = 39;
    private static final float RING_FROM = .50f, RING_TO = 2.45f, RING_TURNS = 1.36f;
    /** Half its width: a while after it welled up (it begins as nothing, at their heel), where it leaves the ring, at the far end. */
    private static final float WELLS = .20f, LEAVES = .62f, FAR = 1.75f;
    /** Blocks it flows in a tick, and how far it meanders once it is away. */
    private static final float FLOWS = .16f, MEANDERS = .85f;
    /** What left the bearer goes on as it was sent: this many blocks of the course for each tick of the past. */
    private static final float REMEMBERS = .95f;
    private static final int PAST = 48;
    /** Ticks to run out to its full length, and to run dry. */
    private static final float RISES = 34, DRIES = 26;
    /** How steeply it goes down over an edge and up a step (blocks for each block of the course). */
    private static final float FALLS = 1.7f, CLIMBS = 1.3f;
    /** How high it lies over the ground. */
    private static final float LIES = .045f;
    private static final int THREADS = 13, DROPS = 26;

    /** Points of the longest river. */
    private final int points;
    final float radius;
    /** The course now and a tick ago: middle x y z, the way to its right bank x z, and how much of it there is (0 where there is no ground). */
    private float[][] now, before;
    private double baseX, baseY, baseZ, baseXo, baseYo, baseZo;
    private final float[] yaws = new float[PAST];
    private float yaw, vyaw;
    private double x, y, z;
    private int age;
    private float runs, runsO;
    boolean flows = true;
    private boolean placed;

    /** What it does to someone: a thread taken out of a foe, a friend healed. */
    private static final class Doing {
        final int entity;
        final boolean heals;
        final long seed;
        /** Their feet, their size, now and a tick ago. */
        double x, y, z, xo, yo, zo;
        float tall, wide;
        int age;

        Doing(int entity, boolean heals, long seed) {
            this.entity = entity;
            this.heals = heals;
            this.seed = seed;
        }
    }

    private static final int TAKING = 26, HEALING = 34, MOST_DOING = 12;
    private final List<Doing> doing = new ArrayList<>();

    RiverCourse(float radius) {
        this.radius = Math.clamp(radius, 4, 48);
        points = RING + Math.round(this.radius / STEP) + 1;
        now = new float[6][points];
        before = new float[6][points];
    }

    boolean isDry() { return !flows && runs <= 0; }

    /** Something it does to this entity; where they are is told by where(...) each tick. */
    void does(int entity, boolean heals) {
        if (doing.size() >= MOST_DOING) doing.removeFirst();
        doing.add(new Doing(entity, heals, age * 31L + entity));
    }

    /** Asks 'places' where everyone is that it does something to ({x, y, z, tall, wide}, null: gone). Before tick(...). */
    void where(java.util.function.IntFunction<double[]> places) {
        for (Doing one : doing) {
            double[] at = places.apply(one.entity);
            if (at == null) continue;
            boolean first = one.tall == 0;
            one.xo = first ? at[0] : one.x;
            one.yo = first ? at[1] : one.y;
            one.zo = first ? at[2] : one.z;
            one.x = at[0];
            one.y = at[1];
            one.z = at[2];
            one.tall = (float) at[3];
            one.wide = (float) at[4];
        }
    }

    // =========================
    // Every tick
    // =========================

    /** The bearer's feet and where the river is to run (a yaw). */
    void tick(double bx, double by, double bz, float toward, Ground ground) {
        age++;
        doing.removeIf(one -> ++one.age > (one.heals ? HEALING : TAKING) || one.tall == 0 && one.age > 2);
        double mx = bx - x, my = by - y, mz = bz - z;
        boolean jumped = !placed || mx * mx + my * my + mz * mz > 36;
        if (jumped) {
            x = bx;
            y = by;
            z = bz;
            yaw = toward;
            vyaw = 0;
            Arrays.fill(yaws, toward);
            runs = runsO = 0;
        }
        x += (bx - x) * .5;
        y += (by - y) * .5;
        z += (bz - z) * .5;
        float turn = (toward - yaw) % 360;
        turn = turn >= 180 ? turn - 360 : turn < -180 ? turn + 360 : turn;
        vyaw += turn * .05f - vyaw * .42f;
        yaw += vyaw;
        System.arraycopy(yaws, 0, yaws, 1, PAST - 1);
        yaws[0] = yaw;
        runsO = runs;
        runs = clamp(runs + (flows ? 1 / RISES : -1 / DRIES));
        float[][] swap = before;
        before = now;
        now = swap;
        baseXo = baseX;
        baseYo = baseY;
        baseZo = baseZ;
        baseX = x;
        baseY = y;
        baseZ = z;
        lay(ground, jumped);
        if (!placed || jumped) {
            for (int i = 0; i < now.length; i++) System.arraycopy(now[i], 0, before[i], 0, points);
            baseXo = baseX;
            baseYo = baseY;
            baseZo = baseZ;
        }
        placed = true;
    }

    /** Works out the course: places are counted from the base, so the picture never trembles far from the middle of the world. */
    private void lay(Ground ground, boolean anew) {
        float px = 0, pz = 0;
        double level = baseY;
        for (int i = 0; i < points; i++) {
            float cx, cz, s = i * STEP;
            if (i < RING) {
                // round the bearer, from behind them to their right side, where the way round is the way ahead
                float q = i / (RING - 1f), a = (float) Math.toRadians(yaw) + (1 - q) * RING_TURNS * TAU, r = lerp((float) Math.pow(q, .72), RING_FROM, RING_TO) + .10f * q * sin(q * 17 + age * .03f);
                cx = -cos(a) * r;
                cz = -sin(a) * r;
            } else {
                float out = (i - RING + 1) * STEP, past = out / REMEMBERS;
                int k = Math.min(PAST - 2, (int) past);
                float heading = lerp(Math.min(1, past - k), yaws[k], yaws[k + 1]);
                // it left at their right side: back before them within a few blocks, and then it winds
                float aside = -46 * bell(out, 3.5f, 2.1f) * smooth(0, 2.6f, out) + MEANDERS * 21 * sin(out * .34f - age * .012f) * smooth(4, 9, out);
                float a = (float) Math.toRadians(heading + aside);
                cx = px - sin(a) * STEP;
                cz = pz + cos(a) * STEP;
            }
            double h = ground.at(baseX + cx, baseZ + cz, level + 1.1);                 // (it climbs a step of a block, no wall)
            boolean there = !Double.isNaN(h) && Math.abs(h - level) < 5;
            if (there) level = h;
            now[0][i] = cx;
            now[1][i] = (float) ((there ? h : level) - baseY);
            now[2][i] = cz;
            now[5][i] = lerp(anew ? 1 : .35f, before[5][i], there ? 1 : 0);
            px = cx;
            pz = cz;
        }
        // it falls and climbs no steeper than this: over an edge it bends down, before a step it swells up
        for (int i = 1; i < points; i++) now[1][i] = Math.max(now[1][i], now[1][i - 1] - FALLS * STEP);
        for (int i = points - 2; i >= 0; i--) now[1][i] = Math.max(now[1][i], now[1][i + 1] - CLIMBS * STEP);
        float behind = now[1][0];                                                            // round where it reaches the ground; never into a corner of it
        for (int i = 1; i < points - 1; i++) {
            float here = now[1][i];
            now[1][i] = Math.max(here, (behind + 2 * here + now[1][i + 1]) / 4);
            behind = here;
        }
        if (!anew) for (int i = 0; i < points; i++) {
            float height = now[1][i], old = before[1][i] + (float) (baseYo - baseY);
            now[1][i] = lerp(height > old ? .7f : .4f, old, height);
        }
        for (int i = 0; i < points; i++) {                                                   // the way to its right bank, softened over its neighbours
            int a = Math.max(0, i - 1), b = Math.min(points - 1, i + 1);
            float dx = now[0][b] - now[0][a], dz = now[2][b] - now[2][a], d = (float) Math.sqrt(dx * dx + dz * dz);
            now[3][i] = d < 1.0E-5f ? 1 : -dz / d;
            now[4][i] = d < 1.0E-5f ? 0 : dx / d;
        }
    }

    // =========================
    // Between two ticks
    // =========================

    private static final float[] AT = new float[6];

    /** Point s blocks down the course into AT: x y z (from the base), right x z, and how much is there. Bent through its points, not broken at them. */
    private void at(float s, float partial) {
        float i = Math.clamp(s / STEP, 0, points - 1.001f);
        int k = (int) i, a = Math.max(0, k - 1), d = Math.min(points - 1, k + 2);
        float t = i - k, tt = t * t, ttt = tt * t, wa = (2 * tt - t - ttt) * .5f, wb = (2 - 5 * tt + 3 * ttt) * .5f, wc = (t + 4 * tt - 3 * ttt) * .5f, wd = (ttt - tt) * .5f;
        for (int n = 0; n < 6; n++) {
            float[] o = before[n], p = now[n];
            AT[n] = n == 1 || n == 5 ? lerp(partial, lerp(t, o[k], o[k + 1]), lerp(t, p[k], p[k + 1]))
                    : lerp(partial, o[a] * wa + o[k] * wb + o[k + 1] * wc + o[d] * wd, p[a] * wa + p[k] * wb + p[k + 1] * wc + p[d] * wd);
        }
    }

    private float halfWidth(float s) {
        float ring = (RING - 1) * STEP;
        return s < ring ? lerp(smooth(0, ring, s), WELLS, LEAVES) * smooth(-.6f, 4.6f, s) : lerp(smooth(ring, ring + 9, s), LEAVES, FAR) * (1 + .10f * sin(s * .8f));
    }

    /** How much of all of it the viewer is shown this frame. */
    private float shown = 1;

    /** How much of it is seen s blocks down: it runs out from the bearer, thins at the far end, and dries from the far end. */
    private float seen(float s, float partial) {
        float all = (points - 1) * STEP, run = lerp(partial, runsO, runs), reach = run * (all + 4);
        return shown * smooth(0, 3.4f, s) * smooth(reach, reach - 4, s) * smooth(all, all - 7, s) * smooth(0, .25f, run);
    }

    /**
     * Draws it. world: how light the world is, 0..1. shown: how much of it is seen, 0..1. own: the bearer looks out of their own eyes: what is right under them is thinner. self: the entity whose
     * eyes these are (-1: the camera is nobody's), so that what climbs round them stays below their view.
     * (cx, cy, cz): the camera.
     */
    void draw(LiveMesh soft, LiveMesh glow, float partial, double cx, double cy, double cz, float world, float shown, boolean own, int self, float detail) {
        if (!placed) return;
        this.shown = shown;
        double bx = baseXo + (baseX - baseXo) * partial, by = baseYo + (baseY - baseYo) * partial, bz = baseZo + (baseZ - baseZo) * partial;
        float clock = age + partial, all = (points - 1) * STEP, light = lerp(world, .62f, 1);
        soft.push().move(bx - cx, by - cy, bz - cz);
        glow.push().move(bx - cx, by - cy, bz - cz);
        // the skin of the water, in pieces that drift down the course
        float piece = 5, start = clock * FLOWS % piece - piece, ring = (RING - 1) * STEP;
        int cols = 5;
        for (float s0 = start; s0 < all; s0 += piece) {
            int rows = s0 < ring ? 26 : 11;                                                      // (round a small ring a coarse one shows its corners)
            soft.grid(rows, cols);
            for (int r = 0; r < rows; r++) {
                float s = s0 + piece * r / (rows - 1f), in = Math.clamp(s, 0, all), a = s < 0 || s > all ? 0 : seen(in, partial) * (own ? .55f + .45f * smooth(3, 9, in - RING * STEP) : 1);
                at(in, partial);
                float wide = halfWidth(in);
                for (int c = 0; c < cols; c++) {
                    float t = c / (cols - 1f) * 2 - 1, edge = 1 - t * t * t * t;
                    soft.point(r, c, AT[0] + AT[3] * t * wide, AT[1] + LIES + .018f * sin(in * 1.3f - clock * .11f + t * 2) * edge, AT[2] + AT[4] * t * wide, WATER.u(.5f + .5f * t), WATER.v(r / (rows - 1f)),
                            tint(mix(RIVER, 0xFFFFFF, .22f), light, .80f * a * edge * AT[5]));
                }
            }
            soft.sheet(false, LiveMesh.BACK);                                                  // (its upper side)
        }
        // the threads in it: each keeps its place across, winds a little, and light runs along it
        int n = Math.round(lerp(detail, 5, THREADS)), step = detail > .6f ? 1 : detail > .3f ? 2 : 3, fine = detail > .6f ? 3 : detail > .3f ? 2 : 1;
        int round = (RING - 1) * fine, knots = round + (points - RING) / step + 1;
        for (int i = 0; i < n; i++) {
            float place = ((i * .618f) % 1) * 2 - 1, own_ = i * 2.399f;
            boolean bright = i % 4 == 0;
            int colour = bright ? 0xFFFFFF : i % 3 == 0 ? MOONLIT : mix(RIVER, MOONLIT, .35f);
            for (int pass = 0; pass < (bright ? 2 : 1); pass++) {
                LiveMesh m = pass == 0 ? soft : glow;
                m.strand(knots);
                for (int j = 0; j < knots; j++) {
                    float s = j < round ? j * STEP / fine : Math.min(all, ring + (j - round) * step * STEP);
                    at(s, partial);
                    float wide = halfWidth(s), t = place * .92f + .16f * sin(s * .7f + own_ - clock * .02f), run = .5f + .5f * sin(s * .85f - clock * FLOWS * .85f + own_ * 3);
                    run = run * run * run;
                    float a = seen(s, partial) * AT[5] * (.22f + .78f * run) * (own ? .42f + .58f * smooth(1, 8, s - RING * STEP) : 1) * (1 - .62f * t * t * t * t);
                    m.knot(j, AT[0] + AT[3] * t * wide, AT[1] + LIES + .030f + .022f * sin(s * 1.9f - clock * .13f + own_), AT[2] + AT[4] * t * wide, pass == 0 ? (bright ? .034f : .022f) : .15f,
                            tint(colour, pass == 0 ? light : 1, pass == 0 ? a * .95f : a * .22f));
                }
                sew(m, pass == 0 ? STRAND : SOFT);
            }
        }
        // drops of fate that go down with it, dipping in and out
        int drops = Math.round(lerp(detail, 7, DROPS));
        for (int i = 0; i < drops; i++) {
            float s = (clock * FLOWS * (.85f + .3f * ((i * .377f) % 1)) + i * all / drops) % all, t = sin(i * 7.7f + s * .35f) * .8f;
            at(s, partial);
            float up = sin(s * 1.6f + i * 2.4f), a = seen(s, partial) * AT[5] * smooth(-.5f, .5f, up);
            LadiesAtlas.disc(soft, AT[0] + AT[3] * t * halfWidth(s), AT[1] + LIES + .05f + .05f * up, AT[2] + AT[4] * t * halfWidth(s), .085f + .035f * ((i * .618f) % 1), DROP, tint(0xFFFFFF, light, a));
        }
        for (Doing one : doing) {
            float t = one.age - 1 + partial, x = (float) (between(one.xo, one.x, partial) - bx), y = (float) (between(one.yo, one.y, partial) - by), z = (float) (between(one.zo, one.z, partial) - bz);
            if (one.tall == 0 || shown < .3f) continue;
            if (one.heals) heals(soft, glow, one, t / HEALING, x, y, z, one.tall * (one.entity == self ? .45f : 1), clock, light);
            else takes(soft, glow, one, t / TAKING, x, y, z, partial, clock, light);
        }
        soft.pop();
        glow.pop();
    }

    private static double between(double a, double b, float t) { return a + (b - a) * t; }

    /** The course's nearest point to a place, in blocks down it. */
    private float nearest(float x, float z, float partial) {
        float best = Float.MAX_VALUE, s = 0;
        for (int i = 0; i < points; i += 3) {
            at(i * STEP, partial);
            float dx = AT[0] - x, dz = AT[2] - z, d = dx * dx + dz * dz;
            if (d < best) {
                best = d;
                s = i * STEP;
            }
        }
        return s;
    }

    private static final float[] SPOT = new float[3];

    /** A thread runs out of its breast, down into the water, and up the river to the bearer. */
    private void takes(LiveMesh soft, LiveMesh glow, Doing one, float t, float x, float y, float z, float partial, float clock, float light) {
        if (t >= 1) return;
        float s = nearest(x, z, partial), reach = Math.min(s, 14), head = smooth(0, 1, Math.min(1, t * 1.15f)), tail = smooth(.32f, 1, t);
        int n = 22;
        for (int pass = 0; pass < 2; pass++) {
            LiveMesh m = pass == 0 ? soft : glow;
            m.strand(n);
            for (int j = 0; j < n; j++) {
                float q = lerp(j / (n - 1f), tail, head);
                pulled(one, q, s, reach, x, y, z, partial, clock);
                m.knot(j, SPOT[0], SPOT[1], SPOT[2], pass == 0 ? .034f : .17f, tint(pass == 0 ? 0xFFFFFF : RIVER, pass == 0 ? light : 1, (pass == 0 ? 1 : .40f) * smooth(0, .2f, j / (n - 1f)) * smooth(1, .85f, t)));
            }
            sew(m, pass == 0 ? STRAND : SOFT);
        }
        pulled(one, head, s, reach, x, y, z, partial, clock);
        LadiesAtlas.disc(soft, SPOT[0], SPOT[1], SPOT[2], .20f, DROP, tint(0xFFFFFF, light, smooth(1, .9f, t)));
        LadiesAtlas.disc(glow, SPOT[0], SPOT[1], SPOT[2], .55f, MOON, tint(RIVER, 1, .55f * smooth(1, .85f, t)));
    }

    /** Place q of the way of a taken thread into SPOT: 0 in its breast, .3 in the water, 1 at the bearer. */
    private void pulled(Doing one, float q, float s, float reach, float x, float y, float z, float partial, float clock) {
        at(s - reach * clamp((q - .30f) / .70f), partial);
        float wx = AT[0], wy = AT[1] + .10f + .05f * sin(q * 20 - clock * .3f), wz = AT[2], in = smooth(0, .34f, q), rise = q < .34f ? .5f * sin((float) Math.PI * q / .34f) : 0;
        SPOT[0] = lerp(in, x, wx) + .10f * sin(q * 14 + one.seed) * (1 - in);
        SPOT[1] = lerp(in * in, y + one.tall * .62f, wy) + rise * .4f;
        SPOT[2] = lerp(in, z, wz) + .10f * cos(q * 14 + one.seed) * (1 - in);
        // the last of it goes up to the bearer's hand
        float home = s <= reach + .01f ? smooth(.90f, 1, q) : 0;
        SPOT[0] = lerp(home, SPOT[0], 0);
        SPOT[1] = lerp(home, SPOT[1], .95f);
        SPOT[2] = lerp(home, SPOT[2], 0);
    }

    /** The water climbs round a friend in two turns and goes into them. */
    private void heals(LiveMesh soft, LiveMesh glow, Doing one, float t, float x, float y, float z, float tall, float clock, float light) {
        if (t >= 1) return;
        float head = smooth(0, .62f, t), tail = smooth(.30f, 1, t), r = one.wide * .5f + .24f, fade = smooth(1, .7f, t);
        for (int i = 0; i < 3; i++) {
            float turn = i * TAU / 3 + one.seed % 7;
            for (int pass = 0; pass < 2; pass++) {
                LiveMesh m = pass == 0 ? soft : glow;
                m.strand(18);
                for (int j = 0; j < 18; j++) {
                    float q = lerp(j / 17f, tail, head), a = turn + q * TAU * 1.35f + clock * .02f, wide = r * lerp(q, 1.5f, .75f);
                    m.knot(j, x + sin(a) * wide, y + .06f + q * tall * 1.02f, z + cos(a) * wide, pass == 0 ? .036f : .16f,
                            tint(pass == 0 ? i == 0 ? 0xFFFFFF : mix(RIVER, MOONLIT, .5f) : RIVER, pass == 0 ? light : 1, (pass == 0 ? .95f : .34f) * smooth(0, .3f, j / 17f) * fade));
                }
                sew(m, pass == 0 ? STRAND : SOFT);
            }
        }
        for (int i = 0; i < 6; i++) {
            float q = clamp(t * 1.5f - i * .08f), a = i * 2.1f + q * 5;
            LadiesAtlas.disc(soft, x + sin(a) * r * (1.2f - .5f * q), y + .1f + q * tall, z + cos(a) * r * (1.2f - .5f * q), .12f, DROP, tint(0xFFFFFF, light, smooth(0, .1f, q) * smooth(1, .8f, q)));
        }
        // a ring of it on the ground under them
        glow.grid(2, 2);
        float wide = r * 2.6f;
        for (int i = 0; i < 4; i++) glow.point(i / 2, i % 2, x + (i % 2 - .5f) * wide * 2, y + .05f, z + (i / 2 - .5f) * wide * 2, MOON.u(i % 2), MOON.v(i / 2), tint(RIVER, 1, .5f * fade * smooth(0, .15f, t)));
        glow.sheet(false, LiveMesh.FRONT);
    }

    private static final float TAU = (float) (Math.PI * 2);

    private static float bell(float v, float middle, float wide) {
        float d = (v - middle) / wide;
        return (float) Math.exp(-d * d * .5f);
    }

}
