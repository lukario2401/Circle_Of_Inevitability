package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.MeterTooltip;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The Last Hourglass: the Uniqueness of the Second Law Pathway (docs/pathways/second_law/SECOND_LAW.md), an hourglass of
 * cracked glass with grey, living sand that only falls and can't be turned over (luka, 2026-12-25).
 * docs/SEALED_ARTIFACTS.md describes it for players; the shared plan is /mnt/project-files/second-law/CONTRACT.md.
 *
 * This class is the core (part 1): the item, awake or dormant, its two modes, and the moment it stops working.
 *
 *  - Awake: held in either hand, full strength. Dormant: anywhere else on you, half strength (power). Not on you: 0.
 *  - Sealed / Unsealed are its two modes (sneak + right-click in hand). Unsealing is instant and cracks the glass open;
 *    sealing needs SEAL_CALM_SECONDS out of a fight (HourglassModes). Everything sealed still works unsealed.
 *  - Nothing to cast (Uniqueness.passive): every power is always on or fires by itself. R passes it by.
 *  - No bar and no countdown on screen.
 *  - The parts add their boons, downsides and hooks in HourglassWiring.connect(), run from the static block below.
 *  - onEnd: told once each time it stops working for a player (sealed, put away, death, logout, dimension), so that
 *    every part can clean up in one line.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LastHourglass {
    public static final String ID = "last_hourglass";
    public static final String NAME = "The Last Hourglass";
    /** As the tooltip names it ("the Uniqueness of ..."). */
    public static final String PATHWAY = "the Second Law Pathway";

    /** Its modes: Uniqueness.mode(stack), Wielder.corruptionLevel(), and minLevel() of an unsealed-only boon or price. */
    public static final int SEALED = 0, UNSEALED = 1;
    /** The modes' colours: sand behind glass, and the ember of a glass that broke. */
    public static final int SEALED_RGB = 0xB8B0A0, UNSEALED_RGB = 0xC8785A;

    /** Why it stopped working for a player (onEnd). */
    public enum End {
        /** Unsealed until now, sealed again (it still works, sealed). */
        SEALED,
        /** It is no longer anywhere on them. */
        PUT_AWAY,
        DEATH, LOGOUT, DIMENSION
    }

    @FunctionalInterface
    public interface EndListener {
        void ended(ServerPlayer player, End why);
    }

    /** What each carrier had a second ago: the mode it was in. */
    private static final PlayerMap<Integer> CARRIED = PlayerMap.untilLogout();
    private static final List<EndListener> END = new CopyOnWriteArrayList<>();

    /** The hourglass itself: the first line of its powers, and the watch over whether it is still on them. */
    public static final HourglassCore CORE = new HourglassCore();

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .passive()                                                 // nothing to cast: R passes it by
            .castsOnlyFromKey()                                        // so a plain right-click is left alone
            .corruption(0, sequence -> 0, 0)                          // no meter: nothing grows
            .noMeter("Nothing to cast: everything it does happens by itself.")
            .cooldown(0)
            .potency(LastHourglass::power)
            .hudIcon("last_hourglass/hourglass")
            .mode("Sealed", SEALED_RGB)                                // sneak + right-click in hand switches (HourglassModes)
            .mode("Unsealed", UNSEALED_RGB)
            .noModeGlint()                                             // the broken glass shows it
            .boon(CORE)
            .drawback(new HourglassModes.SealHold())
            .effects(new HourglassModes.Looks());

    private LastHourglass() {}

    // =========================
    // Where it is
    // =========================

    /** True if this stack is the hourglass. */
    public static boolean isHourglass(@Nullable ItemStack stack) {
        return stack != null && UNIQUENESS.is(stack);
    }

    /** True while it is in either hand. Client and server. */
    public static boolean awake(@Nullable Player player) {
        return player != null && hand(player) != null;
    }

    /** True while it is anywhere on the player. Server. */
    public static boolean carries(@Nullable ServerPlayer player) {
        return player != null && (awake(player) || !SealedArtifacts.carried(player, ID).isEmpty());
    }

    /** The one that works for them: in the main hand, else the off hand, else the first in the inventory (EMPTY: none). Client and server. */
    public static ItemStack stack(@Nullable Player player) {
        if (player == null) return ItemStack.EMPTY;
        if (isHourglass(player.getMainHandItem())) return player.getMainHandItem();
        if (isHourglass(player.getOffhandItem())) return player.getOffhandItem();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (isHourglass(inventory.getItem(i))) return inventory.getItem(i);
        return ItemStack.EMPTY;
    }

    /** How strong its effects are: 1 held, 0.5 elsewhere on you, 0 not on you. Client and server. */
    public static float power(@Nullable Player player) {
        if (awake(player)) return HourglassTuning.AWAKE_POWER;
        return stack(player).isEmpty() ? 0f : HourglassTuning.CARRIED_POWER;
    }

    /** True while it is on them and unsealed. Client and server. */
    public static boolean unsealed(@Nullable Player player) {
        return unsealed(stack(player));
    }

    /** True if this stack is the hourglass with its glass broken. */
    public static boolean unsealed(ItemStack stack) {
        return isHourglass(stack) && UNIQUENESS.mode(stack) == UNSEALED;
    }

    /** The hand it is in, or null when it is not held. */
    public static @Nullable InteractionHand hand(Player player) {
        if (isHourglass(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isHourglass(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    /** Roughly where it is: the hand that holds it, or the main hand. For particles. */
    public static Vec3 glassPos(Player player) {
        HumanoidArm arm = hand(player) == InteractionHand.OFF_HAND ? player.getMainArm().getOpposite() : player.getMainArm();
        double side = arm == HumanoidArm.RIGHT ? 1 : -1;
        double yaw = Math.toRadians(player.yBodyRot);
        return player.position().add(-Math.cos(yaw) * .35 * side, player.getBbHeight() * .55, -Math.sin(yaw) * .35 * side);
    }

    // =========================
    // When it stops working
    // =========================

    /**
     * Told on the server each time it stops working for a player: sealed again (only its unsealed half ends), put away,
     * their death (not a saved one), logout, a new dimension. Add it once, in HourglassWiring. A listener that only
     * cares for the unsealed half ends it for every reason; one that belongs to the sealed half skips End.SEALED.
     */
    public static void onEnd(EndListener listener) {
        END.add(listener);
    }

    static void end(ServerPlayer player, End why) {
        for (EndListener listener : END) {
            try {
                listener.ended(player, why);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Last Hourglass: a part failed to end ({})", why, e);
            }
        }
    }

    /** What it was a moment ago against what it is now: tells onEnd what stopped. Once a second, and on each switch. */
    static void watch(ServerPlayer player) {
        ItemStack stack = stack(player);
        Integer before = CARRIED.get(player);
        if (stack.isEmpty()) {
            if (before == null) return;
            CARRIED.remove(player);
            end(player, End.PUT_AWAY);
            return;
        }
        int now = UNIQUENESS.mode(stack);
        CARRIED.put(player, now);
        if (before != null && before == UNSEALED && now == SEALED) end(player, End.SEALED);
    }

    private static void left(ServerPlayer player, End why) {
        if (CARRIED.remove(player) != null || carries(player)) end(player, why);
    }

    // Below LOW: after every save from a killing blow, the pathways' own at LOW too (a cancelled death never gets here),
    // before PlayerMap forgets (LOWEST).
    @SubscribeEvent(priority = Priority.LOW - 32)
    public static void onHourglassDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) left(player, End.DEATH);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onHourglassLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) left(player, End.LOGOUT);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onHourglassDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) left(player, End.DIMENSION);
    }

    // Last in the class on purpose: the parts' hooks read the fields above, so every static field must already be
    // assigned when connect() runs. The tooltip comes after it: it lists the boons and prices there are by then.
    static {
        HourglassWiring.connect();
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, PATHWAY));
    }
}
