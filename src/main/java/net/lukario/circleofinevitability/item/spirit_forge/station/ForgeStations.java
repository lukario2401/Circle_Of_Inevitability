package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The four stations of the Spirit Forge, in the order they are used: spirit_crucible, spirit_anvil, spirit_basin, spirit_altar; and the
 * billet that goes from one to the next. Every number is in ForgeTuning, what they ask of other parts in ForgeHooks.
 */
public final class ForgeStations {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, CircleOfInevitability.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CircleOfInevitability.MOD_ID);

    public static final RegistryObject<SpiritCrucibleBlock> CRUCIBLE = BLOCKS.register("spirit_crucible", () -> new SpiritCrucibleBlock(properties("spirit_crucible", SoundType.DEEPSLATE)));
    public static final RegistryObject<SpiritAnvilBlock> ANVIL = BLOCKS.register("spirit_anvil", () -> new SpiritAnvilBlock(properties("spirit_anvil", SoundType.NETHERITE_BLOCK)));
    public static final RegistryObject<SpiritBasinBlock> BASIN = BLOCKS.register("spirit_basin", () -> new SpiritBasinBlock(properties("spirit_basin", SoundType.COPPER)));
    public static final RegistryObject<SpiritAltarBlock> ALTAR = BLOCKS.register("spirit_altar", () -> new SpiritAltarBlock(properties("spirit_altar", SoundType.DEEPSLATE)));

    public static final RegistryObject<BlockEntityType<CrucibleBlockEntity>> CRUCIBLE_ENTITY =
            BLOCK_ENTITIES.register("spirit_crucible", () -> new BlockEntityType<>(CrucibleBlockEntity::new, Set.of(CRUCIBLE.get())));
    public static final RegistryObject<BlockEntityType<AnvilBlockEntity>> ANVIL_ENTITY =
            BLOCK_ENTITIES.register("spirit_anvil", () -> new BlockEntityType<>(AnvilBlockEntity::new, Set.of(ANVIL.get())));
    public static final RegistryObject<BlockEntityType<BasinBlockEntity>> BASIN_ENTITY =
            BLOCK_ENTITIES.register("spirit_basin", () -> new BlockEntityType<>(BasinBlockEntity::new, Set.of(BASIN.get())));
    public static final RegistryObject<BlockEntityType<AltarBlockEntity>> ALTAR_ENTITY =
            BLOCK_ENTITIES.register("spirit_altar", () -> new BlockEntityType<>(AltarBlockEntity::new, Set.of(ALTAR.get())));

    /** Set by registerItems. */
    public static RegistryObject<Item> BILLET;
    private static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    private ForgeStations() {}

    private static BlockBehaviour.Properties properties(String name, SoundType sound) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name)))
                .strength(3.5F, 6F).sound(sound).noOcclusion();
    }

    /** From the mod's constructor. */
    public static void register(BusGroup modEventBus) {
        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
    }

    /** From ModItems: the blocks' items and the billet. */
    public static void registerItems(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (RegistryObject<? extends Block> block : all()) {
            String name = block.getId().getPath();
            ITEMS.add(items.register(name, () -> new BlockItem(block.get(), properties.apply(name).useBlockDescriptionPrefix())));
        }
        BILLET = items.register("spirit_billet", () -> new BilletItem(properties.apply("spirit_billet").stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    public static List<RegistryObject<? extends Block>> all() { return List.of(CRUCIBLE, ANVIL, BASIN, ALTAR); }

    /** For the creative tab. */
    public static List<ItemStack> samples() { return ITEMS.stream().map(item -> new ItemStack(item.get())).toList(); }
}
