package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.GATHERER;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.JUDGE;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.WEAVER;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.clamp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.lerp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.smooth;

/**
 * Where the three women behind one bearer are, tick by tick, and what each is about to do. They hang on the bearer by a soft spring:
 * a step is followed gently, a sprint leaves them a little behind, a turn of the body swings all three round, never through the
 * bearer. Who leads glides forward to the bearer's shoulder while the one before her goes back.
 *
 * Plain Java, no game classes: SpindleBearers feeds it the bearer's place each tick and draws between two ticks,
 * tools/model_gen/fate_spindle/ladies_preview.py runs the very same thing for its pictures.
 */
final class LadiesPlaces {

    /** A place seen from the bearer: blocks to their right, up, ahead, and degrees she is turned to her right. */
    private record Spot(float right, float up, float ahead, float turned, float size) {}

    /** By woman: where she waits, and where she leads. Seen from before the bearer the weaver is on the left, the judge on the right. */
    private static final Spot[] WAITS = new Spot[3], LEADS = new Spot[3];

    static {
        WAITS[WEAVER] = new Spot(1.08f, .04f, -1.42f, -10, .99f);
        WAITS[GATHERER] = new Spot(0, .10f, -1.72f, 0, 1.02f);
        WAITS[JUDGE] = new Spot(-1.08f, .04f, -1.42f, 10, .99f);
        LEADS[WEAVER] = new Spot(.60f, .16f, -.70f, -14, 1.08f);
        LEADS[GATHERER] = new Spot(0, .20f, -.74f, 0, 1.12f);
        LEADS[JUDGE] = new Spot(-.58f, .16f, -.68f, 9, 1.08f);
    }

    /** How far the two who wait make room for the one who leads (blocks to the other side). */
    private static final float ROOM = .26f;
    /** The one who steps forward goes round by this much, not straight through the others. */
    private static final float AROUND = .30f;

    /** Springs (per tick): how fast they follow the bearer, the turn of their body, and how fast a new leader steps forward. */
    private static final double FOLLOW = .34;
    private static final float TURN = .21f, STEP = .17f;
    /** They look this many ticks of movement ahead, and are never further behind than this (blocks). */
    private static final double AHEAD = 3.4, FURTHEST = 1.1;
    /** Further than this in one tick is no step: they are there at once, and come up out of the ground again. */
    private static final double JUMP = 6;
    /** Ticks to come and to go; the second and third come a little later. */
    private static final float COMES = 28, GOES = 22, LATER = 7;
    /** A piece of work done shines for this many ticks, a full round for this many. */
    private static final float SHINES = 11, ROUND_SHINES = 46;

    private boolean placed;
    /** Behind whom, softened, and its speed. */
    private double x, y, z, xo, yo, zo, vx, vy, vz;
    private double bearerX, bearerY, bearerZ;
    private float yaw, yawO, vyaw;
    private final float[] lit = new float[3], litO = new float[3], vlit = new float[3], there = new float[3], thereO = new float[3], pulse = new float[3], pulseO = new float[3];
    private final float[][] drag = new float[3][3], dragO = new float[3][3];
    private final double[][] last = new double[3][3];
    private float round, roundO, turned, turnedO;
    private int age, came;

    /** What the server says. */
    int lead = -1, rounds, done, of = 1;
    boolean stands;

    /** A piece of this woman's work is done. */
    void works(int lady) {
        if (lady >= 0 && lady < 3) pulse[lady] = pulseO[lady] = 1;
    }

    /** All three have led once. */
    void turns() { turned = turnedO = 1; }

    /** Nothing left to see: they have gone. */
    boolean isGone() { return !stands && there[0] <= 0 && there[1] <= 0 && there[2] <= 0; }

