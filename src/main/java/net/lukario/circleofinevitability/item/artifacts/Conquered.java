package net.lukario.circleofinevitability.item.artifacts;

import net.minecraft.world.entity.player.Player;

/**
 * A player's sealed artifacts are Conquered: for a while their downsides are cancelled, the way a Red Priest makes a
 * Sealed Artifact enter a Conquered state (Conqueror: Conquer the Sealed). The powers still work.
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
        long until = player.level().getGameTime() + ticks;
        player.getPersistentData().putLong(UNTIL, Math.max(until, player.getPersistentData().getLongOr(UNTIL, 0L)));
    }

    public static boolean isConquered(Player player) {
        return ticksLeft(player) > 0;
    }

    public static int ticksLeft(Player player) {
        long left = player.getPersistentData().getLongOr(UNTIL, 0L) - player.level().getGameTime();
        if (left > 20L * 60 * 60) {                         // a clock from another world
            player.getPersistentData().remove(UNTIL);
            return 0;
        }
        return (int) Math.max(0, left);
    }

    public static void end(Player player) {
        player.getPersistentData().remove(UNTIL);
    }
}
