package net.lukario.circleofinevitability.item.artifacts;

import net.minecraft.world.entity.player.Player;
import net.lukario.circleofinevitability.combat.Timers;

/**
 * A player's sealed artifacts are Conquered: for a while their downsides are cancelled, the way a Red Priest makes a
 * Sealed Artifact enter a Conquered state (Red Priest: Conquer the Sealed). The powers still work.
 *
 * Every downside already asks one question before it bites (Bearer.exempt for storing artifacts, Wielder.exempt for
 * Uniquenesses, MonocleItem.carriedTick); each of those also asks isConquered. A NEW SEALED ARTIFACT with downsides of
 * its own: skip them while Conquered.isConquered(player), and it can be conquered too.
 *
 *   Conquered.conquer(player, 20 * 60);    // a minute
 *   Conquered.isConquered(player)
 *   Conquered.ticksLeft(player)
 */
public final class Conquered {

    private static final String UNTIL = "sealed_conquered_until";   // game time

    private Conquered() {}

    public static void conquer(Player player, int ticks) {
        Timers.extend(player, UNTIL, ticks);                // never shortens a longer one
    }

    public static boolean isConquered(Player player) {
        return ticksLeft(player) > 0;
    }

    public static int ticksLeft(Player player) {
        int left = Timers.left(player, UNTIL);
        if (left > 20 * 60 * 60) {                          // a clock from another world
            Timers.clear(player, UNTIL);
            return 0;
        }
        return left;
    }

    public static void end(Player player) {
        Timers.clear(player, UNTIL);
    }
}
