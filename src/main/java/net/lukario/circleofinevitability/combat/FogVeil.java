package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.network.CFogVeilPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fog over one player's view: everything past a distance is lost in a colour, the sky too. Only that player sees it, and
 * it costs nothing to draw. It rolls in and lifts softly, it is darker at night, and it never thins a fog that is
 * thicker already (Blindness, Darkness).
 *
 *   FogVeil.show(player, 0xC4C5CC, 5, 52, 30);        // clear for 5 blocks, nothing left to see at 52, for 30 ticks
 *   FogVeil.lift(player);                             // before its time
 *
 * For a fog that lies somewhere, show it once a second to whoever stands in it, for a little longer than that. One veil
 * at a time: the newest. Used by the Chaos Mist Pathway's Chaos Mist.
 */
public final class FogVeil {

    private FogVeil() {}

    /** 'rgb' = 0xRRGGBB; 'near' and 'far' in blocks. Shown again, it lasts from now and glides to the new distances. */
    public static void show(ServerPlayer viewer, int rgb, float near, float far, int ticks) {
        PacketHandler.sendToPlayer(new CFogVeilPacket(rgb, near, Math.max(near + 1, far), Math.max(0, ticks)), viewer);
    }

    /** It lifts. Does nothing if there is none. */
    public static void lift(ServerPlayer viewer) {
        show(viewer, 0, 0, 0, 0);
    }
}
