package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.combat.Unbroken;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a fire is about to burn down (combat/Unbroken). */
@Mixin(FireBlock.class)
abstract class UnbrokenFireMixin {
    @Inject(method = "checkBurnOut", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;onCaughtFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private void coi$burnsDown(Level level, BlockPos pos, int chance, RandomSource random, int age, Direction face, CallbackInfo info) {
        if (level instanceof ServerLevel sl) Unbroken.broke(sl, pos, sl.getBlockState(pos), null);
    }
}
