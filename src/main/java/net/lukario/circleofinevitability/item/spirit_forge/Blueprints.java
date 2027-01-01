package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Which weapons a player has learned to forge. Spirit Forge, part 5: STUB (everybody knows everything). */
public final class Blueprints {
    private Blueprints() {}
    public static boolean knows(Player player, WeaponType type) { return true; }
    public static void learn(ServerPlayer player, WeaponType type) {}
}
