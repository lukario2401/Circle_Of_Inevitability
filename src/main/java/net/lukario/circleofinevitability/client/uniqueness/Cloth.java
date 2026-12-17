package net.lukario.circleofinevitability.client.uniqueness;

/**
 * A hanging strip of cloth (a cape, a coat tail, a banner on someone's back) that leans back as its wearer runs,
 * lifts when they fall, swings out to the side when they turn, and ripples a little all the time. Plain Java, no game
 * classes, so it can be tested without the game (tools/tests/WornLookTest.java).
 *
 *   Cloth cloth = new Cloth(6);                                       // six segments
 *   cloth.update(forward, side, vertical, turn);                      // once a tick, in the wearer's own frame
 *   float a = cloth.angle(i, partialTick);                            // how far segment i swings back, radians
 *   float s = cloth.sway(partialTick);                                // how far it swings sideways, radians
 *
 * update takes the wearer's movement this tick in blocks per tick, measured along the way their body faces
 * (forward), to their side (side) and up (vertical), and how far their body turned this tick in degrees (turn).
 * angle(i) is measured from hanging straight down toward the back: 0 hangs straight, PI/2 sticks straight out behind.
 * Each segment hangs at least MIN_ANGLE, so the cloth never swings into the body.
 *
 * The numbers suit a cape about a block and a half long; a stiffer or lighter cloth is new Cloth(n).stiffness(...).
 */
public final class Cloth {

    /** Hanging still, each segment leans back this much (radians): the cloth rests on the wearer's back. */
    public static final float REST_ANGLE = .06f;
    /** Never less than this (radians): the cloth never swings into the body. */
    public static final float MIN_ANGLE = .03f;
    /** Never more than this from running (radians). */
    public static final float MAX_RUN_LEAN = 1.25f;
    /** Never more than this from falling (radians). */
    public static final float MAX_FALL_LEAN = 1.45f;
    /** Lean per block per tick of forward speed (a sprint is about .28 blocks a tick). */
    public static final float RUN_GAIN = 3.4f;
    /** Lean per block per tick of falling speed. */
    public static final float FALL_GAIN = 1.6f;
    /** Rising (a jump) pulls the cloth down by this per block per tick. */
    public static final float RISE_GAIN = .8f;
    /** Sideways swing per block per tick of sideways speed, and per degree of body turn. */
    public static final float SIDE_GAIN = 1.1f, TURN_GAIN = .012f;
    /** Never more than this sideways (radians). */
    public static final float MAX_SWAY = .35f;
    /** The ripple: how big at rest, how much bigger per block per tick of speed, how fast (radians per tick). */
    public static final float FLUTTER = .035f, FLUTTER_GAIN = .5f, FLUTTER_SPEED = .11f, FLUTTER_SPEED_GAIN = 2.2f;
    /** How far the ripple lags from one segment to the next (radians). */
    public static final float WAVE_LAG = .75f;
    /** How much of the gap to its target the lean closes each tick (0..1): lower is heavier cloth. */
    public static final float STIFFNESS = .22f;

    private final int segments;
    private float stiffness = STIFFNESS;
    private float lean = REST_ANGLE, leanBefore = REST_ANGLE;
    private float sway, swayBefore;
    private float phase, phaseBefore;
    private float flutter = FLUTTER, flutterBefore = FLUTTER;

    public Cloth(int segments) {
        if (segments < 1) throw new IllegalArgumentException("A cloth needs at least one segment");
        this.segments = segments;
    }

    /** How much of the gap to its target lean it closes each tick, 0.01..1 (STIFFNESS by default). */
    public Cloth stiffness(float stiffness) {
        this.stiffness = clamp(stiffness, .01f, 1f);
        return this;
    }

    public int segments() {
        return segments;
    }

    /**
     * One tick of the wearer's movement: forward / side / vertical in blocks per tick along the way their body faces,
     * turn in degrees their body turned this tick. NaN or infinite input counts as standing still.
     */
    public void update(double forward, double side, double vertical, double turn) {
        forward = finite(forward);
        side = finite(side);
        vertical = finite(vertical);
        turn = finite(turn);
        leanBefore = lean;
        swayBefore = sway;
        phaseBefore = phase;
        flutterBefore = flutter;

        float run = clamp((float) forward * RUN_GAIN, -.05f, MAX_RUN_LEAN);
        float fall = vertical < 0 ? clamp((float) -vertical * FALL_GAIN, 0, MAX_FALL_LEAN) : -(float) vertical * RISE_GAIN;
        float target = clamp(REST_ANGLE + run + fall, MIN_ANGLE, Math.max(MAX_RUN_LEAN, MAX_FALL_LEAN));
        lean += (target - lean) * stiffness;

        float swayTarget = clamp((float) (-side * SIDE_GAIN + turn * TURN_GAIN), -MAX_SWAY, MAX_SWAY);
        sway += (swayTarget - sway) * stiffness;

        float speed = (float) Math.sqrt(forward * forward + side * side + vertical * vertical);
        float flutterTarget = FLUTTER + Math.min(.25f, speed * FLUTTER_GAIN);
        flutter += (flutterTarget - flutter) * stiffness;
        phase += FLUTTER_SPEED + speed * FLUTTER_SPEED_GAIN;
        if (phase > 1000f) {             // keep the float precise; the ripple is periodic in 2 PI
            float wrap = (float) (Math.PI * 2 * 100);
            phase -= wrap;
            phaseBefore -= wrap;
        }
    }

    /**
     * How far segment 'index' (0 at the top) swings back from hanging straight down, in radians, 'partialTick' of the
     * way from the last tick to this one. The lower segments swing further and ripple more, like real cloth.
     */
    public float angle(int index, float partialTick) {
        int i = Math.clamp(index, 0, segments - 1);
        float t = clamp(partialTick, 0, 1);
        float down = segments == 1 ? 1f : i / (float) (segments - 1);
        float l = leanBefore + (lean - leanBefore) * t;
        float f = flutterBefore + (flutter - flutterBefore) * t;
        float p = phaseBefore + (phase - phaseBefore) * t;
        float a = l * (.6f + .4f * down) + (float) Math.sin(p - i * WAVE_LAG) * f * (.3f + .7f * down);
        return Math.max(MIN_ANGLE, a);
    }

    /** How far the cloth swings sideways, radians (positive: toward the wearer's left as seen from behind). */
    public float sway(float partialTick) {
        float t = clamp(partialTick, 0, 1);
        return swayBefore + (sway - swayBefore) * t;
    }

    private static double finite(double v) {
        return Double.isFinite(v) ? v : 0;
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }
}
