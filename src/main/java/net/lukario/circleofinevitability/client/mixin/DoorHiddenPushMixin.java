package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.lukario.circleofinevitability.status.NoPush;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A walker in the Door's Spirit World (item/artifacts/door/DoorHidden) neither pushes nor is pushed by other bodies:
 * they walk through crowds, and nobody sees cows shoved aside by nothing. Runs on both sides (a player moves their
 * own body on their client). require = 0: if the game renames these, the Spirit World only loses this nicety.
 * Any other body status/NoPush names (a Chaos Mist bearer turned to white mist) is let through crowds the same way.
 */
@Mixin(LivingEntity.class)
abstract class DoorHiddenPushMixin {
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true, require = 0)
    private void coi$doorHiddenNotPushable(CallbackInfoReturnable<Boolean> cir) {
        if (DoorHidden.isHidden((LivingEntity) (Object) this) || NoPush.applies((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true, require = 0)
    private void coi$doorHiddenPushesNothing(CallbackInfo ci) {
        if (DoorHidden.isHidden((LivingEntity) (Object) this) || NoPush.applies((LivingEntity) (Object) this)) ci.cancel();
    }
}
