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

    public SpiritAnvilBlock(Properties properties) { super(Block.box(1, 0, 3, 15, 14, 13), properties); }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AnvilBlockEntity(pos, state); }
}
