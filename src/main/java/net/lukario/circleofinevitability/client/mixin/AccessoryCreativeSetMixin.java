package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** In creative the client says what is in which slot, and the server takes it for slots 1 to 45 only: up to the last accessory slot. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class AccessoryCreativeSetMixin {
    @ModifyConstant(method = "handleSetCreativeModeSlot", constant = @Constant(intValue = 45))
    private int coi$accessorySlotsToo(int last) {
        return Accessories.FIRST_MENU_SLOT + Accessories.SLOTS.size() - 1;
    }
}
