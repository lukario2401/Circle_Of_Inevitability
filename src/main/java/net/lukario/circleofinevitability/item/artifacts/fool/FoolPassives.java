package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;

import java.util.List;

/**
 * The Fool's always-on powers (part 3 of fool/CONTRACT.md): Spirit Vision (Sequence 9), Clown Body (8), Underwater
 * Breathing (7) and Faceless (6), registered on the mask in Fool.UNIQUENESS. Each works only while the mask is worn and
 * its Sequence's gate allows it (Fool.gate: always, the mask has no meter).
 */
public final class FoolPassives {
    public static final FoolSpiritVision SPIRIT_VISION = new FoolSpiritVision();
    public static final FoolClownBody CLOWN_BODY = new FoolClownBody();
    public static final FoolUnderwaterBreathing UNDERWATER_BREATHING = new FoolUnderwaterBreathing();
    public static final FoolFaceless FACELESS = new FoolFaceless();

    private FoolPassives() {}

    /** The four, weakest Sequence first. */
    public static List<UniquenessBoon> all() {
        return List.of(SPIRIT_VISION, CLOWN_BODY, UNDERWATER_BREATHING, FACELESS);
    }
}
