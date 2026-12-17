package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;

/**
 * A Fool power that belongs to one Sequence of the Fool Pathway (wiki numbering, 9 weakest .. 0). It works from the
 * corruption level that the uniqueness holding it asks of an ability of that Sequence (Uniqueness.requiredLevel), so
 * it follows whatever gate part 1 declares; minLevel() gives the standard meter's answer for tooltips and guides.
 */
public abstract class FoolPassive implements UniquenessBoon {
    private final int sequence;

    protected FoolPassive(int sequence) {
        this.sequence = sequence;
    }

    /** Its Sequence on the Fool Pathway (9 .. 0). */
    public int sequence() {
        return sequence;
    }

    @Override
    public int minLevel() {
        return StandardMeter.gate(sequence);
    }

    @Override
    public boolean worksFor(Wielder wielder) {
        return wielder.empowered() && wielder.corruptionLevel() >= wielder.uniqueness().requiredLevel(sequence)
                && wielder.uniqueness().inForm(this, wielder);
    }
}
