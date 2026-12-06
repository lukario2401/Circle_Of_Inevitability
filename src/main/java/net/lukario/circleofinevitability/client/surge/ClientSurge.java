package net.lukario.circleofinevitability.client.surge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side of combat/surge/Surge: who is how far into a surge (CSurgePacket). Our own player flies by it
 * (LookFlight); everyone surging dissolves by it (PlayerDissolve). Nothing to touch here when adding a surge.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientSurge {
    /** The server repeats a running surge every 10 ticks; one not heard of for this long is over. */
    private static final int WITHOUT_REMINDER = 30;

    private record Entry(float level, float speed) {}

    private static final Map<Integer, Entry> SURGING = new HashMap<>();

    private ClientSurge() {}

    public static void set(int entityId, float level, float speed, int style) {
        Entry was = SURGING.get(entityId);
        if (level <= 0) {
            SURGING.remove(entityId);
            // stopped mid-flight: it all ends at once, the flight's speed too
            LocalPlayer player = Minecraft.getInstance().player;
            if (was != null && was.speed() > 0 && player != null && player.getId() == entityId)
                player.setDeltaMovement(player.getDeltaMovement().scale(.15));
        } else SURGING.put(entityId, new Entry(level, speed));
        PlayerDissolve.set(entityId, level, WITHOUT_REMINDER, PlayerDissolve.Style.of(style));
    }

    // Before our player moves: past the point of flight, they go where they look, faster with the surge.
    @SubscribeEvent
    public static void onClientSurgeTick(TickEvent.PlayerTickEvent.Pre event) {
        if (!(event.player() instanceof LocalPlayer player) || player != Minecraft.getInstance().player || SURGING.isEmpty()) return;
        Entry entry = SURGING.get(player.getId());
        if (entry == null) return;
        if (PlayerDissolve.of(player.getId()) <= 0) {                // not heard of for too long: over
            SURGING.remove(player.getId());
            return;
        }
        if (entry.speed() <= 0 || player.isPassenger() || player.getAbilities().flying) return;
        LookFlight.steer(player, entry.speed(), .6f);
    }

    @SubscribeEvent
    public static void onClientSurgeLeave(TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null && !SURGING.isEmpty()) SURGING.clear();
    }
}
