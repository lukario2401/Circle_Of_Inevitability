package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * NightSlept: a player slept the night through. Lying down, or getting up again before morning, is not it: this is told
 * only when the world really skips to the morning (enough of them slept long enough), to everyone who is in a bed then.
 *
 *   NightSlept.onSlept(player -> MyCurse.lift(player));     // once, in a setUp or a static block
 *   NightSlept.slept(player);                               // a power that gives a whole night's rest at once; tests
 *
 * They are still lying in the bed when it is told.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NightSlept {
    private static final List<Consumer<ServerPlayer>> LISTENERS = new CopyOnWriteArrayList<>();

    private NightSlept() {}

    public static void onSlept(Consumer<ServerPlayer> listener) {
        LISTENERS.add(listener);
    }

    /** This player has had a full night's sleep. */
    public static void slept(ServerPlayer player) {
        for (Consumer<ServerPlayer> listener : LISTENERS) {
            try {
                listener.accept(player);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A NightSlept listener failed", e);
            }
        }
    }

    /** Fired just before everyone asleep is woken: the time goes to the morning now. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onNightSleptThrough(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        for (ServerPlayer player : List.copyOf(sl.players())) if (player.isSleeping()) slept(player);
    }
}
