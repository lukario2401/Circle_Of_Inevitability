package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.revolver.RevolverClient;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The arm that holds a revolver points where its holder looks after a shot, and both arms work at it during a reload (client/revolver/RevolverClient). */
@Mixin(PlayerModel.class)
abstract class RevolverPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void coi$revolverArms(AvatarRenderState state, CallbackInfo ci) {
        RevolverClient.pose((PlayerModel) (Object) this, state);
    }
}
