package net.lukario.circleofinevitability.client.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Held in a crouch by combat/BodyPose, you see yourself crouch too: the game goes by the sneak key alone for your own body. */
@Mixin(LocalPlayer.class)
abstract class HeldPoseMixin {
    @Inject(method = "isCrouching", at = @At("HEAD"), cancellable = true)
    private void coi$heldInACrouch(CallbackInfoReturnable<Boolean> callback) {
        if (((LocalPlayer) (Object) this).getForcedPose() == Pose.CROUCHING) callback.setReturnValue(true);
    }
}
