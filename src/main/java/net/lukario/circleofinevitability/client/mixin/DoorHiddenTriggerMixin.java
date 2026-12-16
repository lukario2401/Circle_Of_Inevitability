package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pressure plates and tripwires don't feel a walker in the Door's Spirit World (item/artifacts/door/DoorHidden).
 * require = 0: if the game renames this, the Spirit World only loses this nicety.
 */
@Mixin(Entity.class)
abstract class DoorHiddenTriggerMixin {
    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true, require = 0)
    private void coi$doorHiddenIgnoresTriggers(CallbackInfoReturnable<Boolean> cir) {
        if (DoorHidden.isHidden((Entity) (Object) this)) cir.setReturnValue(true);
    }
}
