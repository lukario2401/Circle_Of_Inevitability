package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The traits a Beyonder Characteristic gives a weapon at the quench, each with its drawback, and resonance with the
 * holder's own Pathway. Spirit Forge, part 5: STUB. SpiritWeapons calls these, only while the weapon is awake.
 */
public final class Tempers {
    private Tempers() {}

    /** After a hit landed. 'dealt' is what it was hit for. */
    public static void onHit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon, float dealt) {}
    /** Every tick it is awake in the main hand. */
    public static void onTick(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {}
    /** It fell asleep, was put away or its holder is gone: take back whatever onTick gave. */
    public static void onEnd(ServerPlayer player) {}
    /** The whole hit is multiplied by this. */
    public static float damageFactor(ServerPlayer player, LivingEntity target, ForgedWeapon weapon) { return 1f; }
    /** Blocks of reach on top of the weapon's own. Server and client. */
    public static float reachBonus(Player player, ForgedWeapon weapon) { return 0f; }
    /** What a hit's cost is multiplied by (resonance: .75). */
    public static float costFactor(Player player, ForgedWeapon weapon) { return 1f; }
}
