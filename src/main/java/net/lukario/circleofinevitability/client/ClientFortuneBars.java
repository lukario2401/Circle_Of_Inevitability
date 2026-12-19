package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The local player's four fate bars, as the server last sent them (fate/FortuneBars, CFortuneBarsPacket).
 *
 *   ClientFortuneBars.get(Bar.LUCK)        ClientFortuneBars.fraction(Bar.HEX)     // 0..1 of its max
 *   ClientFortuneBars.previous(Bar.FORTUNE) // the value before the last change
 *   ClientFortuneBars.changedAt(Bar.MISFORTUNE)   // System.currentTimeMillis() of its last change (0 = never)
 *   ClientFortuneBars.addListener((bar, before, after) -> ...)  // e.g. flash the HUD when Fortune reaches 100
 *
 * Cleared when leaving a world.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFortuneBars {

    @FunctionalInterface
    public interface Listener {
        void changed(Bar bar, double before, double after);
    }

    private static final Map<Bar, Double> VALUES = new EnumMap<>(Bar.class);
    private static final Map<Bar, Double> PREVIOUS = new EnumMap<>(Bar.class);
    private static final Map<Bar, Long> CHANGED_AT = new EnumMap<>(Bar.class);
    private static final List<Listener> LISTENERS = new ArrayList<>();

    private ClientFortuneBars() {}

    public static double get(Bar bar) {
        return VALUES.getOrDefault(bar, 0d);
    }

    public static double fraction(Bar bar) {
        return get(bar) / bar.max;
    }

    public static double previous(Bar bar) {
        return PREVIOUS.getOrDefault(bar, 0d);
    }

    public static long changedAt(Bar bar) {
        return CHANGED_AT.getOrDefault(bar, 0L);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    /** Called by CFortuneBarsPacket. */
    public static void receive(float luck, float hex, float fortune, float misfortune) {
        put(Bar.LUCK, luck);
        put(Bar.HEX, hex);
        put(Bar.FORTUNE, fortune);
        put(Bar.MISFORTUNE, misfortune);
    }

    private static void put(Bar bar, double value) {
        if (!Double.isFinite(value)) value = 0;
        value = Math.max(0, Math.min(bar.max, value));
        double before = get(bar);
        if (before == value) return;
        PREVIOUS.put(bar, before);
        VALUES.put(bar, value);
        CHANGED_AT.put(bar, System.currentTimeMillis());
        for (Listener listener : List.copyOf(LISTENERS)) {
            try {
                listener.changed(bar, before, value);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A client fortune bar listener failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onFortuneBarsLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VALUES.clear();
        PREVIOUS.clear();
        CHANGED_AT.clear();
    }
}
