package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.MobBloodVialItem;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * What an item is worth to someone who takes bribes: the Chaos Mist's Under the Table (Contracts) prices every offer
 * with it, and any other power that asks "is this worth enough" can too (a tribute, a toll, a sacrifice). Shared helper
 * (docs/SPELL_KIT.md, "ItemWorth").
 *
 * One item's worth (perItem) adds up, never below 0:
 *  - its rarity (common 0.5, uncommon 3, rare 10, epic 25)
 *  - money (Valuables): 6 per coin, so an emerald is 6 and a diamond 18
 *  - Beyonder ingredients are worth most: a characteristic is 10 x (10 - Sequence)^2 (Sequence 9: 10, Sequence 5:
 *    250, Sequence 0: 1000); a vial of mob blood 15
 *  - enchantments, on the item or stored in a book: 4 per level (a curse takes 4 per level off)
 *  - food: 0.5 per point of nutrition
 *  - wear: a tool or armour piece is worth 1 per 100 durability it has left
 *  - a short list of prized things (a nether star 120, a totem 60, an elytra 100 ...: PRIZED)
 *  - and any rule added with addRule (another Pathway's treasures)
 *
 *   double w = ItemWorth.perItem(stack);          // one of them
 *   double all = ItemWorth.worth(stack);          // the whole stack
 *   int n = ItemWorth.countFor(stack, 40);        // how many of the stack make 40 (at most the stack)
 *   ItemWorth.tradeable(stack)                    // false for sealed artifacts and empty hands: they are never sold
 *
 * The numbers live in ChaosMistTuning (part 2 block) so the balance pass changes them in one place.
 */
public final class ItemWorth {

    /** Prized things, worth this much each on top of their rarity. */
    public static final Map<Item, Double> PRIZED = Map.ofEntries(
            Map.entry(Items.NETHER_STAR, 120.0), Map.entry(Items.DRAGON_EGG, 200.0), Map.entry(Items.ELYTRA, 100.0),
            Map.entry(Items.ENCHANTED_GOLDEN_APPLE, 80.0), Map.entry(Items.TOTEM_OF_UNDYING, 60.0),
            Map.entry(Items.HEART_OF_THE_SEA, 50.0), Map.entry(Items.NETHERITE_INGOT, 40.0), Map.entry(Items.TRIDENT, 40.0),
            Map.entry(Items.NETHERITE_SCRAP, 10.0), Map.entry(Items.GOLDEN_APPLE, 12.0), Map.entry(Items.ECHO_SHARD, 8.0),
            Map.entry(Items.GHAST_TEAR, 6.0), Map.entry(Items.ENDER_PEARL, 3.0), Map.entry(Items.BLAZE_ROD, 3.0),
            Map.entry(Items.EXPERIENCE_BOTTLE, 3.0), Map.entry(Items.AMETHYST_SHARD, 1.0), Map.entry(Items.LAPIS_LAZULI, 1.0));

    private static final List<ToDoubleFunction<ItemStack>> RULES = new ArrayList<>();

    private ItemWorth() {}

    /** Adds worth of your own: returns extra worth for one item of the stack (0 for items it does not know). */
    public static void addRule(ToDoubleFunction<ItemStack> rule) {
        RULES.add(rule);
    }

    /** False for an empty hand and for sealed artifacts (Uniquenesses included): nobody may be paid with them. */
    public static boolean tradeable(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof SealedArtifactItem);
    }

    /** What one item of this stack is worth (0 for an empty or untradeable stack). */
    public static double perItem(ItemStack stack) {
        if (!tradeable(stack)) return 0;
        double worth = rarity(stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON));
        worth += Valuables.value(stack) * ChaosMistTuning.WORTH_PER_COIN;

        BeyonderCharacteristic characteristic = stack.get(ModDataComponents.CHARACTERISTIC.get());
        if (characteristic != null) worth += characteristicWorth(characteristic.sequence());
        if (stack.getItem() instanceof MobBloodVialItem) worth += ChaosMistTuning.WORTH_BLOOD_VIAL;

        worth += enchantments(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        worth += enchantments(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY));

        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) worth += food.nutrition() * ChaosMistTuning.WORTH_PER_NUTRITION;

        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
            int left = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
            worth += left * ChaosMistTuning.WORTH_PER_DURABILITY;
        }

        worth += PRIZED.getOrDefault(stack.getItem(), 0.0);
        for (ToDoubleFunction<ItemStack> rule : RULES) worth += rule.applyAsDouble(stack);
        return Math.max(0, worth);
    }

    /** What the whole stack is worth. */
    public static double worth(ItemStack stack) {
        return perItem(stack) * Math.max(0, stack.getCount());
    }

    /** What 'count' items of this stack would be worth (count is not limited to the stack's size). */
    public static double worth(ItemStack stack, int count) {
        return perItem(stack) * Math.max(0, count);
    }

    /**
     * How many items of the stack it takes to be worth at least 'wanted': at least 1, at most the whole stack (which may
     * still fall short). 0 when the stack is worth nothing.
     */
    public static int countFor(ItemStack stack, double wanted) {
        return countFor(perItem(stack), stack.getCount(), wanted);
    }

    /** countFor with the numbers given (pure: for tests and for Contracts.decide). */
    public static int countFor(double perItem, int have, double wanted) {
        if (perItem <= 0 || have <= 0) return 0;
        int need = (int) Math.ceil(wanted / perItem - 1.0E-9);
        return Math.clamp(need, 1, have);
    }

    /** A Beyonder characteristic of this Sequence (9 weakest .. 0 strongest). */
    public static double characteristicWorth(int sequence) {
        int step = 10 - Math.clamp(sequence, 0, 9);
        return ChaosMistTuning.WORTH_PER_CHARACTERISTIC_STEP * step * step;
    }

    public static double rarity(Rarity rarity) {
        if (rarity == Rarity.EPIC) return ChaosMistTuning.WORTH_EPIC;
        if (rarity == Rarity.RARE) return ChaosMistTuning.WORTH_RARE;
        if (rarity == Rarity.UNCOMMON) return ChaosMistTuning.WORTH_UNCOMMON;
        return ChaosMistTuning.WORTH_COMMON;
    }

    private static double enchantments(ItemEnchantments enchantments) {
        if (enchantments.isEmpty()) return 0;
        double worth = 0;
        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int level = entry.getIntValue();
            worth += (enchantment.is(EnchantmentTags.CURSE) ? -1 : 1) * level * ChaosMistTuning.WORTH_PER_ENCHANT_LEVEL;
        }
        return worth;
    }
}
