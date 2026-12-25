package net.lukario.circleofinevitability.client.last_hourglass;

import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape.Look;

/**
 * How one holder's Last Hourglass gets from one look to the next. Plain Java, no game classes
 * (tools/tests/LastHourglassShapeTest).
 *
 * The stack only says which Hour it is and whether the glass is broken, being sealed, or the end is running
 * (HourglassLook); target(...) turns that into a look, and step(...), called every frame, eases toward it:
 *   - The sand sinks to its new level over a couple of seconds; it falls faster while there is a way to go.
 *   - The glass bursts like a spring let go: a little too far, then back. While it is being sealed the shards draw
 *     half way in, slowly; once it is sealed they snap home.
 *   - Embers kindle and die slowly; the fall of the sand never jumps, whatever its speed does.
 * The first step, and one after a long time unseen, takes the target at once.
 */
public final class HourglassMotion {

    /**
     * How high the sand still stands above at each Hour (0 Morning, 1 Noon, 2 Dusk, 3 Midnight), of its full height. The
     * bulb narrows toward the neck, so this is all of the sand, then under half, then the last tenth, then none.
     */
    private static final float[] LEVELS = {1, .70f, .42f, 0};
    /** Sealed: nearly full, and rising and sinking by BREATH as if it breathed, at this speed (radians a tick). */
    public static final float SEALED_LEVEL = .94f, BREATH = .018f, BREATH_SPEED = .035f;
    /** How strongly the heap burns at Midnight, and while the end runs. */
    public static final float EMBER_MIDNIGHT = .85f, EMBER_RUNNING = 1;
    /** How fast the sand falls: sealed, broken, while the end runs. */
    public static final float FLOW_SEALED = 1, FLOW_FREE = 1.35f, FLOW_RUNNING = 4.5f;
    /** How far apart the shards still hang while the glass is being sealed. */
    public static final float BURST_SEALING = .42f;
    /** How fast each part goes toward its target (share of the way a tick). */
    private static final float LEVEL_SPEED = .055f, EMBER_SPEED = .04f, FLOW_SPEED = .12f, ASH_SPEED = .06f, SEALING_SPEED = .012f;
    /** The spring that throws the shards apart: its pull and its drag, a tick. */
    private static final float SPRING = .085f, DRAG = .34f, HOME_SPRING = .16f, HOME_DRAG = .62f;
    /** How far the sand falls in a tick at flow 1 (pixels). */
    private static final float FALL = .42f;
    /** After this many pixels (days of falling) the count starts over, so it never grows too big to be exact. */
    private static final float FORGOTTEN = 1.0E5f;
    /** Not seen for this long (ticks): it starts from the target again. */
    private static final float FORGET = 40;

    /** What it is easing toward. */
    public record Target(float level, float burst, float ember, float flow, float ash, boolean sealing) {}

    private float level, burst, speed, ember, flow, ash, fallen;
    private float seen = Float.NaN;

    /** The look for an Hour (0..3; anything else is Morning), broken or whole, being sealed, or with the end running. */
    public static Target target(int hour, boolean unsealed, boolean running, boolean sealing) {
        float left = unsealed ? LEVELS[hour < 0 || hour > 3 ? 0 : hour] : SEALED_LEVEL;
        float ember = running ? EMBER_RUNNING : unsealed && hour == 3 ? EMBER_MIDNIGHT : 0;
        float flow = running ? FLOW_RUNNING : unsealed ? FLOW_FREE : FLOW_SEALED;
        return new Target(left, unsealed ? sealing ? BURST_SEALING : 1 : 0, ember, flow, running ? 1 : 0, sealing);
    }

    /** The look 'target' settles in, without easing (previews, tests). */
    public static Look settled(Target target, float age) {
        return new Look(breathing(target.level(), target.burst(), age), target.burst(), target.ember(), target.flow(), target.ash(),
                age * FALL * target.flow());
    }

    /** This frame's look, on the way to 'target'. 'age' is the holder's clock in ticks (partial ticks too). */
    public Look step(float age, Target target) {
        float passed = age - seen;
        if (passed < 0 && passed > -1) passed = 0;              // drawn twice in one frame (your inventory shows you too)
        else seen = age;
        if (!(passed >= 0 && passed <= FORGET)) {                // never seen, long ago, or another life's clock
            level = target.level();
            burst = target.burst();
            speed = 0;
            ember = target.ember();
            flow = target.flow();
            ash = target.ash();
            passed = 0;
        }
        while (passed > 0) {                                    // small steps, so a slow frame moves it as far as many fast ones
            float dt = Math.min(.25f, passed);
            passed -= dt;
            float hurry = 6 * Math.max(0, level - target.level());
            level += (target.level() - level) * share(LEVEL_SPEED, dt);
            ember += (target.ember() - ember) * share(EMBER_SPEED, dt);
            flow += (target.flow() + hurry - flow) * share(FLOW_SPEED, dt);
            ash += (target.ash() - ash) * share(ASH_SPEED, dt);
            fallen += FALL * flow * dt;
            if (fallen > FORGOTTEN) fallen -= FORGOTTEN;
            if (target.sealing() && target.burst() > 0) {
                burst += (target.burst() - burst) * share(SEALING_SPEED, dt);
                speed = 0;
            } else {
                boolean home = target.burst() < burst && target.burst() == 0;
                speed += ((target.burst() - burst) * (home ? HOME_SPRING : SPRING) - speed * (home ? HOME_DRAG : DRAG)) * dt;
                burst += speed * dt;
                if (burst < 0) {
                    burst = 0;
                    speed = 0;
                }
                if (target.burst() == 0 && burst < .004f) burst = 0;
            }
        }
        return new Look(breathing(level, burst, age), burst, ember, flow, ash, fallen);
    }

    private static float share(float speed, float dt) {
        return 1 - (float) Math.pow(1 - speed, dt);
    }

    private static float breathing(float level, float burst, float age) {
        return burst > 0 ? level : level + BREATH * (float) Math.sin(age * BREATH_SPEED);
    }
}
