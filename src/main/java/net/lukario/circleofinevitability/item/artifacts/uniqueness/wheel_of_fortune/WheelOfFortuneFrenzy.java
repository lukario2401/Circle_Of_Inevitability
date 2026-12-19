package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * Frenzy (luka, 2026-12-19): a mode of the die, switched on the R wheel (4). In Frenzy the die rolls
 * WheelOfFortuneTuning.FRENZY_SPEED times as fast (every 2 s instead of 10), turns that much faster in the hand, and Cast
 * has no wait. The price comes by itself: Can't Stop Rolling's Hex creeps in with every roll, so five times as fast too.
 *
 * The switch is kept on the die's stack (custom_data "wheel_of_fortune_frenzy"), so it stays with the die when it is
 * dropped or traded, and every client (the holder's and the watchers') knows it without a packet. Server and client.
 */
public final class WheelOfFortuneFrenzy {
    /** The custom_data key on the die's stack. */
    public static final String KEY = "wheel_of_fortune_frenzy";

    private WheelOfFortuneFrenzy() {}

    /** True if this die is in Frenzy. */
    public static boolean on(@Nullable ItemStack stack) {
        if (stack == null || !WheelOfFortune.isDie(stack)) return false;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr(KEY, false);
    }

    /** True if a die on this player (held first, then anywhere on them) is in Frenzy. Client and server. */
    public static boolean on(@Nullable Player player) {
        if (player == null) return false;
        ItemStack die = die(player);
        return die != null && on(die);
    }

    /** The die that counts for 'player': the one in the main hand, then the off hand, then the first in the inventory. */
    public static @Nullable ItemStack die(Player player) {
        if (WheelOfFortune.isDie(player.getMainHandItem())) return player.getMainHandItem();
        if (WheelOfFortune.isDie(player.getOffhandItem())) return player.getOffhandItem();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (WheelOfFortune.isDie(inventory.getItem(i))) return inventory.getItem(i);
        return null;
    }

    /** Puts this die in or out of Frenzy. */
    public static void set(ItemStack stack, boolean frenzy) {
        if (!WheelOfFortune.isDie(stack)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (frenzy) tag.putBoolean(KEY, true);
            else tag.remove(KEY);
        });
    }

    /** R wheel, 4: switches the player's die. Returns the new state (false too when they have no die). */
    public static boolean toggle(ServerPlayer player) {
        ItemStack die = die(player);
        if (die == null) return false;
        boolean now = !on(die);
        set(die, now);
        player.sendOverlayMessage(Component.literal(now
                ? "Frenzy: the die spins " + WheelOfFortuneTuning.FRENZY_SPEED + "x faster and Cast has no wait."
                : "The die calms down."));
        WheelOfFortuneWheelFx.frenzy(player, now);
        return now;
    }

    /** How fast the die turns in the hand: FRENZY_SPEED in Frenzy, 1 otherwise. */
    public static float spin(@Nullable ItemStack stack) {
        return on(stack) ? Math.max(1, WheelOfFortuneTuning.FRENZY_SPEED) : 1;
    }
}
