package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A worn look (client/uniqueness/WornLook) hides the wearer's skin after the model is posed, and shows it again before
 * the next pose: one PlayerModel draws every player with that skin shape, so what one wearer hides must come back.
 */
@Mixin(PlayerModel.class)
abstract class WornLookModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("HEAD"))
    private void coi$wornLookShow(AvatarRenderState state, CallbackInfo ci) {
        WornLook.showParts((PlayerModel) (Object) this);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void coi$wornLookHide(AvatarRenderState state, CallbackInfo ci) {
        WornLook.hideParts((PlayerModel) (Object) this, state);
    }
}
