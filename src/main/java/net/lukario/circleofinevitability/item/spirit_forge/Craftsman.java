package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.world.entity.player.Player;

/**
 * A Paragon of Sequence 6 (Artisan) or stronger at the forge: slower cooling, one extra mistake in each minigame, never
 * Crude. The stations ask it, on the server (a client does not know it). Spirit Forge, part 5.
 */
public final class Craftsman {

    public static final String PATHWAY = "Paragon";
    public static int SEQUENCE = 6;
    /** What the speed of cooling is multiplied by for a craftsman. A first guess. */
    public static float COOLING = .7f;
    public static int EXTRA_MISTAKES = 1;
    /** A craftsman's work is never worse than this. */
    public static Quality WORST = Quality.SOUND;

    private Craftsman() {}

    public static boolean helps(Player player) {
        return player != null && PATHWAY.equals(SoulCore.getPathway(player)) && Beyonder.hasSequence(player, SEQUENCE);
    }
    /** What the speed of cooling is multiplied by. */
    public static float coolingFactor(Player player) { return helps(player) ? COOLING : 1f; }
    public static int extraMistakes(Player player) { return helps(player) ? EXTRA_MISTAKES : 0; }
    /** The quality this player ends up with. */
    public static Quality atLeast(Player player, Quality made) {
        return made.compareTo(WORST) < 0 && helps(player) ? WORST : made;
    }
}
