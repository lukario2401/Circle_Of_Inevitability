package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A worn look (client/uniqueness/WornLook) that hides armour leaves out every slot but its own. */
@Mixin(HumanoidArmorLayer.class)
abstract class WornLookArmorMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void coi$wornLook(com.mojang.blaze3d.vertex.PoseStack poseStack,
                              net.minecraft.client.renderer.SubmitNodeCollector collector,
                              net.minecraft.world.item.ItemStack stack, EquipmentSlot slot, int light,
                              HumanoidRenderState state, CallbackInfo ci) {
        if (WornLook.hidesArmor(state, slot)) ci.cancel();
    }
}
