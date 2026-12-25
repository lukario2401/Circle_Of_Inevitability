package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Judge's blade in the bearer's hand while she leads, as a look: threads out of the spindle wind round the arm that strikes and are a blade
 * (client/fate_spindle/Blade*). It is always in the main hand, for that is the one that strikes: bare, it grows out of the fist; over a weapon
 * the threads wind up it and the blade begins where it ends; the spindle itself becomes its guard. Server side.
 *
 *   SpindleBladeLook.inHand(player)          // it grows; it stays until away
 *   SpindleBladeLook.swings(player, foe)     // a blow with it: its edge is red for a moment. The swing itself is the game's own
 *   SpindleBladeLook.away(player)            // it goes back into the thread
 */
final class SpindleBladeLook {

    private SpindleBladeLook() {}

    static void inHand(Player player) { SpindleAround.blade(player, true); }

    static void swings(Player player, LivingEntity foe) { SpindleAround.bladeSwings(player); }

    static void away(Player player) { SpindleAround.blade(player, false); }
}
