package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Each weapon's own chain of attacks. Spirit Forge, part 3: STUB. SpiritWeapons calls these, asleep and awake. */
public final class AttackChains {
    private AttackChains() {}

    /** A swing began, whether or not it will hit. */
    public static void onSwing(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {}
    /** A charged hit of the main hand landed on 'target' (the one aimed at, not those swept along). */
    public static void onHit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon) {}
    /** What this step of the chain multiplies the hit by; asked once, just before the hit. */
    public static float damageFactor(ServerPlayer player, LivingEntity target, ForgedWeapon weapon) { return 1f; }
}
