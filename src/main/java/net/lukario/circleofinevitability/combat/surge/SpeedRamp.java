package net.lukario.circleofinevitability.combat.surge;

/**
 * A level from 0 to 1 that climbs while something is kept up and sinks back while it is let go: the "speed up and up,
 * up to a cap" part of a surge, usable for anything that builds with time (a charge, a frenzy, a dash).
 *
 *   SpeedRamp ramp = new SpeedRamp(80, 40);          // 4 s from nothing to full, 2 s back down
 *   level = ramp.rise(level);                         // a tick of keeping it up
 *   level = ramp.fall(level);                         // a tick of easing off
 *   float speed = SpeedRamp.lerp(.6f, 1.1f, SpeedRamp.span(level, .35f, 1f));   // speed between two levels
 */
public record SpeedRamp(int riseTicks, int fallTicks) {

    public SpeedRamp {
        riseTicks = Math.max(1, riseTicks);
        fallTicks = Math.max(1, fallTicks);
    }

    /** One tick climbing toward 1. */
    public float rise(float level) {
        return Math.min(1f, level + 1f / riseTicks);
    }

    /** One tick sinking toward 0. */
    public float fall(float level) {
        return Math.max(0f, level - 1f / fallTicks);
    }

    /** Where 'level' sits between 'from' and 'to', as 0..1 (0 below from, 1 above to). */
    public static float span(float level, float from, float to) {
        if (to <= from) return level >= to ? 1f : 0f;
        return Math.clamp((level - from) / (to - from), 0f, 1f);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
