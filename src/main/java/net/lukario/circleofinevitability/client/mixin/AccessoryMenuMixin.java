package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.item.accessory.AccessorySlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The accessory slots, after vanilla's own in the player's inventory, and shift clicking into and out of them. */
@Mixin(InventoryMenu.class)
abstract class AccessoryMenuMixin extends AbstractContainerMenu {

    private AccessoryMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void coi$accessorySlots(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        for (int i = 0; i < Accessories.SLOTS.size(); i++) addSlot(new AccessorySlot(owner, i));
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void coi$quickMoveAccessory(Player player, int index, CallbackInfoReturnable<ItemStack> callback) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || index < 9) return;
        ItemStack stack = slot.getItem(), before = stack.copy();
        boolean moved = false;
        if (slot instanceof AccessorySlot) {
            moved = moveItemStackTo(stack, 9, 45, false);
        } else {
            for (int i = 0; i < Accessories.SLOTS.size() && !moved; i++) {
                int at = Accessories.FIRST_MENU_SLOT + i;
                if (slots.get(at).mayPlace(stack) && !slots.get(at).hasItem()) moved = moveItemStackTo(stack, at, at + 1, false);
            }
            if (!moved) return;             // no accessory, or its slot is taken: vanilla's way
        }
        if (moved) {
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, before);
            else slot.setChanged();
            slot.onTake(player, stack);
        }
        callback.setReturnValue(ItemStack.EMPTY);       // one accessory at a time: never "again until it is empty"
    }
}
