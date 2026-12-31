package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** What disasters do to the world, and the server's say in it (Config.darknessDisasters): blocks come back, stay broken, or never change at all. A new disaster uses these two. */
final class Broken {

    private Broken() {}

    /** These blocks go, for 'ticks' or for good. How many. */
    static int goes(LivingEntity you, ServerLevel sl, Collection<BlockPos> blocks, Vec3 middle, int ticks) {
        return switch (Config.darknessDisasters) {
            case NOTHING -> 0;
            case COME_BACK -> EatenBlocks.these(you, sl, blocks, middle, ticks);
            case STAY_BROKEN -> {
                if (!BlockAging.mayAge(you, sl)) yield 0;
                int many = 0;
                for (BlockPos pos : blocks) {
                    BlockState state = sl.getBlockState(pos);
                    if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(sl, pos) < 0 || you instanceof Player player && !sl.mayInteract(player, pos)) continue;
                    if (sl.destroyBlock(pos, false, you)) many++;
                }
                yield many;
            }
        };
    }

    /** Up to 'most' of the blocks that 'which' says yes to, somewhere within 'radius', wither by one stage. */
    static void withers(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int most, int tries, int ticks, Predicate<BlockState> which, Consumer<BlockPos> shows) {
        if (Config.darknessDisasters == Config.DisasterBlocks.NOTHING) return;
        BlockAging.sprinkle(you, sl, at, radius, most, tries, ticks, which.negate(), pos -> {
            if (Config.darknessDisasters == Config.DisasterBlocks.STAY_BROKEN) {
                BlockState dead = sl.getBlockState(pos);
                BlockAging.restore(sl, pos);
                sl.setBlock(pos, dead, Block.UPDATE_CLIENTS);
            }
            shows.accept(pos);
        });
    }
}
