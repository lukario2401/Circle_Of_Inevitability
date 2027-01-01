package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Step 1: metal and a spirit ingot are smelted here (CrucibleBlockEntity). */
public final class SpiritCrucibleBlock extends StationBlock {

    private static final MapCodec<SpiritCrucibleBlock> CODEC = simpleCodec(SpiritCrucibleBlock::new);

    public SpiritCrucibleBlock(Properties properties) { super(Block.box(1, 0, 1, 15, 15, 15), properties); }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CrucibleBlockEntity(pos, state); }
}
