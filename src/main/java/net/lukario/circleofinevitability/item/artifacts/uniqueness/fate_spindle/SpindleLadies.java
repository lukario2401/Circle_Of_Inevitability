package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.world.entity.player.Player;

/**
 * The three women behind the bearer of the unsealed Fate Spindle, as looks. Server side: it only says that they are there and who
 * leads; client/fate_spindle/Ladies* draws them, cloth and hair moving at the frame rate, for everyone who can see the bearer.
 *
 *   SpindleLadies.stand(player)                    // they come up behind them
 *   SpindleLadies.leads(player, lady, round)       // she steps forward and is lit (0 gatherer, 1 weaver, 2 judge); round 0..5: her halo
 *   SpindleLadies.works(player, lady, done, of)    // a bead, a hand's breadth of cloth, a notch in the knife: 'done' of 'of', and a flash
 *   SpindleLadies.roundTurns(player, round)        // all three are lit for a moment
 *   SpindleLadies.leave(player)                    // they fade
 *   SpindleLadies.clear(player)                    // everything that stays round them fades at once: women, river, laws, blade
 *
 * Never in the way: one who stands near a camera, or between the bearer's own camera and them, is thinned out; out of the bearer's own eyes
 * they are only seen at the edge of the view. Whoever is hidden (status/Concealment), invisible, or walking away unseen from a death that
 * was none shows nothing of all this until they are seen again.
 */
final class SpindleLadies {

    private SpindleLadies() {}

    static void stand(Player player) { SpindleAround.stand(player); }

    static void leave(Player player) { SpindleAround.leave(player); }

    static void leads(Player player, int lady, int round) { SpindleAround.leads(player, lady, round); }

    static void works(Player player, int lady, int done, int of) { SpindleAround.works(player, lady, done, of); }

    static void roundTurns(Player player, int round) { SpindleAround.roundTurns(player, round); }

    static void clear(Player player) { SpindleAround.clear(player); }
}
