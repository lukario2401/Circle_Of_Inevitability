package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Step 2: the billet gets its shape here (AnvilBlockEntity). */
public final class SpiritAnvilBlock extends StationBlock {

    private static final MapCodec<SpiritAnvilBlock> CODEC = simpleCodec(SpiritAnvilBlock::new);

    public SpiritAnvilBlock(Properties properties) {
        super(properties, new double[]{1.2, 0, 1.2, 14.8, 5.8, 14.8}, new double[]{4, 5.8, 4, 12, 10.7, 10.2}, new double[]{.6, 10.7, 1.4, 15.4, 14, 12.6});
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AnvilBlockEntity(pos, state); }
}
