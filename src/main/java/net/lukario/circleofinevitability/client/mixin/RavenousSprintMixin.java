package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.client.ClientPathwayData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Tail Devourer still sprints on an empty food bar (tail_devourer/TailDevourerHunger: Ravenous). The game asks this only on the
 * player's own client. require = 0: if the game renames it, only that sprint is lost.
 */
@Mixin(Player.class)
abstract class RavenousSprintMixin {
    @Inject(method = "hasEnoughFoodToDoExhaustiveManoeuvres", at = @At("HEAD"), cancellable = true, require = 0)
    private void coi$ravenousSprint(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == Minecraft.getInstance().player && ClientPathwayData.is("Tail Devourer")) cir.setReturnValue(true);
    }
}
