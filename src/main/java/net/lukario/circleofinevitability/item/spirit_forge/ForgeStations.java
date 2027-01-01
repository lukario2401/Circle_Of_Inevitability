package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Function;

/**
 * The crucible, the anvil, the basin and the awakening altar: spirit_crucible, spirit_anvil, spirit_basin, spirit_altar.
 * Spirit Forge, part 4: STUB, already called from ModItems, ModCreativeTabs and the mod's constructor.
 */
public final class ForgeStations {
    private ForgeStations() {}

    /** Blocks, block entities, anything with its own DeferredRegister. */
    public static void register(BusGroup modEventBus) {}
    /** The blocks' items and the billet. */
    public static void registerItems(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {}
    public static List<ItemStack> samples() { return List.of(); }
}
