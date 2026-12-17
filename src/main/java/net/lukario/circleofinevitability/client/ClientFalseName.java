package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderAvatarEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * The client side of combat/FalseName: while a player wears a false name, the name over their head reads it instead.
 * Only the drawn name tag changes (chat, the tab list and the server keep the real one). A player whose tag vanilla
 * would not draw (sneaking behind a wall, too far, hidden by a team rule) still shows none.
 *
 * How (26.2 / Forge 65): RenderAvatarEvent.Pre comes with the render state before anything is drawn, and the name tag
 * is drawn from state.nameTag later in the same frame, so swapping that field is enough. Vanilla fills the state anew
 * every frame: nothing needs restoring.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFalseName {
    private record Worn(String name, long until) {}

    private static final Map<Integer, Worn> NAMES = new HashMap<>(); // entity id -> the false name

    private ClientFalseName() {}

    /** From CFalseNamePacket: 'name' over entity 'entityId' for 'ticks' (0 or less: its own name again). */
    public static void set(int entityId, String name, int ticks) {
        var level = Minecraft.getInstance().level;
        if (ticks <= 0 || level == null) {
            NAMES.remove(entityId);
            return;
        }
        NAMES.put(entityId, new Worn(name, level.getGameTime() + ticks));
    }

    /** The false name entity 'entityId' wears now, or null. */
    public static String nameOf(int entityId) {
        Worn worn = NAMES.get(entityId);
        var level = Minecraft.getInstance().level;
        if (worn == null || level == null || worn.until <= level.getGameTime()) return null;
        return worn.name;
    }

    @SubscribeEvent
    public static void onFalseNameRenderAvatar(RenderAvatarEvent.Pre event) {
        AvatarRenderState state = event.getState();
        if (state.nameTag == null) return;
        String name = nameOf(state.id);
        if (name != null) state.nameTag = Component.literal(name);
    }

    @SubscribeEvent
    public static void onFalseNameClientTick(TickEvent.ClientTickEvent.Post event) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            NAMES.clear();
            return;
        }
        long now = level.getGameTime();
        NAMES.values().removeIf(worn -> worn.until <= now);
    }
}
