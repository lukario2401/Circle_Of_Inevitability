package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * How The Last Hourglass looks: which Hour its sand stands at, whether its glass is broken, whether it is being sealed
 * again and whether Ragnarok is running. Server and client.
 *
 * The states live on the server and other players' games never see them, so the server paints them onto every hourglass a
 * player carries: twice a second by itself, and at once when a part calls mark(player) because something just changed. It
 * only touches a stack when what it shows changed. The stack keeps them in custom_model_data: float 0 = the Hour (0
 * Morning, 1 Noon, 2 Dusk, 3 Midnight), flag 0 = unsealed, flag 1 = Ragnarok is running, flag 2 = being sealed, flag 3 =
 * the heap burns (Midnight, or Ragnarok). client/last_hourglass/LastHourglassGear reads them for the hourglass in the
 * hand and eases from one look to the next; items/last_hourglass.json picks the icon and the 3D model by flags 3 and 0.
 *
 * Hooks gives the states (wired in HourglassWiring), so this class needs no other part to build. Until they are set every
 * hourglass is sealed and calm.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassLook {

    /** The Uniqueness's id (LastHourglass.ID). */
    public static final String ID = "last_hourglass";
    /** How often the server repaints the hourglasses a player carries (ticks), besides mark(player). */
    public static final int PAINT_EVERY = 10;
    /** The last Hour: Midnight. */
    public static final int MIDNIGHT = 3;

    private HourglassLook() {}

    // =========================
    // Hooks: what the other parts tell the look (set in HourglassWiring)
    // =========================

    /**
     *   HourglassLook.Hooks.UNSEALED = player -> LastHourglass.unsealed(player) || HourglassFx.isSealing(player);
     *   HourglassLook.Hooks.HOUR = player -> Hours.of(player).ordinal();
     *   HourglassLook.Hooks.RUNNING = HourglassRagnarok::running;
     *   HourglassLook.Hooks.SEALING = HourglassFx::isSealing;    // while the pieces drift back together
     *
     * A hook that throws counts as "no" (and is logged once), so a broken part never breaks the look.
     */
    public static final class Hooks {
        /** The Hour of the holder's fight: 0 Morning, 1 Noon, 2 Dusk, 3 Midnight. */
        public static ToIntFunction<Player> HOUR = player -> 0;
        /** True while the player's hourglass is unsealed (its glass broken). */
        public static Predicate<Player> UNSEALED = player -> false;
        /** True while the player's Ragnarok, small or great, is running. */
        public static Predicate<Player> RUNNING = player -> false;
        /** True while the player is sealing the hourglass again. */
        public static Predicate<Player> SEALING = player -> false;

        private static boolean warned;

        private Hooks() {}

        static int hour(Player player) {
            try {
                return kept(HOUR.applyAsInt(player));
            } catch (RuntimeException e) {
                warn(e);
                return 0;
            }
        }

        static boolean test(Predicate<Player> hook, Player player) {
            try {
                return hook.test(player);
            } catch (RuntimeException e) {
                warn(e);
                return false;
            }
        }

        private static void warn(RuntimeException e) {
            if (warned) return;
            warned = true;
            CircleOfInevitability.LOGGER.warn("Last Hourglass look: a hook failed, showing nothing for it", e);
        }
    }

    // ---- reading

    /** True for The Last Hourglass. */
    public static boolean isHourglass(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof UniquenessItem item
                && item.uniqueness() != null && ID.equals(item.uniqueness().id());
    }

    /** The Hour it shows, 0..3 (0 when never painted). */
    public static int hour(ItemStack stack) {
        CustomModelData data = data(stack);
        return data == null || data.floats().isEmpty() ? 0 : kept(Math.round(data.floats().get(0)));
    }

    /** True if its glass is broken. */
    public static boolean unsealed(ItemStack stack) {
        return flag(stack, 0);
    }

    /** True while it shows Ragnarok running. */
    public static boolean running(ItemStack stack) {
        return flag(stack, 1);
    }

    /** True while its shards draw together again. */
    public static boolean sealing(ItemStack stack) {
        return flag(stack, 2);
    }

    /** True while its heap burns: at Midnight, and while Ragnarok runs. */
    public static boolean burning(ItemStack stack) {
        return flag(stack, 3);
    }

    // ---- painting

    /** Shows these states on one hourglass; does nothing if it already shows them, or if it isn't one. */
    public static void paint(ItemStack stack, int hour, boolean unsealed, boolean running, boolean sealing) {
        if (!isHourglass(stack)) return;
        int shown = unsealed ? kept(hour) : 0;                  // whole glass knows no Hours
        List<Float> floats = List.of((float) shown);
        List<Boolean> flags = List.of(unsealed, running, unsealed && sealing, running || shown == MIDNIGHT);
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now == null ? !unsealed && !running : now.floats().equals(floats) && now.flags().equals(flags)) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(floats, flags, List.of(), List.of()));
    }

    /** Paints every hourglass 'player' carries with how things stand now (Hooks). Call it when something just changed. */
    public static void mark(Player player) {
        if (player == null) return;
        mark(player, Hooks.hour(player), Hooks.test(Hooks.UNSEALED, player), Hooks.test(Hooks.RUNNING, player),
                Hooks.test(Hooks.SEALING, player));
    }

    /** As mark(player), with these states instead of the hooks' (previews and tests; the next repaint asks the hooks again). */
    public static void mark(Player player, int hour, boolean unsealed, boolean running, boolean sealing) {
        if (player == null || player.level().isClientSide()) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) paint(inventory.getItem(i), hour, unsealed, running, sealing);
        paint(player.getOffhandItem(), hour, unsealed, running, sealing);   // in case the off hand isn't one of the slots above
    }

    /** The regular repaint leaves them alone for so long; mark(player) still paints at once. */
    static void hold(Player player, int ticks) {
        HELD.put(player, player.level().getGameTime() + ticks);
    }

    private static final PlayerMap<Long> HELD = PlayerMap.untilLogout();

    /** On the ground it knows no Hour and no Ragnarok, only whether its glass is broken. */
    @SubscribeEvent
    public static void onHourglassLookDropped(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item) || !isHourglass(item.getItem())) return;
        paint(item.getItem(), 0, LastHourglass.unsealed(item.getItem()), false, false);
    }

    @SubscribeEvent
    public static void onHourglassLookTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || player.isSpectator()) return;
        Long held = HELD.get(player);
        if (held != null) {
            if (player.level().getGameTime() < held) return;
            HELD.remove(player);
        }
        if ((player.level().getGameTime() + player.getId()) % PAINT_EVERY == 0) mark(player);
    }

    private static int kept(int hour) {
        return Math.max(0, Math.min(MIDNIGHT, hour));
    }

    private static boolean flag(ItemStack stack, int index) {
        CustomModelData data = data(stack);
        return data != null && data.flags().size() > index && Boolean.TRUE.equals(data.flags().get(index));
    }

    private static CustomModelData data(ItemStack stack) {
        return isHourglass(stack) ? stack.get(DataComponents.CUSTOM_MODEL_DATA) : null;
    }
}
