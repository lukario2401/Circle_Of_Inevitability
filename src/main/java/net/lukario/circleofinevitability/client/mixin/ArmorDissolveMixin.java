package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.surge.PlayerDissolve;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The armor on a part a dissolving player (client/surge/PlayerDissolve) has lost goes with it. */
@Mixin(HumanoidArmorLayer.class)
abstract class ArmorDissolveMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void coi$dissolve(com.mojang.blaze3d.vertex.PoseStack poseStack,
                              net.minecraft.client.renderer.SubmitNodeCollector collector,
                              net.minecraft.world.item.ItemStack stack, EquipmentSlot slot, int light,
                              HumanoidRenderState state, CallbackInfo ci) {
        if (PlayerDissolve.hidesArmor(state, slot)) ci.cancel();
    }
}
