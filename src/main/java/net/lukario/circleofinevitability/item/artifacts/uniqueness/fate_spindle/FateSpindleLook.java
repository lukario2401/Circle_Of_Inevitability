package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * How The Fate Spindle looks: whether its eye is open, which of the three women leads, whether it is being sealed again and
 * whether a fate is played on it. Server and client.
 *
 * The states live on the server and other players' games never see them, so the server paints them onto every spindle a player
 * carries: twice a second by itself, and at once when a part calls mark(player) because something just changed. It only touches
 * a stack when what it shows changed. The stack keeps them in custom_model_data: float 0 = who leads (0 nobody, 1 the
 * Gatherer, 2 the Weaver, 3 the Judge), flag 0 = unsealed, flag 1 = being sealed, flag 2 = played, flags 3, 4, 5 = the Gatherer, the
 * Weaver, the Judge leads (for the icon). client/fate_spindle/FateSpindleGear reads them for the spindle in the hand and
 * eases from one look to the next; items/fate_spindle.json picks the icon and the 3D model.
 *
 * Hooks gives the states (wired in SpindleWiring), so this class needs no other part to build. Until they are set a spindle's eye is
 * open when its own mode says so, and nobody leads.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FateSpindleLook {

    /** The Uniqueness's id (FateSpindle.ID). */
    public static final String ID = "fate_spindle";
    /** Its unsealed mode (FateSpindle.UNSEALED). */
    private static final int UNSEALED_MODE = 1;
    /** Who leads, as FateSpindleFx and Turning.Lady.ordinal() count them. */
    public static final int NOBODY = -1, GATHERER = 0, WEAVER = 1, JUDGE = 2;
    /** How often the server repaints the spindles a player carries (ticks), besides mark(player). */
    public static final int PAINT_EVERY = 10;

    private FateSpindleLook() {}

    // =========================
    // Hooks: what the other parts tell the look (set in SpindleWiring)
    // =========================

    /**
     *   FateSpindleLook.Hooks.UNSEALED = player -> FateSpindle.unsealed(player) || (it is just being sealed);
     *   FateSpindleLook.Hooks.LEADS = player -> Turning.leads(player) == null ? -1 : Turning.leads(player).ordinal();
     *   FateSpindleLook.Hooks.SEALING = (while the threads wind back on);
     *   FateSpindleLook.Hooks.PLAYING = (while a Symphony is played);
     *
     * A hook that throws counts as "no" (and is logged once), so a broken part never breaks the look.
     */
    public static final class Hooks {
        /** True while the player's spindle is unsealed (its eye open, its threads loose). */
        public static Predicate<Player> UNSEALED = FateSpindleLook::carriesOpen;
        /** Which of the three women leads: 0 the Gatherer, 1 the Weaver, 2 the Judge; anything else: nobody. */
        public static ToIntFunction<Player> LEADS = player -> NOBODY;
        /** True while the player is sealing the spindle again: the threads wind back on, the eye sinks shut. */
        public static Predicate<Player> SEALING = player -> false;
        /** True while the player plays a fate on it: the threads are drawn taut as strings. */
        public static Predicate<Player> PLAYING = player -> false;

        private static boolean warned;

        private Hooks() {}

        static int leads(Player player) {
            try {
                return kept(LEADS.applyAsInt(player));
            } catch (RuntimeException e) {
                warn(e);
                return NOBODY;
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
            CircleOfInevitability.LOGGER.warn("Fate Spindle look: a hook failed, showing nothing for it", e);
        }
    }

    // ---- reading

    /** True for The Fate Spindle. */
    public static boolean isSpindle(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof UniquenessItem item
                && item.uniqueness() != null && ID.equals(item.uniqueness().id());
    }

    /** Who it shows leading: NOBODY, GATHERER, WEAVER or JUDGE (NOBODY when never painted). */
    public static int leads(ItemStack stack) {
        CustomModelData data = data(stack);
        return data == null || data.floats().isEmpty() ? NOBODY : kept(Math.round(data.floats().get(0)) - 1);
    }

    /** True if its eye is open. */
    public static boolean unsealed(ItemStack stack) {
        return flag(stack, 0);
    }

    /** True while its threads wind back on. */
    public static boolean sealing(ItemStack stack) {
        return flag(stack, 1);
    }

    /** True while a fate is played on it. */
    public static boolean playing(ItemStack stack) {
        return flag(stack, 2);
    }

    // ---- painting

    /** Shows these states on one spindle; does nothing if it already shows them, or if it isn't one. */
    public static void paint(ItemStack stack, boolean unsealed, int leads, boolean sealing, boolean playing) {
        if (!isSpindle(stack)) return;
        int shown = unsealed ? kept(leads) : NOBODY;            // a shut eye knows no women
        List<Float> floats = List.of(shown + 1f);
        List<Boolean> flags = List.of(unsealed, unsealed && sealing, playing, shown == GATHERER, shown == WEAVER, shown == JUDGE);
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now == null ? !unsealed && !playing : now.floats().equals(floats) && now.flags().equals(flags)) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(floats, flags, List.of(), List.of()));
    }

    /** Paints every spindle 'player' carries with how things stand now (Hooks). Call it when something just changed. */
    public static void mark(Player player) {
        if (player == null) return;
        mark(player, Hooks.test(Hooks.UNSEALED, player), Hooks.leads(player), Hooks.test(Hooks.SEALING, player),
                Hooks.test(Hooks.PLAYING, player));
    }

    /** As mark(player), with these states instead of the hooks' (previews and tests; the next repaint asks the hooks again). */
    public static void mark(Player player, boolean unsealed, int leads, boolean sealing, boolean playing) {
        if (player == null || player.level().isClientSide()) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) paint(inventory.getItem(i), unsealed, leads, sealing, playing);
        paint(player.getOffhandItem(), unsealed, leads, sealing, playing);   // in case the off hand isn't one of the slots above
    }

    /** The regular repaint leaves them alone for so long (previews); mark(player) still paints at once. */
    static void hold(Player player, int ticks) {
        HELD.put(player, player.level().getGameTime() + ticks);
    }

    private static final PlayerMap<Long> HELD = PlayerMap.untilLogout();

    /** On the ground nobody leads and nobody plays; it only shows whether its eye is open. */
    @SubscribeEvent
    public static void onFateSpindleLookDropped(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item) || !isSpindle(item.getItem())) return;
        paint(item.getItem(), open(item.getItem()), NOBODY, false, false);
    }

    @SubscribeEvent
    public static void onFateSpindleLookTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || player.isSpectator()) return;
        Long held = HELD.get(player);
        if (held != null) {
            if (player.level().getGameTime() < held) return;
            HELD.remove(player);
        }
        if ((player.level().getGameTime() + player.getId()) % PAINT_EVERY == 0) mark(player);
    }

    // ---- without the other parts

    /** True if this spindle's own mode is Unsealed. */
    private static boolean open(ItemStack stack) {
        return isSpindle(stack) && ((UniquenessItem) stack.getItem()).uniqueness().mode(stack) == UNSEALED_MODE;
    }

    /** True if the spindle that works for them is open: the one in the main hand, else the off hand, else the first they carry. */
    private static boolean carriesOpen(Player player) {
        if (isSpindle(player.getMainHandItem())) return open(player.getMainHandItem());
        if (isSpindle(player.getOffhandItem())) return open(player.getOffhandItem());
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (isSpindle(inventory.getItem(i))) return open(inventory.getItem(i));
        return false;
    }

    private static int kept(int leads) {
        return leads < GATHERER || leads > JUDGE ? NOBODY : leads;
    }

    private static boolean flag(ItemStack stack, int index) {
        CustomModelData data = data(stack);
        return data != null && data.flags().size() > index && Boolean.TRUE.equals(data.flags().get(index));
    }

    private static CustomModelData data(ItemStack stack) {
        return isSpindle(stack) ? stack.get(DataComponents.CUSTOM_MODEL_DATA) : null;
    }
}
