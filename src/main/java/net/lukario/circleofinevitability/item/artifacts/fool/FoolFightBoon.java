package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;

/**
 * What the Fool's fight tricks share: each belongs to one Sequence of the Fool pathway and opens at the
 * level Fool.gate asks for that Sequence (always, the mask has no meter). The default worksFor (empowered, at that level, in form) does the rest.
 */
abstract class FoolFightBoon implements UniquenessBoon {
    /** The Fool pathway Sequence this trick belongs to (9 weakest .. 0). */
    abstract int sequence();

    @Override
    public int minLevel() {
        return Fool.gate(sequence());
    }
}
