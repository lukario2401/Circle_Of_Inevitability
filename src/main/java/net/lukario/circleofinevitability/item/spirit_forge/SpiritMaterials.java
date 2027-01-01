package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * What spirit weapons are made of: spirit_shard_9 .. 0, which Beyonder mobs rarely drop (SpiritShardDrops), and
 * spirit_ingot_9 .. 0, crafted from shards of one Sequence and one metal bar.
 *
 *   SpiritMaterials.ingot(7)                    // a stack of one
 *   SpiritMaterials.ingotSequence(stack)      // 9 .. 0, or -1 when it is none
 *   SpiritMaterials.dropChance(7)               // 1/9
 *
 * To change a number, change its line in ROWS; metal and shards are also in data/.../recipe/spirit_ingot_N.json (the game
 * test spirit_forge_material_recipes tells when they differ).
 */
public final class SpiritMaterials {

    private SpiritMaterials() {}

    /** One Sequence: how many shards make an ingot, and one kill in how many drops a shard. */
    public record Row(int sequence, int shards, int oneIn, Rarity rarity) {
        /** The bar an ingot of this Sequence is made with (IngotTier says which metal). */
        public Item metal() {
            return switch (IngotTier.of(sequence).metal()) {
                case IRON -> Items.IRON_INGOT;
                case DIAMOND -> Items.DIAMOND;
                case NETHERITE -> Items.NETHERITE_INGOT;
            };
        }
    }

    public static final List<Row> ROWS = List.of(
            new Row(9, 4, 5, Rarity.COMMON),
            new Row(8, 4, 7, Rarity.COMMON),
            new Row(7, 4, 9, Rarity.COMMON),
            new Row(6, 3, 11, Rarity.UNCOMMON),
            new Row(5, 3, 14, Rarity.UNCOMMON),
            new Row(4, 3, 18, Rarity.UNCOMMON),
            new Row(3, 2, 23, Rarity.RARE),
            new Row(2, 2, 30, Rarity.RARE),
            new Row(1, 1, 39, Rarity.RARE),
            new Row(0, 1, 50, Rarity.EPIC));

    /** By Sequence: get(0) is Sequence 0. */
    public static final List<RegistryObject<Item>> SHARDS = new ArrayList<>();
    public static final List<RegistryObject<Item>> INGOTS = new ArrayList<>();

    /** Once, from a static block in ModItems. */
    public static void registerItems(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (int sequence = 0; sequence <= 9; sequence++) {
            Row row = row(sequence);
            String shard = "spirit_shard_" + row.sequence();
            SHARDS.add(items.register(shard, () -> new Material(row.sequence(), false, properties.apply(shard).rarity(row.rarity()))));
            String ingot = "spirit_ingot_" + row.sequence();
            INGOTS.add(items.register(ingot, () -> {
                Item.Properties its = properties.apply(ingot).rarity(row.rarity());
                return new Material(row.sequence(), true, row.sequence() <= 3 ? its.fireResistant() : its);
            }));
        }
    }

    // ---- asking ('sequence' is always 9 .. 0)

    public static Row row(int sequence) {
        return ROWS.get(9 - sequence);
    }

    public static ItemStack shard(int sequence) {
        return new ItemStack(SHARDS.get(sequence).get());
    }

    public static ItemStack ingot(int sequence) {
        return new ItemStack(INGOTS.get(sequence).get());
    }

    /** How likely a Beyonder mob of that Sequence drops a shard when a player kills it (0 .. 1). */
    public static double dropChance(int sequence) {
        return 1.0 / row(sequence).oneIn();
    }

    /** Its Sequence, or -1 if it is no spirit shard. */
    public static int shardSequence(ItemStack stack) {
        return stack.getItem() instanceof Material material && !material.ingot ? material.sequence : -1;
    }

    /** Its Sequence, or -1 if it is no spirit ingot. */
    public static int ingotSequence(ItemStack stack) {
        return stack.getItem() instanceof Material material && material.ingot ? material.sequence : -1;
    }

    public static boolean isShard(ItemStack stack) {
        return shardSequence(stack) >= 0;
    }

    public static boolean isIngot(ItemStack stack) {
        return ingotSequence(stack) >= 0;
    }

    /** For the creative tab: shards, ingots, blueprints, books. */
    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (Row row : ROWS) all.add(shard(row.sequence()));
        for (Row row : ROWS) all.add(ingot(row.sequence()));
        Blueprints.ITEMS.values().forEach(item -> all.add(new ItemStack(item.get())));
        ForgingBooks.ITEMS.values().forEach(item -> all.add(new ItemStack(item.get())));
        return all;
    }

    /** A shard or an ingot: a plain item that knows its Sequence and tells it in its tooltip. */
    private static final class Material extends Item {
        private final int sequence;
        private final boolean ingot;

        private Material(int sequence, boolean ingot, Properties properties) {
            super(properties);
            this.sequence = sequence;
            this.ingot = ingot;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.translatable("tooltip.circle_of_inevitability." + (ingot ? "spirit_ingot" : "spirit_shard"), sequence)
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
