package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The local player's Gray bar (the Mist Sphere's meter), as the server last sent it (GrayBar, ChaosMistGrayPacket).
 *
 *   ClientGrayBar.get()          ClientGrayBar.fraction()      // 0..1 of ChaosMistTuning.GRAY_MAX
 *   ClientGrayBar.previous()     ClientGrayBar.changedAt()     // System.currentTimeMillis() of its last change
 *   ClientGrayBar.addListener((before, after) -> ...)
 *
 * Cleared when leaving a world.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientGrayBar {

    @FunctionalInterface
    public interface Listener {
        void changed(double before, double after);
    }

    private static double value, previous;
    private static long changedAt;
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private ClientGrayBar() {}

    public static double get() {
        return value;
    }

    public static double fraction() {
        double max = Math.max(1, net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning.GRAY_MAX);
        return Math.max(0, Math.min(1, value / max));
    }

    public static double previous() {
        return previous;
    }

    public static long changedAt() {
        return changedAt;
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    /** Called by ChaosMistGrayPacket. */
    public static void receive(float gray) {
        double now = Float.isFinite(gray) ? gray : 0;
        if (now == value) return;
        previous = value;
        value = now;
        changedAt = System.currentTimeMillis();
        for (Listener listener : LISTENERS) listener.changed(previous, value);
    }

    @SubscribeEvent
    public static void onClientGrayBarLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        value = previous = 0;
        changedAt = 0;
    }
}
