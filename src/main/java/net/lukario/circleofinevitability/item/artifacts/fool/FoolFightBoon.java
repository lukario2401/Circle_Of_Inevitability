package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;

/**
 * What the Fool's fight tricks share: each belongs to one Sequence of the Fool pathway and works from the corruption
 * level the Fool's meter asks for that Sequence. worksFor reads that level from the uniqueness that holds the boon
 * (Uniqueness.requiredLevel), so it is right whatever gate the Fool is given; minLevel (read by the tooltip, which has
 * no wielder to ask) assumes the standard meter's gate, which is the one the Fool uses.
 */
abstract class FoolFightBoon implements UniquenessBoon {
    /** The Fool pathway Sequence this trick belongs to (9 weakest .. 0). */
    abstract int sequence();

    @Override
    public int minLevel() {
        return StandardMeter.gate(sequence());
    }

    @Override
    public boolean worksFor(Wielder w) {
        return w.empowered() && w.corruptionLevel() >= w.uniqueness().requiredLevel(sequence()) && w.uniqueness().inForm(this, w);
    }
}
