package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * What answers a killing blow, in this order: The Fork (TheFork), Prepared Death (FalseDeaths), Eternal Life (EternalLife).
 * One blow spends one save, and a save that does not happen costs nothing.
 *
 *   SpindleSaves.onSaved((player, how, from) -> ...)     // told once, after the save: they are not dying any more
 *   EternalLife.isAway(player)                           // saved by the last of them, and out of the world for ten seconds
 *
 * It listens by itself and not as a UniquenessBoon, so that its place among the mod's saves is certain: a cancelled death
 * reaches nobody further down, and two listeners of the same priority have no order. HIGHEST: Death Wards and the pathway's
 * River of Fate; HIGH: the other Uniquenesses and the pathway's own Prepared Death; HIGH - 32: The Last Hourglass; then this one;
 * NORMAL: the pathway's own Eternal Life, and everything that takes a death for real.
 * The whole list: docs/FATE_SPINDLE_SAVES.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpindleSaves {

    /** What saved them. */
    public enum Save { THE_FORK, PREPARED_DEATH, ETERNAL_LIFE }

    @FunctionalInterface
    public interface SavedListener {
        void saved(ServerPlayer player, Save how, DamageSource from);
    }

    /** One save: true, and they stand again. False: nothing was spent, and they are as dead as before. */
    @FunctionalInterface
    private interface Way {
        boolean saves(ServerPlayer player, DamageSource source);
    }

    private static final List<SavedListener> SAVED = new CopyOnWriteArrayList<>();

    private SpindleSaves() {}

    /** Told each time the spindle kept its bearer from dying. Add it once, in SpindleWiring. */
    public static void onSaved(SavedListener listener) {
        SAVED.add(listener);
    }

    /** For tests: no longer told. */
    static void forget(SavedListener listener) {
        SAVED.remove(listener);
    }

    /** The first save that may catch this blow does. False: they die, and nothing was spent. */
    public static boolean save(ServerPlayer player, DamageSource source) {
        if (!FateSpindle.carries(player) || EternalLife.isAway(player)) return false;     // (away: only /kill gets to them, and that is that)
        return tries(player, source, Save.THE_FORK, TheFork::save, TheFork::refund)
                || tries(player, source, Save.PREPARED_DEATH, FalseDeaths::save, FalseDeaths::refund)
                || tries(player, source, Save.ETERNAL_LIFE, EternalLife::save, EternalLife::refund);
    }

    /** One of them. If it fails part way they stand and it is spent, or they do not and it is given back for the next to try. */
    private static boolean tries(ServerPlayer player, DamageSource source, Save how, Way way, Consumer<ServerPlayer> refund) {
        try {
            if (!way.saves(player, source)) return false;
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Fate Spindle: a save failed ({})", how, e);
            if (player.getHealth() <= 0) {
                refund.accept(player);
                return false;
            }
        }
        for (SavedListener listener : SAVED) {
            try {
                listener.saved(player, how, source);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Fate Spindle: a part failed after a save ({})", how, e);
            }
        }
        return true;
    }

    // =========================
    // What the saves share
    // =========================

    /** Their waits, in the Uniqueness's saved state of the player: kept through death, a relog, a restart and another spindle. */
    static Timers.Holder timer(ServerPlayer player) {
        return Timers.of(FateSpindle.UNIQUENESS.state(player), player.level().getGameTime());
    }

    /** Nothing moves them, not even a save: a Decree against passage, or whatever stops every teleport. (A root does not hold a save.) */
    static boolean isHeld(ServerPlayer player) {
        return Teleport.isStopped(player) || Decree.forbids(player, Decree.Rule.PASSAGE);
    }

    /** They may stand up right here: nothing harmful, and no void under them. */
    static boolean isSafeHere(ServerPlayer player, ServerLevel sl) {
        return StandBack.safeHere(player) && SafeSpots.overGround(sl, player.position());
    }

    // =========================
    // Events
    // =========================

    /** Between the hourglass (HIGH - 32) and NORMAL: see the class comment. */
    @SubscribeEvent(priority = Priority.HIGH - 48)
    public static boolean onSpindleLethal(LivingDeathEvent event) {
        return event.getEntity() instanceof ServerPlayer player && save(player, event.getSource());
    }

    @SubscribeEvent
    public static void onSpindleSavesTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        TheFork.tick(player);
        FalseDeaths.tick(player);
        EternalLife.tick(player);
    }
}
