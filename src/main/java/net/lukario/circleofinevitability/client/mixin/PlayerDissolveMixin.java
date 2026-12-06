package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.surge.PlayerDissolve;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dissolving player (client/surge/PlayerDissolve) loses its parts after the model is posed. */
@Mixin(PlayerModel.class)
abstract class PlayerDissolveMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void coi$dissolve(AvatarRenderState state, CallbackInfo ci) {
        PlayerDissolve.hideParts((PlayerModel) (Object) this, state);
    }
}
