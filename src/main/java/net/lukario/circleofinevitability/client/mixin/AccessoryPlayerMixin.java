package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.item.accessory.AccessoryContainer;
import net.lukario.circleofinevitability.item.accessory.AccessoryHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every player has accessory slots (item/accessory/Accessories): kept, saved and dropped like the inventory. */
@Mixin(Player.class)
abstract class AccessoryPlayerMixin implements AccessoryHolder {

    @Unique private static final String COI$ACCESSORIES = "circle_of_inevitability:accessories";
    /** Made when first asked for: the inventory menu wants it while the player is still being built. No initializer here, it would wipe it. */
    @Unique private AccessoryContainer coi$accessories;

    @Override
    public AccessoryContainer coi$accessories() {
        if (coi$accessories == null) coi$accessories = new AccessoryContainer();
        return coi$accessories;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void coi$saveAccessories(ValueOutput output, CallbackInfo ci) {
        coi$accessories().save(output.child(COI$ACCESSORIES));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void coi$loadAccessories(ValueInput input, CallbackInfo ci) {
        coi$accessories().load(input.childOrEmpty(COI$ACCESSORIES));
    }

    /** Where the inventory is dropped, so keepInventory and everything that keeps it keeps these too. */
    @Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
    private void coi$dropAccessories(ServerLevel level, CallbackInfo ci) {
        for (ItemStack stack : coi$accessories().removeAllItems()) ((Player) (Object) this).drop(stack, true, false);
    }
}
