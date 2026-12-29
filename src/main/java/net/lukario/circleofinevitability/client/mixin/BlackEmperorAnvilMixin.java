package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLoopholes;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A Black Emperor's anvil (WorldLaw.TOO_EXPENSIVE, EXCLUSIVE). Both sides work the price out. */
@Mixin(AnvilMenu.class)
abstract class BlackEmperorAnvilMixin extends ItemCombinerMenu {
    private BlackEmperorAnvilMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slots) {
        super(type, id, inventory, access, slots);
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(JJJ)J"))
    private long coi$blackEmperorPrice(long price, long least, long most) {
        return Math.clamp(price, least, WorldLoopholes.finds(player, WorldLaw.TOO_EXPENSIVE) ? WorldLoopholes.LEVELS : most);
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
    private boolean coi$blackEmperorBoth(Holder<Enchantment> one, Holder<Enchantment> other) {
        return Enchantment.areCompatible(one, other) || WorldLoopholes.finds(player, WorldLaw.EXCLUSIVE);
    }
}
