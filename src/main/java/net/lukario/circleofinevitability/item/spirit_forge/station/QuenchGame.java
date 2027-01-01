package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;

/**
 * The quench: steam pulls the blade to the side, it tips further by itself the more it leans, and the smith's turning head holds it
 * straight. x is left and right, y forward and back (only from Sequence 6 up). At 1 it cracks. Plain numbers, one tick at a time.
 */
public final class QuenchGame {

    public enum Event { NONE, DONE, SPARED, CRACKED }

    public boolean running;
    public int age, spared;
    public float x, y;
    /** Of |lean|, over all ticks. */
    public float sum;
    public long seed;

    public void start(long seed) {
        running = true;
        this.seed = seed;
        age = spared = 0;
        x = y = sum = 0;
    }

    public void stop() { running = false; }

    public static float length(int sequence) { return ForgeTuning.at(sequence, ForgeTuning.QUENCH_WEAK, ForgeTuning.QUENCH_STRONG); }
    public float progress(int sequence) { return running ? ForgeTuning.clamp(age / length(sequence)) : 0; }
    public float lean() { return (float) Math.sqrt(x * x + y * y); }
    public float score() { return age == 0 ? 0 : ForgeTuning.clamp(1 - ForgeTuning.LEAN_COSTS * sum / age); }

    /**
     * Smooth, -1 to 1, as often to one side as to the other: three waves whose lengths never meet again. It begins with a
     * firm pull to one side, so that a blade nobody holds always falls (not always in the hands of a Paragon, for whom it pulls less).
     */
    static float pull(long seed, int axis, int tick) {
        double side = (seed >> 3 & 1) == axis % 2 ? 1 : -1, slow = part(seed, axis), quick = part(seed, axis + 2), quickest = part(seed, axis + 4);
        return (float) (side * (.5 * Math.cos(tick * .038 - slow * .5) + .3 * Math.sin(tick * (.1 + .03 * quick) + quick) + .2 * Math.sin(tick * (.17 + .05 * quickest) + quickest)));
    }
    /** 0 to 1, another one for each 'which'. */
    private static double part(long seed, int which) { return Math.floorMod(seed * 31 + which * 7919L ^ seed >>> 17, 1009L) / 1009.0; }

    /** What one turn of the head counts for, in degrees: none when it jumps (a teleport). */
    public static float turned(float degrees) {
        float turn = degrees % 360;
        if (turn > 180) turn -= 360;
        if (turn < -180) turn += 360;
        return Math.abs(turn) > ForgeTuning.MOST_TURN ? 0 : turn;
    }

    /** @param yaw,pitch how far the smith's head turned since the last tick, in degrees; help: of the smith's pathway (SmithHelp) */
    public Event tick(int sequence, float yaw, float pitch, float help) {
        if (!running) return Event.NONE;
        float ease = Math.min(1, age / (float) ForgeTuning.QUENCH_EASE);
        float pull = ForgeTuning.at(sequence, ForgeTuning.PULL_WEAK, ForgeTuning.PULL_STRONG) * SmithHelp.pull(help) * ease;
        float tips = ForgeTuning.at(sequence, ForgeTuning.TIPS_WEAK, ForgeTuning.TIPS_STRONG) * SmithHelp.tips(help) * ease;
        x += pull * pull(seed, 0, age) + tips * x + turned(yaw) * ForgeTuning.TURN;
        if (sequence <= ForgeTuning.PITCH_FROM) y += pull * pull(seed, 1, age) + tips * y + turned(pitch) * ForgeTuning.TURN;
        age++;
        float lean = lean();
        sum += Math.min(1, lean);
        if (lean >= 1) {
            if (spared >= SmithHelp.extraMistakes(help)) return Event.CRACKED;
            spared++;
            x = y = 0;
            return Event.SPARED;
        }
        return age >= length(sequence) ? Event.DONE : Event.NONE;
    }
}
