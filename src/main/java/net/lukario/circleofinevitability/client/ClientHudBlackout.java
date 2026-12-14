package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The HUD hidden for a while (network/CHudBlackoutPacket). It uses the same switch as F1, and switches it back only
 * if it was the one that switched it off, so a player who pressed F1 themselves keeps their HUD hidden.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientHudBlackout {
    private static int ticksLeft;
    private static boolean hidByUs;

    private ClientHudBlackout() {}

    public static void set(int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (ticks <= 0) {
            ticksLeft = 0;
            restore(mc);
            return;
        }
        ticksLeft = Math.max(ticksLeft, ticks);
        if (!hidByUs && !mc.gui.hud.isHidden()) {
            mc.gui.hud.toggle();
            hidByUs = true;
        }
    }

    private static void restore(Minecraft mc) {
        if (hidByUs && mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        hidByUs = false;
    }

    @SubscribeEvent
    public static void onHudBlackoutClientTick(TickEvent.ClientTickEvent.Post event) {
        if (!hidByUs && ticksLeft <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {              // left the world
            ticksLeft = 0;
            restore(mc);
            return;
        }
        if (--ticksLeft <= 0) {
            ticksLeft = 0;
            restore(mc);
        }
    }
}