    /** One tick: the bearer's feet and the way their body looks. */
    void tick(double bx, double by, double bz, float bodyYaw) {
        age++;
        double mx = bx - bearerX, my = by - bearerY, mz = bz - bearerZ;
        if (!placed || mx * mx + my * my + mz * mz > JUMP * JUMP) {
            placed = true;
            x = xo = bx;
            y = yo = by;
            z = zo = bz;
            vx = vy = vz = mx = my = mz = 0;
            yaw = yawO = bodyYaw;
            vyaw = 0;
            came = 0;
            for (int i = 0; i < 3; i++) {
                there[i] = thereO[i] = 0;
                lit[i] = litO[i] = i == lead ? 1 : 0;
                vlit[i] = 0;
                last[i][0] = Double.NaN;
            }
        }
        bearerX = bx;
        bearerY = by;
        bearerZ = bz;
        xo = x;
        yo = y;
        zo = z;
        yawO = yaw;
        vx += (bx + mx * AHEAD - x) * FOLLOW * FOLLOW - vx * 2 * FOLLOW;
        vy += (by + my * 1.5 - y) * FOLLOW * FOLLOW - vy * 2 * FOLLOW;
        vz += (bz + mz * AHEAD - z) * FOLLOW * FOLLOW - vz * 2 * FOLLOW;
        x += vx;
        y += vy;
        z += vz;
        double lx = x - bx, ly = y - by, lz = z - bz, behind = Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (behind > FURTHEST) {
            x = bx + lx * FURTHEST / behind;
            y = by + ly * FURTHEST / behind;
            z = bz + lz * FURTHEST / behind;
        }
        vyaw += wrap(bodyYaw - yaw) * TURN * TURN - vyaw * 2 * TURN;
        yaw += vyaw;
        if (Math.abs(yaw) > 720) {
            float whole = Math.round(yaw / 360) * 360f;
            yaw -= whole;
            yawO -= whole;
        }
        came = stands ? came + 1 : 0;
        roundO = round;
        round += (Math.clamp(rounds, 0, 5) - round) * .08f;
        turnedO = turned;
        turned = Math.max(0, turned - 1 / ROUND_SHINES);
        for (int i = 0; i < 3; i++) {
            litO[i] = lit[i];
            vlit[i] += ((i == lead ? 1 : 0) - lit[i]) * STEP * STEP - vlit[i] * 2 * STEP;
            lit[i] = clamp(lit[i] + vlit[i]);
            thereO[i] = there[i];
            boolean now = stands && came > (i == lead ? 0 : LATER * (1 + (i + 1) % 2));
            there[i] = clamp(there[i] + (now ? 1 / COMES : stands ? 0 : -1 / GOES));
            pulseO[i] = pulse[i];
            pulse[i] = Math.max(0, pulse[i] - 1 / SHINES);
            swing(i);
        }
    }

    /** Her cloth hangs back by how fast she herself moved this tick. */
    private void swing(int i) {
        double[] now = where(i, 1);
        float[] d = drag[i], o = dragO[i];
        System.arraycopy(d, 0, o, 0, 3);
        if (!Double.isNaN(last[i][0])) {
            double wx = now[0] - last[i][0], wy = now[1] - last[i][1], wz = now[2] - last[i][2];
            double a = Math.toRadians(now[3]), s = Math.sin(a), c = Math.cos(a);
            float left = (float) (wx * c + wz * s), ahead = (float) (-wx * s + wz * c);
            d[0] += (Math.clamp(left * 1.5f, -.4f, .4f) - d[0]) * .22f;
            d[1] += (Math.clamp((float) wy * 1.2f, -.4f, .4f) - d[1]) * .22f;
            d[2] += (Math.clamp(ahead * 1.5f, -.4f, .4f) - d[2]) * .22f;
        }
        System.arraycopy(now, 0, last[i], 0, 3);
    }

    // =========================
    // Between two ticks
    // =========================

