package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DamageWeb;

/**
 * Whether the harm that is landing right now is an echo of something else and not a blow of its own: what a DamageLink
 * or a DamageWeb hands on, what a weave of fate does when it comes true (FateWeave), and whatever you deal inside
 * PassedOn.run. A rule that answers a blow with more harm asks this first, so that two such rules can never feed each
 * other round and round:
 *
 *   PassedOn.run(() -> Spells.strike(player, other, amount));       // this harm is an echo
 *   if (PassedOn.now()) return;                                     // in a damage event, or in "each of my blows does X"
 *
 * It holds for everything that happens while that harm is landing, so also for what the harm sets off at once (thorns,
 * a death). What waits and lands later (Later, FiledDamage) has to be run in it again when it lands.
 *
 * Server only. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class PassedOn {

    private static int depth;

    private PassedOn() {}

    /** Whatever harm 'action' does is an echo. */
    public static void run(Runnable action) {
        depth++;
        try {
            action.run();
        } finally {
            depth--;
        }
    }

    /** True while the harm that is landing is an echo of something else. */
    public static boolean now() {
        return depth > 0 || DamageLink.isPassing() || DamageWeb.isPassing();
    }
}
