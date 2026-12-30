package net.lukario.circleofinevitability.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.common.world.PieceBeardifierModifier;

/** One structure file standing in the world, turned any way. The ground around it is GroundPiece's business. */
public final class TemplatePiece extends TemplateStructurePiece implements PieceBeardifierModifier {

    /** 'corner' is the lowest corner (north-west, bottom) of the space it fills, however it is turned. */
    public TemplatePiece(StructureTemplateManager templates, Identifier template, BlockPos corner, Rotation rotation) {
        super(ModStructures.TEMPLATE_PIECE.get(), 0, templates, template, template.toString(), settings(rotation),
                templates.getOrCreate(template).getZeroPositionWithTransform(corner, Mirror.NONE, rotation));
    }

    public TemplatePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.TEMPLATE_PIECE.get(), tag, context.structureTemplateManager(), id -> settings(tag.read("Rot", Rotation.LEGACY_CODEC).orElse(Rotation.NONE)));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.store("Rot", Rotation.LEGACY_CODEC, placeSettings.getRotation());
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos at, ServerLevelAccessor level, RandomSource random, BoundingBox chunk) {}

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }
}
