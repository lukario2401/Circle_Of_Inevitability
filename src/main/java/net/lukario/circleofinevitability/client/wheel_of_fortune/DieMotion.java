package net.lukario.circleofinevitability.client.wheel_of_fortune;

/**
 * How the Wheel of Fortune's die moves in the hand. Plain Java, no game classes (tools/tests/WheelOfFortuneDieTest).
 *
 * Idle: the face it last rolled stays on top while the die turns slowly about the vertical, wobbles a little and bobs.
 * Rolling: when it rolls (a roll packet, ClientDieRolls) it is tossed forward and up out of the hand (clear of the
 * fingers and the forearm, which hang above it) and spins hard about a tilted axis
 * that differs every roll, slowing down until it lands with the rolled face on top; then its pips flash and fade.
 *
 * Every time is in ticks of the same clock the renderer passes as 'age' (the holder's tickCount plus the partial tick).
 */
public final class DieMotion {

    /** How long a roll takes from the toss to landing (ticks). */
    public static final float ROLL_TICKS = 24;
    /** How long the pips flash after landing (ticks). */
    public static final float FLASH_TICKS = 14;
    /** How far the die spins during a roll (degrees; not whole turns, so the start never looks like the end). */
    public static final float SPIN_DEGREES = 1000;
    /** How far it is tossed during a roll at the top of the toss (pixels): forward (-z, away from the arm) and up. */
    public static final float HOP = 3.6f, HOP_UP = 1.4f;
    /** The idle turn about the vertical (degrees a tick). */
    public static final float IDLE_SPIN = 1.6f;
    /** The idle wobble (degrees) and how fast it goes (radians a tick). */
    public static final float WOBBLE = 11, WOBBLE_SPEED = .07f;
    /** The idle bob (pixels) and how fast it goes (radians a tick). */
    public static final float BOB = .3f, BOB_SPEED = .11f;

    /**
     * Where the die is this frame: its turn, how far it is lifted up and tossed forward (pixels), how strongly the
     * pips flash (0..1).
     */
    public record Pose(float[] turn, float lift, float forward, float flash, boolean rolling) {}

    private DieMotion() {}

    /**
     * The die's pose at 'age', showing 'face' (1..6) and, if it rolled at 'rollStart' (less than 0: never), the roll
     * toward it. 'seed' varies the spin axis between rolls and between holders.
     */
    public static Pose pose(float age, int face, float rollStart, int seed) {
        return pose(age, face, rollStart, seed, 1);
    }

    /** As pose(...), with the idle turn 'spinSpeed' times as fast (Frenzy: WheelOfFortuneFrenzy.spin). */
    public static Pose pose(float age, int face, float rollStart, int seed, float spinSpeed) {
        float[] rest = DieShape.rest(face);
        float[] spin = DieShape.axisAngle(0, 1, 0, age * IDLE_SPIN * spinSpeed % 360);
        float since = rollStart < 0 ? Float.MAX_VALUE : age - rollStart;
        float bob = BOB * (float) Math.sin(age * BOB_SPEED);

        if (since >= 0 && since < ROLL_TICKS) {
            float t = since / ROLL_TICKS;
            float eased = 1 - (1 - t) * (1 - t) * (1 - t);
            float[] axis = axis(seed);
            float[] tumble = DieShape.axisAngle(axis[0], axis[1], axis[2], SPIN_DEGREES * (1 - eased));
            float[] wobble = wobble(age, t);
            float arc = 4 * t * (1 - t);
            return new Pose(DieShape.mul(spin, DieShape.mul(wobble, DieShape.mul(tumble, rest))), HOP_UP * arc + bob * t,
                    HOP * arc, 0, true);
        }
        float flash = since < 0 ? 0 : Math.max(0, 1 - (since - ROLL_TICKS) / FLASH_TICKS);
        return new Pose(DieShape.mul(spin, DieShape.mul(wobble(age, 1), rest)), bob, 0, flash, false);
    }

    /** The small idle wobble, at 'strength' (0..1). */
    private static float[] wobble(float age, float strength) {
        float pitch = WOBBLE * strength * (float) Math.sin(age * WOBBLE_SPEED);
        float roll = WOBBLE * .7f * strength * (float) Math.sin(age * WOBBLE_SPEED * .8f + 1.3f);
        return DieShape.mul(DieShape.axisAngle(1, 0, 0, pitch), DieShape.axisAngle(0, 0, 1, roll));
    }

    /** A spin axis for this roll: tilted, round the vertical by the golden angle per seed. */
    static float[] axis(int seed) {
        double phi = seed * 2.39996323;
        return new float[]{(float) Math.cos(phi), .45f, (float) Math.sin(phi)};
    }
}
