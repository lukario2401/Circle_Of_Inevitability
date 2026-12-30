package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.item.accessory.AccessorySlot;
import net.lukario.circleofinevitability.client.accessory.AccessoryPanel;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The creative inventory lays out every slot by its number: the accessory slots go to their panel, not over the hotbar. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class AccessoryCreativeScreenMixin {
    private static final String COI$WRAPPER = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V";

    @ModifyArg(method = "selectTab", at = @At(value = "INVOKE", target = COI$WRAPPER), index = 2)
    private int coi$accessoryX(Slot target, int index, int x, int y) {
        return target instanceof AccessorySlot ? AccessorySlot.x(target.getContainerSlot()) : x;
    }

    @ModifyArg(method = "selectTab", at = @At(value = "INVOKE", target = COI$WRAPPER), index = 3)
    private int coi$accessoryY(Slot target, int index, int x, int y) {
        return target instanceof AccessorySlot ? AccessorySlot.y(target.getContainerSlot(), AccessoryPanel.CREATIVE_CHEST_Y) : y;
    }
}
