package net.lukario.circleofinevitability.client.spirit_forge.station;

/** A number that runs after another one, so that what the server sends every few ticks glides on the screen. Plain Java, no game classes. */
final class Eased {
    private float value;
    private boolean set;

    /** Nearer to 'target': after 'slow' ticks about two thirds of the way are done. The first time, and after a long while, it is there at once. */
    float to(float target, float ticks, float slow) {
        value = !set || ticks > 40 ? target : value + (target - value) * (1 - (float) Math.exp(-ticks / slow));
        set = true;
        return value;
    }

    /** Evenly toward 'target', this much each tick. The first time it starts from 0. */
    float step(float target, float ticks, float each) {
        set = true;
        value = value < target ? Math.min(target, value + each * ticks) : Math.max(target, value - each * ticks);
        return value;
    }

    /** As if it had always been this. */
    void jump(float to) {
        value = to;
        set = true;
    }
}
