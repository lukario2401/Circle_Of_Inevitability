package net.lukario.circleofinevitability.structure;

import com.mojang.serialization.MapCodec;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The places in the world. How to add one (no code needed for most): docs/STRUCTURES.md.
 *
 *   SiteStructure    one building out of one file
 *   MazeStructure    many small files put together to a maze with an entrance and an end
 *   Spots            who and what appears at the markers inside the files
 */
public final class ModStructures {

    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, CircleOfInevitability.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, CircleOfInevitability.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends LootItemFunction>> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, CircleOfInevitability.MOD_ID);

    public static final RegistryObject<StructureType<SiteStructure>> SITE = TYPES.register("site", () -> () -> SiteStructure.CODEC);
    public static final RegistryObject<StructureType<MazeStructure>> MAZE = TYPES.register("maze", () -> () -> MazeStructure.CODEC);

    public static final RegistryObject<StructurePieceType> TEMPLATE_PIECE = PIECES.register("template", () -> (StructurePieceType) TemplatePiece::new);
    public static final RegistryObject<StructurePieceType> GROUND_PIECE = PIECES.register("ground", () -> (StructurePieceType) (context, tag) -> new GroundPiece(tag));

    static {
        LOOT_FUNCTIONS.register("random_characteristic", () -> RandomCharacteristic.CODEC);
    }

    private ModStructures() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, path);
    }

    public static void register(BusGroup bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        LOOT_FUNCTIONS.register(bus);
        StructureEntities.ENTITIES.register(bus);
        StructureGameTests.FUNCTIONS.register(bus);
    }
}
