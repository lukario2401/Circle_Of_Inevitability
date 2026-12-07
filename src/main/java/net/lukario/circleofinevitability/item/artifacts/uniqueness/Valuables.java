package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;

/**
 * Money, as the Black Emperor counts it: what bribes, tributes and prices are paid in. One "coin" is an emerald or a
 * gold ingot; a diamond is 3, a block of either is 9, a diamond block 27. Reusable by any uniqueness that asks a price.
 */
public final class Valuables {
    public static final Map<Item, Integer> VALUE = Map.of(
            Items.EMERALD, 1, Items.GOLD_INGOT, 1, Items.RAW_GOLD, 1, Items.DIAMOND, 3,
            Items.EMERALD_BLOCK, 9, Items.GOLD_BLOCK, 9, Items.DIAMOND_BLOCK, 27);

    private Valuables() {}

    /** Coins one item of this stack is worth (0: not money). */
    public static int value(ItemStack stack) {
        return stack.isEmpty() ? 0 : VALUE.getOrDefault(stack.getItem(), 0);
    }

    public static boolean is(ItemStack stack) {
        return value(stack) > 0;
    }

    /** Every coin the player carries. */
    public static int carried(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            total += value(stack) * stack.getCount();
        }
        return total;
    }

    /**
     * Takes 'coins' from the player, the smallest money first (an emerald before a diamond; change is not given back).
     * Returns how many coins they were short (0: paid in full).
     */
    public static int take(ServerPlayer player, int coins) {
        Inventory inventory = player.getInventory();
        while (coins > 0) {
            int best = -1, bestValue = Integer.MAX_VALUE;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                int value = value(inventory.getItem(i));
                if (value > 0 && value < bestValue) {
                    best = i;
                    bestValue = value;
                }
            }
            if (best < 0) break;
            inventory.getItem(best).shrink(1);
            coins -= bestValue;
        }
        inventory.setChanged();
        return Math.max(0, coins);
    }

    /** Takes up to 'coins' from one stack (a handful offered). Returns the coins taken. */
    public static int takeFrom(ItemStack stack, int coins) {
        int value = value(stack);
        if (value <= 0) return 0;
        int items = Math.min(stack.getCount(), (coins + value - 1) / value);
        stack.shrink(items);
        return items * value;
    }

    /**
     * Drops 'coins' worth of money at 'at' (a reward, a tax): diamonds for each 3 over 9, then emeralds and gold
     * ingots. Returns the item entities dropped.
     */
    public static java.util.List<net.minecraft.world.entity.item.ItemEntity> drop(net.minecraft.server.level.ServerLevel level,
                                                                                 net.minecraft.world.phys.Vec3 at, int coins) {
        java.util.List<net.minecraft.world.entity.item.ItemEntity> dropped = new java.util.ArrayList<>();
        int diamonds = coins > 9 ? (coins - 9) / 3 : 0;
        int rest = coins - diamonds * 3;
        int gold = rest / 2;
        put(level, at, new ItemStack(Items.DIAMOND, diamonds), dropped);
        put(level, at, new ItemStack(Items.GOLD_INGOT, gold), dropped);
        put(level, at, new ItemStack(Items.EMERALD, rest - gold), dropped);
        return dropped;
    }

    private static void put(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at, ItemStack stack,
                            java.util.List<net.minecraft.world.entity.item.ItemEntity> dropped) {
        if (stack.isEmpty()) return;
        var item = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y, at.z, stack);
        item.setDeltaMovement((level.getRandom().nextDouble() - .5) * .2, .25, (level.getRandom().nextDouble() - .5) * .2);
        level.addFreshEntity(item);
        dropped.add(item);
    }
}