    /** Where her feet are in the world, the yaw she looks along, and her size: {x, y, z, yaw, size}. */
    double[] where(int lady, float partial) {
        float l = lerp(partial, litO[lady], lit[lady]), step = l * l * (3 - 2 * l), t = lerp(partial, yawO, yaw), here = lerp(partial, thereO[lady], there[lady]);
        Spot from = WAITS[lady], to = LEADS[lady];
        float room = 0;
        for (int i = 0; i < 3; i++) if (i != lady) room -= Math.signum(LEADS[i].right) * ROOM * lerp(partial, litO[i], lit[i]);
        float around = (float) Math.sin(Math.PI * step) * AROUND * (lady == GATHERER ? .0f : Math.signum(to.right));
        float right = lerp(step, from.right + room, to.right) + around, ahead = lerp(step, from.ahead, to.ahead);
        float clock = age + partial;
        float up = lerp(step, from.up, to.up) + .030f * (float) Math.sin(clock * .046f + lady * 2.1f) - .55f * (1 - smooth(0, 1, here));
        right += .018f * (float) Math.sin(clock * .031f + lady * 1.7f);
        double a = Math.toRadians(t), s = Math.sin(a), c = Math.cos(a);                   // ahead = (-s, c), right = (-c, -s)
        return new double[]{xo + (x - xo) * partial - s * ahead - c * right, yo + (y - yo) * partial + up, zo + (z - zo) * partial + c * ahead - s * right,
                t + lerp(step, from.turned, to.turned), lerp(step, from.size, to.size)};
    }

    /** How she stands in this moment. fade: what the camera leaves of her (1: all). */
    LadiesFigure.Stance stance(int lady, float partial, float fade, float detail, float world) {
        LadiesFigure.Stance s = new LadiesFigure.Stance();
        float l = lerp(partial, litO[lady], lit[lady]), all = lerp(partial, turnedO, turned);
        s.age = (age + partial) * (lady == GATHERER ? 1 : lady == WEAVER ? 1.07f : .94f) + lady * 91;
        s.lit = clamp(l * l * (3 - 2 * l) + .30f * all * (1 - l));
        s.seen = smooth(0, 1, lerp(partial, thereO[lady], there[lady])) * fade;
        s.dragX = lerp(partial, dragO[lady][0], drag[lady][0]);
        s.dragY = lerp(partial, dragO[lady][1], drag[lady][1]);
        s.dragZ = lerp(partial, dragO[lady][2], drag[lady][2]);
        s.pulse = Math.max(lerp(partial, pulseO[lady], pulse[lady]), all * .8f);
        s.done = lady == lead ? done : 0;
        s.of = Math.max(1, of);
        s.round = lerp(partial, roundO, round);
        s.detail = detail;
        s.world = world;
        return s;
    }

    /** The lead right now has this much of the light, 0..1 (for what lights the ground). */
    float litNow(int lady, float partial) { return lerp(partial, litO[lady], lit[lady]); }

    /**
     * What of her the viewer is shown: she is never in the way. (cx, cy, cz): the camera. Whoever is near her sees through her. For the bearer
     * looking at their own back she thins out where she stands between the camera and them.
     */
    static float shown(double[] her, double cx, double cy, double cz, boolean bearersOwnCamera, double bx, double by, double bz) {
        double dx = her[0] - cx, dz = her[2] - cz, flat = Math.sqrt(dx * dx + dz * dz), high = cy - her[1];
        double over = high < 0 ? -high : high > 2.8 ? high - 2.8 : 0, near = Math.sqrt(flat * flat + over * over);
        float fade = smooth(.55f, 1.9f, (float) near);
        if (!bearersOwnCamera) return fade;
        // how far beside the line from the camera to the bearer's middle she stands, and whether before them
        double tx = bx - cx, tz = bz - cz, length = Math.sqrt(tx * tx + tz * tz);
        if (length < .5) return fade;
        double along = (dx * tx + dz * tz) / length, beside = Math.abs(dx * tz - dz * tx) / length;
        if (along >= length) return fade;
        // a camera above looks over them
        float steep = smooth(1.2f, 2.6f, (float) ((cy - by - 1.6) / length * 2.2));
        return fade * lerp(steep, lerp(smooth(.25f, 1.15f, (float) beside), .12f, .62f), 1);
    }

    /** Moves the mesh to her: +z ahead of her, +x her left, her feet at 0. */
    static void stand(LiveMesh mesh, double[] her, double cx, double cy, double cz) {
        mesh.push().move(her[0] - cx, her[1] - cy, her[2] - cz).turnY((float) -her[3]).size((float) her[4]);
    }

    private static float wrap(float degrees) {
        float d = degrees % 360;
        return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
    }
}
