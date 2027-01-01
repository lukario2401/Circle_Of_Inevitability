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

    public SpiritCrucibleBlock(Properties properties) { super(properties, new double[]{2, 0, 2, 14, 9, 14}, new double[]{3, 9, 3, 13, 15, 13}); }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CrucibleBlockEntity(pos, state); }
}
