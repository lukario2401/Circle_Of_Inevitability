package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.MeterTooltip;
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
 * The Fate Spindle: the Uniqueness of the Eternal Edict Pathway (docs/pathways/eternal_edict/ETERNAL_EDICT.md), a spindle
 * wound with faintly shining threads, a closed eye carved into its head (luka, 2026-12-25). docs/SEALED_ARTIFACTS.md
 * describes it for players; the shared plan is /mnt/project-files/eternal-edict/CONTRACT.md.
 *
 * This class is the core (part 1): the item, awake or dormant, its two modes, and the moment it stops working.
 *
 *  - Awake: held in either hand, full strength (power), R casts. Dormant: anywhere else on you, half strength, no R. Not
 *    on you: 0. In the hands of a Beyonder of its own Pathway everything is half again as strong (OWN_POWER).
 *  - Sealed / Unsealed are its two modes (sneak + right-click in hand). The eye opens at once; it closes again only
 *    SEAL_CALM_SECONDS out of a fight (SpindleModes). Everything sealed still works unsealed.
 *  - R casts the picked ability, sneak + R opens the list (Uniqueness.castsInModes, SpindlePowers).
 *  - No meter: Fate Debt (part 10) is its own.
 *  - The parts add their powers in SpindlePowers.connect() and their boons, downsides and hooks in
 *    SpindleWiring.connect(), both run from the static block below.
 *  - onEnd: told once each time it stops working for a player (sealed, put away, death, logout, dimension), so that
 *    every part can clean up in one line.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FateSpindle {
    public static final String ID = "fate_spindle";
    public static final String NAME = "The Fate Spindle";
    /** As the tooltip names it ("the Uniqueness of ..."). */
    public static final String PATHWAY = "the Eternal Edict Pathway";
    /** Its gui icon (textures/gui/fate_spindle/spindle.png). */
    public static final String ICON = "fate_spindle/spindle";

    /** Its modes: Uniqueness.mode(stack), Wielder.corruptionLevel(), and minLevel() of an unsealed-only boon or price. */
    public static final int SEALED = 0, UNSEALED = 1;
    /** The modes' colours: moonlit silver, and the river blue of an open eye. */
    public static final int SEALED_RGB = 0xC8CCD8, UNSEALED_RGB = 0x7FA8E8;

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

    /** The spindle itself: the first line of its powers, and the watch over whether it is still on them. */
    public static final SpindleCore CORE = new SpindleCore();

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .castsInModes()                                            // R casts the pick; sneak + right-click switches the mode
            .castsOnlyFromKey()                                        // so a plain right-click is left alone
            .corruption(0, sequence -> 0, 0)                          // no meter: Fate Debt is its own (FateDebt)
            .noMeter("Weaves and swaps are paid in health and in Fate Debt.")
            .cooldown(0)                                              // each power keeps its own wait (UniquePower.ownCooldown)
            .powersExplainRefusals()                                   // a power that did not go off says why itself
            .potency(FateSpindle::power)                               // (clamped to 1 there: 1.5 never makes its prices heavier)
            .hudIcon(ICON)
            .mode("Sealed", SEALED_RGB)
            .mode("Unsealed", UNSEALED_RGB)
            .noModeGlint()                                             // the open eye shows it
            .boon(CORE)
            .drawback(new SpindleModes.SealHold())
            .effects(new SpindleModes.Looks());

    private FateSpindle() {}

    // =========================
    // Where it is
    // =========================

    /** True if this stack is the spindle. */
    public static boolean isSpindle(@Nullable ItemStack stack) {
        return stack != null && UNIQUENESS.is(stack);
    }

    /** True while it is in either hand. Client and server. */
    public static boolean awake(@Nullable Player player) {
        return player != null && hand(player) != null;
    }

    /** True while it is anywhere on the player. Server. */
    public static boolean carries(@Nullable ServerPlayer player) {
        return player != null && (awake(player) || !stack(player).isEmpty());
    }

    /** The one that works for them: in the main hand, else the off hand, else the first in the inventory, else on the mouse cursor while they move it (EMPTY: none). Client and server. */
    public static ItemStack stack(@Nullable Player player) {
        if (player == null) return ItemStack.EMPTY;
        if (isSpindle(player.getMainHandItem())) return player.getMainHandItem();
        if (isSpindle(player.getOffhandItem())) return player.getOffhandItem();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (isSpindle(inventory.getItem(i))) return inventory.getItem(i);
        if (player.containerMenu != null && isSpindle(player.containerMenu.getCarried())) return player.containerMenu.getCarried();
        return ItemStack.EMPTY;
    }

    /**
     * How strong its effects are: 1 held, 0.5 elsewhere on you, 0 not on you; half again as much for a Beyonder of its
     * own Pathway. Multiply damage, healing and lasting times by it. Client and server.
     */
    public static float power(@Nullable Player player) {
        float power = awake(player) ? SpindleTuning.AWAKE_POWER : stack(player).isEmpty() ? 0f : SpindleTuning.CARRIED_POWER;
        return isOfItsPathway(player) ? power * SpindleTuning.OWN_POWER : power;
    }

    /** True for a Beyonder of the Eternal Edict Pathway, whatever their Sequence. Client and server. */
    public static boolean isOfItsPathway(@Nullable Player player) {
        return player != null && EternalEdict.PATHWAY.equals(SoulCore.getPathway(player));
    }

    /** True while it is on them and unsealed. Client and server. */
    public static boolean unsealed(@Nullable Player player) {
        return unsealed(stack(player));
    }

    /** True if this stack is the spindle with its eye open. */
    public static boolean unsealed(ItemStack stack) {
        return isSpindle(stack) && UNIQUENESS.mode(stack) == UNSEALED;
    }

    /** The hand it is in, or null when it is not held. */
    public static @Nullable InteractionHand hand(Player player) {
        if (isSpindle(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isSpindle(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    /** Roughly where it is: the hand that holds it, or the main hand. For particles. */
    public static Vec3 spindlePos(Player player) {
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
     * their death (not a saved one), logout, a new dimension. Add it once, in SpindleWiring. A listener that only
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
                CircleOfInevitability.LOGGER.error("The Fate Spindle: a part failed to end ({})", why, e);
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
    public static void onFateSpindleDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) left(player, End.DEATH);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onFateSpindleLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) left(player, End.LOGOUT);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onFateSpindleDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) left(player, End.DIMENSION);
    }

    /** Back from the End: a new body, without a death and without the event above. Before PlayerMap hands its things on. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onFateSpindleClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() && event.getOriginal() instanceof ServerPlayer player) left(player, End.DIMENSION);
    }

    // Last in the class on purpose: the parts' hooks read the fields above, so every static field must already be
    // assigned when they run. The tooltip comes after them: it lists the powers, boons and prices there are by then.
    static {
        SpindlePowers.connect();
        SpindleWiring.connect();
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, PATHWAY));
    }
}
