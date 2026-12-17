package net.lukario.circleofinevitability.combat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Items a power spends from the inventory: paper for paper daggers and figurines, gold nuggets for a bribe, bone meal
 * for a growth spell. Every slot counts (main, hotbar, armour, off hand).
 *
 *   int paper = Supplies.count(player, Items.PAPER);
 *   if (Supplies.has(player, Items.PAPER, 3)) ...
 *   int took = Supplies.take(player, Items.PAPER, 3);   // how many it took (fewer when they had fewer)
 *
 * A creative player has as many as they like: has(...) is true for them when they carry at least one, and take(...)
 * reports the full count without removing anything.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Supplies {
    private Supplies() {}

    /** How many of 'item' the player carries, in every slot. */
    public static int count(Player player, Item item) {
        int total = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    /** True when they carry at least 'amount' (a creative player: at least one). */
    public static boolean has(Player player, Item item, int amount) {
        int have = count(player, item);
        return player.isCreative() ? have > 0 : have >= amount;
    }

    /**
     * Takes up to 'amount' of 'item', from the hotbar onward, and returns how many it took (0 when they carry none).
     * A creative player loses nothing, and the answer is 'amount' when they carry any.
     */
    public static int take(Player player, Item item, int amount) {
        if (amount <= 0) return 0;
        if (player.isCreative()) return count(player, item) > 0 ? amount : 0;
        int left = amount;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !stack.is(item)) continue;
            int used = Math.min(left, stack.getCount());
            stack.shrink(used);
            left -= used;
        }
        if (left < amount) inventory.setChanged();
        return amount - left;
    }
}
