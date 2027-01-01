package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Step 3: the glowing blade is quenched here (BasinBlockEntity). */
public final class SpiritBasinBlock extends StationBlock {

    private static final MapCodec<SpiritBasinBlock> CODEC = simpleCodec(SpiritBasinBlock::new);

    public SpiritBasinBlock(Properties properties) {
        super(properties, new double[]{0, 0, 0, 16, 4, 16}, new double[]{.5, 4, .5, 15.5, 13.7, 3}, new double[]{.5, 4, 13, 15.5, 13.7, 15.5},
                new double[]{.5, 4, 3, 3, 13.7, 13}, new double[]{13, 4, 3, 15.5, 13.7, 13});
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BasinBlockEntity(pos, state); }
}
