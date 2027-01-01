package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Step 4: the blade is awakened here (AltarBlockEntity). */
public final class SpiritAltarBlock extends StationBlock {

    private static final MapCodec<SpiritAltarBlock> CODEC = simpleCodec(SpiritAltarBlock::new);

    public SpiritAltarBlock(Properties properties) { super(properties, new double[]{0, 0, 0, 16, 13, 16}); }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AltarBlockEntity(pos, state); }
}
