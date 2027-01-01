package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.world.entity.player.Player;

/**
 * A Paragon of Sequence 6 or stronger at the forge: slower cooling, one extra mistake in each minigame, never Crude.
 * Spirit Forge, part 5: STUB. Part 4 asks it.
 */
public final class Craftsman {
    private Craftsman() {}
    public static boolean helps(Player player) { return false; }
    /** What the speed of cooling is multiplied by. */
    public static float coolingFactor(Player player) { return 1f; }
    public static int extraMistakes(Player player) { return 0; }
    /** The quality this player ends up with. */
    public static Quality atLeast(Player player, Quality made) { return made; }
}
