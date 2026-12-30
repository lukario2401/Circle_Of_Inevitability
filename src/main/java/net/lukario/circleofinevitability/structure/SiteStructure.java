package net.lukario.circleofinevitability.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.combat.Weighted;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * A building that is one structure file, cellar and all: data/.../worldgen/structure/NAME.json with "type": "circle_of_inevitability:site".
 *
 *   "templates": [ { "template": "circle_of_inevitability:ritual_site/stone_circle", "weight": 2, "sink": 1 } ]
 *                    one of them is chosen each time. sink: how many layers of the file lie in the ground (1: only its floor).
 *                    Next to "stands_on": "sea": how many of its layers are at or under the water's surface.
 *   "stands_on"      "ground" (above the sea, the usual), "shore" (may be partly in the water), "sea" (at the water's height)
 *   "max_slope"      it is not built where the land under it differs by more than this (6)
 */
public final class SiteStructure extends Structure {

    public enum StandsOn implements StringRepresentable {
        GROUND("ground"), SHORE("shore"), SEA("sea");

        static final Codec<StandsOn> CODEC = StringRepresentable.fromEnum(StandsOn::values);
        private final String name;

        StandsOn(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public record Choice(Identifier template, int weight, int sink) {
        static final Codec<Choice> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("template").forGetter(Choice::template),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Choice::weight),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("sink", 1).forGetter(Choice::sink)
        ).apply(i, Choice::new));
    }

    public static final MapCodec<SiteStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            ExtraCodecs.nonEmptyList(Choice.CODEC.listOf()).fieldOf("templates").forGetter(s -> s.templates),
            StandsOn.CODEC.optionalFieldOf("stands_on", StandsOn.GROUND).forGetter(s -> s.standsOn),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("max_slope", 6).forGetter(s -> s.maxSlope)
    ).apply(i, SiteStructure::new));

    private final List<Choice> templates;
    private final StandsOn standsOn;
    private final int maxSlope;

    public SiteStructure(StructureSettings settings, List<Choice> templates, StandsOn standsOn, int maxSlope) {
        super(settings);
        this.templates = templates;
        this.standsOn = standsOn;
        this.maxSlope = maxSlope;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Choice choice = Weighted.pick(templates, Choice::weight, context.random()::nextInt);
        Rotation rotation = Rotation.getRandom(context.random());
        Vec3i size = context.structureTemplateManager().getOrCreate(choice.template).getSize(rotation);
        BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
        int x = middle.getX() - size.getX() / 2, z = middle.getZ() - size.getZ() / 2;
        int sea = context.chunkGenerator().getSeaLevel(), ground = sea - 1;           // the top layer of water
        if (standsOn != StandsOn.SEA) {
            int[] land = heights(context, x, z, size.getX(), size.getZ());
            int lowest = standsOn == StandsOn.GROUND ? sea - 1 : sea - 5;
            if (!byCommand(context) && (land[land.length - 1] - land[0] > maxSlope || land[0] < lowest)) return Optional.empty();
            ground = land[land.length / 2];
            ground = Math.max(ground, standsOn == StandsOn.SHORE ? sea - 2 : sea - 1);      // by command also in the middle of the sea: never at its bottom
        }
        BlockPos corner = new BlockPos(x, ground - choice.sink + 1, z);
        int floor = ground;
        return Optional.of(new GenerationStub(new BlockPos(middle.getX(), ground, middle.getZ()), pieces -> {
            pieces.addPiece(new TemplatePiece(context.structureTemplateManager(), choice.template, corner, rotation));
            if (standsOn != StandsOn.SEA)
                pieces.addPiece(new GroundPiece(new BoundingBox(corner.getX(), floor, corner.getZ(), corner.getX() + size.getX() - 1,
                        Math.max(floor + 1, corner.getY() + size.getY() - 1), corner.getZ() + size.getZ() - 1), true));
        }));
    }

    /** The land's height at nine points under a building, lowest first. */
    static int[] heights(GenerationContext context, int x, int z, int width, int depth) {
        int[] found = new int[9];
        for (int i = 0; i < 9; i++)
            found[i] = context.chunkGenerator().getFirstOccupiedHeight(x + (width - 1) * (i % 3) / 2, z + (depth - 1) * (i / 3) / 2, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState());
        Arrays.sort(found);
        return found;
    }

    /** /place structure lets every biome pass, even the void: then it is built whatever the land is like. */
    static boolean byCommand(GenerationContext context) {
        return context.registryAccess().lookupOrThrow(Registries.BIOME).get(Biomes.THE_VOID).map(context.validBiome()::test).orElse(false);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SITE.get();
    }
}
