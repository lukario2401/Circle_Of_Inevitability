package net.lukario.circleofinevitability.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * What a building stands on. Its box starts at the building's lowest layer above ground, so the game shapes the land to that height
 * ("terrain_adaptation" of the structure). Where the land still falls away, it fills up under every block of that layer.
 */
public final class GroundPiece extends StructurePiece {

    /** How deep a foundation goes at most. */
    private static final int DEEPEST = 16;

    private final boolean fill;

    public GroundPiece(BoundingBox box, boolean fill) {
        super(ModStructures.GROUND_PIECE.get(), 0, box);
        this.fill = fill;
    }

    public GroundPiece(CompoundTag tag) {
        super(ModStructures.GROUND_PIECE.get(), tag);
        fill = tag.getBooleanOr("Fill", false);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putBoolean("Fill", fill);
    }

    /** After the building itself: each block of its lowest layer goes on downwards until it meets the ground. */
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        if (!fill) return;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(chunk.minX(), boundingBox.minX()); x <= Math.min(chunk.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(chunk.minZ(), boundingBox.minZ()); z <= Math.min(chunk.maxZ(), boundingBox.maxZ()); z++) {
                BlockState above = level.getBlockState(at.set(x, boundingBox.minY(), z));
                if (above.isAir() || !above.getFluidState().isEmpty() || !above.isCollisionShapeFullBlock(level, at)) continue;
                BlockState under = above.is(Blocks.GRASS_BLOCK) || above.is(Blocks.PODZOL) || above.is(Blocks.COARSE_DIRT) ? Blocks.DIRT.defaultBlockState()
                        : above.is(Blocks.SAND) ? Blocks.SANDSTONE.defaultBlockState() : above.is(Blocks.GRAVEL) ? Blocks.COBBLESTONE.defaultBlockState() : above;
                for (int d = 1; d <= DEEPEST; d++) {
                    at.set(x, boundingBox.minY() - d, z);
                    BlockState there = level.getBlockState(at);
                    if (!there.isAir() && there.getFluidState().isEmpty() && !there.canBeReplaced()) break;
                    level.setBlock(at, under, 2);
                }
            }
        }
    }
}
