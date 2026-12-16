package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.ClientConcealment;
import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No sprint dust kicked up by someone this game doesn't draw (status/Concealment, the Door's Spirit World), so a
 * running ghost doesn't leave a trail. A walker still sees their own dust. require = 0: if the game renames this,
 * only the dust stays.
 */
@Mixin(Entity.class)
abstract class DoorHiddenSprintMixin {
    @Inject(method = "canSpawnSprintParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void coi$doorHiddenNoDust(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self == Minecraft.getInstance().player) return;
        if (ClientConcealment.isHidden(self.getId())
                || (DoorHidden.isHidden(self) && !DoorHidden.isHidden(Minecraft.getInstance().player)))
            cir.setReturnValue(false);
    }
}
