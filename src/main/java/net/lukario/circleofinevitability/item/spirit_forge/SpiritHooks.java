package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The one place where the weapons call the attack chains (part 3) and the tempers (part 5). A test can listen in:
 *
 *   SpiritHooks.Ear ear = (player, hook) -> ...;  SpiritHooks.EARS.add(ear);      // "swing", "hit", "temper hit", "temper tick", "temper end"
 */
final class SpiritHooks {

    @FunctionalInterface
    interface Ear { void heard(ServerPlayer player, String hook); }

    static final List<Ear> EARS = new CopyOnWriteArrayList<>();

    private SpiritHooks() {}

    private static void tell(ServerPlayer player, String hook) { for (Ear ear : EARS) ear.heard(player, hook); }

    static void swing(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {
        tell(player, "swing");
        AttackChains.onSwing(player, stack, weapon);
    }

    static void hit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon) {
        tell(player, "hit");
        AttackChains.onHit(player, target, stack, weapon);
    }

    /** The temper answers once the blow is over (within a tick): inside the damage event the target still has the health the blow is about to take. */
    static void temperHit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon, float dealt) {
        tell(player, "temper hit");
        Later.run(player.level(), 1, () -> {
            if (!player.isRemoved() && target.level() == player.level()) Tempers.onHit(player, target, stack, weapon, dealt);
        });
    }

    static void temperTick(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {
        tell(player, "temper tick");
        Tempers.onTick(player, stack, weapon);
    }

    static void temperEnd(ServerPlayer player) {
        tell(player, "temper end");
        Tempers.onEnd(player);
    }
}
