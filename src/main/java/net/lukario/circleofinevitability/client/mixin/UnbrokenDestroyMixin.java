package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.combat.Unbroken;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What an ability or a creature destroys (combat/Unbroken). */
@Mixin(Level.class)
abstract class UnbrokenDestroyMixin {
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"))
    private void coi$destroys(BlockPos pos, boolean drops, Entity breaker, int limit, CallbackInfoReturnable<Boolean> info) {
        if ((Object) this instanceof ServerLevel sl) Unbroken.broke(sl, pos, sl.getBlockState(pos), breaker);
    }
}
