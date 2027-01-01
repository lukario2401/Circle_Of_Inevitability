package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * The Paragon at the Spirit Forge. The rules:
 *  - Every Paragon, from Sequence 9 on, is helped in all four steps. How much goes by their Sequence and the ingot's (SmithHelp): the same
 *    is moderate, a weaker ingot a lot, a stronger one a little. The steps from 5 to 4 and from 1 to 0 weigh as much as three others.
 *  - On an ingot of their own Sequence or a weaker one nothing is ever lost, whatever goes wrong: it costs score, and is tried again.
 *  - Only a Paragon may quench a blade with a Beyonder Characteristic, and its Sequence must be the ingot's.
 *  - Their work is never Crude unless the ingot is more than one step above them.
 * The stations ask it through ForgeHooks, on the server (a client does not know it). Spirit Forge, part 5.
 */
public final class Craftsman {

    public static final String PATHWAY = "Paragon";
    /** A Paragon's work is never worse than this... */
    public static Quality WORST = Quality.SOUND;
    /** ...while the ingot is no more than so many weighted steps above them. */
    public static double WORST_WITHIN = 1;

    private Craftsman() {}

    public static boolean isParagon(@Nullable Player player) { return player != null && PATHWAY.equals(SoulCore.getPathway(player)); }

    /** 0 to 1 for SmithHelp: 0 for anybody else, and while there is no ingot (-1). */
    public static float help(@Nullable Player player, int ingot) {
        return ingot < 0 || !isParagon(player) ? 0 : SmithHelp.help(SequenceGap.weighted(SoulCore.getSequence(player), ingot));
    }

    /** Nothing this player works on is lost: a Paragon as strong as the ingot or stronger. */
    public static boolean protects(@Nullable Player player, int ingot) { return ingot >= 0 && isParagon(player) && SoulCore.getSequence(player) <= ingot; }

    /** May this player put a Characteristic of that Sequence into a blade of this one? */
    public static boolean mayTemper(@Nullable Player player, int characteristic, int ingot) { return characteristic == ingot && isParagon(player); }

    /** The quality this player ends up with. */
    public static Quality atLeast(@Nullable Player player, int ingot, Quality made) {
        return made.compareTo(WORST) < 0 && isParagon(player) && SequenceGap.weighted(SoulCore.getSequence(player), ingot) >= -WORST_WITHIN ? WORST : made;
    }
}
