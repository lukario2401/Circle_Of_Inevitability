package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.InModeBoon;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A boon that stands for an ability of one Sequence opens when that Sequence opens: its minLevel() is the corruption
 * level its uniqueness's gate(...) asks for that Sequence. The boon need not name its uniqueness:
 *
 *   public static final int SEQUENCE = 7;
 *   @Override public int minLevel() { return SequenceGate.level(this, SEQUENCE); }
 *
 * level(boon, sequence) finds the uniqueness that holds the boon (declared with .boon(...), also inside onlyInMode)
 * and answers its requiredLevel(sequence); 0 (open from the start) while no uniqueness holds it. owner(boon) is that
 * uniqueness, or null. Found once and remembered (a uniqueness's boons never change after it is declared).
 */
public final class SequenceGate {

    private SequenceGate() {}

    private static final Map<UniquenessBoon, Uniqueness> OWNERS = new ConcurrentHashMap<>();

    /** The level index the uniqueness holding 'boon' needs for an ability of 'sequence' (0 when none holds it). */
    public static int level(UniquenessBoon boon, int sequence) {
        Uniqueness owner = owner(boon);
        return owner == null ? 0 : owner.requiredLevel(sequence);
    }

    /** The uniqueness that holds 'boon' among its boons (also wrapped in onlyInMode), or null. */
    public static @Nullable Uniqueness owner(UniquenessBoon boon) {
        Uniqueness known = OWNERS.get(boon);
        if (known != null) return known;
        for (Uniqueness uniqueness : Uniqueness.all()) {
            for (UniquenessBoon held : uniqueness.boons()) {
                if (held == boon || held instanceof InModeBoon bound && bound.inner() == boon) {
                    OWNERS.put(boon, uniqueness);
                    return uniqueness;
                }
            }
        }
        return null;                                            // not remembered: it may be declared later
    }
}
