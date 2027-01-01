package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;

/** Step 3: the glowing blade is quenched here (BasinBlockEntity). */
public final class SpiritBasinBlock extends StationBlock {

    private static final MapCodec<SpiritBasinBlock> CODEC = simpleCodec(SpiritBasinBlock::new);

    public SpiritBasinBlock(Properties properties) { super(Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(1, 4, 1, 3, 14, 15),
            Block.box(13, 4, 1, 15, 14, 15), Block.box(3, 4, 1, 13, 14, 3), Block.box(3, 4, 13, 13, 14, 15)), properties); }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BasinBlockEntity(pos, state); }
}
