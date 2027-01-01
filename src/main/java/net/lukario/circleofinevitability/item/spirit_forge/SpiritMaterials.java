package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Spirit shards and ingots, one of each for every Sequence: spirit_shard_9 .. 0, spirit_ingot_9 .. 0. Spirit Forge, part 5: STUB
 * (drops, recipes, tooltips, blueprint and book items to come).
 */
public final class SpiritMaterials {
    /** By Sequence: get(0) is Sequence 0. */
    public static final List<RegistryObject<Item>> SHARDS = new ArrayList<>(), INGOTS = new ArrayList<>();

    private SpiritMaterials() {}

    public static void registerItems(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (int sequence = 0; sequence <= 9; sequence++) {
            String shard = "spirit_shard_" + sequence, ingot = "spirit_ingot_" + sequence;
            SHARDS.add(items.register(shard, () -> new Item(properties.apply(shard).rarity(Rarity.UNCOMMON))));
            INGOTS.add(items.register(ingot, () -> new Item(properties.apply(ingot).rarity(Rarity.RARE))));
        }
    }

    public static ItemStack shard(int sequence) { return new ItemStack(SHARDS.get(sequence).get()); }
    public static ItemStack ingot(int sequence) { return new ItemStack(INGOTS.get(sequence).get()); }

    /** The Sequence of a spirit ingot, or -1. */
    public static int ingotSequence(ItemStack stack) {
        for (int sequence = 0; sequence < INGOTS.size(); sequence++) if (stack.is(INGOTS.get(sequence).get())) return sequence;
        return -1;
    }

    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (int sequence = 9; sequence >= 0; sequence--) all.add(shard(sequence));
        for (int sequence = 9; sequence >= 0; sequence--) all.add(ingot(sequence));
        return all;
    }
}
