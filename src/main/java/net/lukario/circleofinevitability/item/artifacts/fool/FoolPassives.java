package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;

import java.util.List;

/**
 * The Fool's always-on powers (part 3 of fool/CONTRACT.md): Spirit Vision (Sequence 9), Clown Body (8), Underwater
 * Breathing (7) and Faceless (6). Part 1 registers them on the mask: for (UniquenessBoon b : FoolPassives.all()) .boon(b).
 * Each works only while the mask's powers work (worn, if part 1 makes it work only when worn) and from the level its
 * Sequence needs.
 */
public final class FoolPassives {
    public static final FoolSpiritVision SPIRIT_VISION = new FoolSpiritVision();
    public static final FoolClownBody CLOWN_BODY = new FoolClownBody();
    public static final FoolUnderwaterBreathing UNDERWATER_BREATHING = new FoolUnderwaterBreathing();
    public static final FoolFaceless FACELESS = new FoolFaceless();

    private FoolPassives() {}

    /** The four, weakest Sequence first: what part 1 registers. */
    public static List<UniquenessBoon> all() {
        return List.of(SPIRIT_VISION, CLOWN_BODY, UNDERWATER_BREATHING, FACELESS);
    }
}
