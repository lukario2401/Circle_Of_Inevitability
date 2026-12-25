package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Downside 4, Everything decays.
 *  - Every FOOD_ROTS_SECONDS (a dormant second counts for half) one item of food on them turns to rotten flesh: one of a
 *    stack, chosen at random among the plain food of the game. Golden apples, food of this or another mod, and anything
 *    with a name or a mark of its own never rot (spoils).
 *  - In a fight, whatever durability their worn and held gear loses it loses GEAR_WEARS_MORE times again. That never
 *    breaks an item: it stops at the last point.
 */
public final class EverythingDecaysDrawback implements UniquenessDrawback {
    /** Seconds since food last rotted, in the glass's saved state. */
    static final String FOOD = "last_hourglass/food";

    /** An item in a slot and how worn it was a second ago. */
    private record Seen(ItemStack stack, int damage) {}

    private static final PlayerMap<Map<EquipmentSlot, Seen>> SEEN =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    @Override
    public Component describe() {
        return Component.literal("Everything decays: every " + HourglassTuning.FOOD_ROTS_SECONDS
                + " s a piece of food on you rots, and in a fight your gear wears out " + AgingDrawback.number(1 + HourglassTuning.GEAR_WEARS_MORE)
                + " times as fast, though it never breaks from that alone.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) {
            SEEN.remove(w.player());
            return;
        }
        double waited = w.state().getDoubleOr(FOOD, 0) + w.strength();
        if (waited >= HourglassTuning.FOOD_ROTS_SECONDS - 1e-6) {
            waited = 0;
            if (rotFood(w.player())) {
                w.reveal(this);
                HourglassFx.spoils(w.player());
            }
        }
        w.state().putDouble(FOOD, waited);
        if (wear(w.player(), HourglassTuning.GEAR_WEARS_MORE * w.strength())) w.reveal(this);
    }

    // =========================
    // Food
    // =========================

    /** Plain food of the game that can go bad. */
    static boolean spoils(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && !stack.is(Items.ROTTEN_FLESH)
                && !stack.is(Items.GOLDEN_APPLE) && !stack.is(Items.ENCHANTED_GOLDEN_APPLE)
                && !stack.has(DataComponents.CUSTOM_DATA) && !stack.has(DataComponents.CUSTOM_NAME)
                && "minecraft".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    /** One item of food on them rots. False if there is none that can. */
    static boolean rotFood(ServerPlayer player) {
        Inventory bag = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (spoils(stack) && !(player.isUsingItem() && player.getUseItem() == stack)) slots.add(i);
        }
        if (slots.isEmpty()) return false;
        int slot = slots.get(player.getRandom().nextInt(slots.size()));
        ItemStack rotten = new ItemStack(Items.ROTTEN_FLESH), food = bag.getItem(slot);
        if (food.getCount() <= 1) {
            bag.setItem(slot, rotten);
            return true;
        }
        food.shrink(1);
        if (!bag.add(rotten)) player.drop(rotten, false);
        return true;
    }

    // =========================
    // Gear
    // =========================

    /** What their gear lost since the last look, 'more' times again if they are in a fight. True if any did. */
    static boolean wear(ServerPlayer player, float more) {
        Map<EquipmentSlot, Seen> seen = SEEN.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(EquipmentSlot.class));
        boolean fighting = HourglassFoes.inFight(player), worn = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) {
                seen.remove(slot);
                continue;
            }
            Seen before = seen.get(slot);
            int damage = stack.getDamageValue();
            if (fighting && before != null && before.stack == stack && damage > before.damage) {      // the very same item, used
                float extra = (damage - before.damage) * more;
                int whole = (int) extra + (player.getRandom().nextFloat() < extra - (int) extra ? 1 : 0);
                int now = Math.min(stack.getMaxDamage() - 1, damage + whole);
                if (now > damage) {
                    stack.setDamageValue(now);
                    worn = true;
                }
            }
            seen.put(slot, new Seen(stack, stack.getDamageValue()));
        }
        return worn;
    }
}
