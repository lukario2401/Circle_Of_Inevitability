package net.lukario.circleofinevitability.item.artifacts.uniqueness;

/**
 * A boon or downside that belongs to one mode of its uniqueness (one phase of The Unbroken Circle) and works only there.
 *
 * Any boon or downside can be bound from outside, with no code of its own:
 *   .boon(new WingsBoon("Wings of Redemption", 3, .9).onlyInMode(PROCESS))        // boons/InModeBoon
 *   .drawback(new SomeDrawback(...).onlyInMode(END))                                // drawbacks/InModeDrawback
 *
 * One that needs its mode inside (it marks the mode beginning in turned(), or acts in two modes) asks
 *   if (!OnlyInMode.in(w, mode)) return;                 // EVERY (-1): every mode
 * and says which mode it belongs to by implementing Bound, so a tooltip can name the phase (OnlyInMode.of).
 */
public final class OnlyInMode {
    /** Every mode: what a boon or downside not bound to one belongs to. */
    public static final int EVERY = -1;

    private OnlyInMode() {}

    /** A boon or downside that belongs to one mode (EVERY: all of them). */
    public interface Bound {
        int mode();
    }

    /** True when 'mode' is EVERY or the uniqueness is in 'mode' now. */
    public static boolean in(Wielder w, int mode) {
        return at(w.corruptionLevel(), mode);
    }

    /** True when 'mode' is EVERY or 'level' (a mode index, Wielder.corruptionLevel) is 'mode'. */
    public static boolean at(int level, int mode) {
        return mode < 0 || level == mode;
    }

    /**
     * The boon or downside a mode binding wraps (itself if none), for what goes by its class: the tooltip line it
     * reveals is named after the inner one (Wielder.reveal(this)).
     */
    public static Object unwrap(Object power) {
        if (power instanceof net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.InModeBoon boon) return unwrap(boon.inner());
        if (power instanceof net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.InModeDrawback drawback) return unwrap(drawback.inner());
        return power;
    }

    /** The mode a boon or downside belongs to (a Bound's mode), or EVERY. */
    public static int of(Object power) {
        return power instanceof Bound bound ? bound.mode() : EVERY;
    }
}
