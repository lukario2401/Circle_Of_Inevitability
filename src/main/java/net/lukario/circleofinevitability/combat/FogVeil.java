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
 *   FogVeil.show(player, "my_dark", 0, 1, 6, 80);     // under a name of its own: it neither replaces another nor is replaced
 *   FogVeil.lift(player, "my_dark");
 *
 * For a fog that lies somewhere, show it once a second to whoever stands in it, for a little longer than that. Those
 * without a name are one veil: the newest. With several names at once the nearest is the one that is seen, and when it
 * lifts the next one shows again. Used by the Chaos Mist Pathway's Chaos Mist, The Last Hourglass and SightLimit.
 *
 * "They see no further than this" as a rule, with whoever is beyond it as an outline: combat/SightLimit.
 */
public final class FogVeil {

    /** The veil nobody gave a name. */
    private static final String PLAIN = "";

    private static final java.util.List<java.util.function.Predicate<ServerPlayer>> CLEAR = new java.util.concurrent.CopyOnWriteArrayList<>();

    private FogVeil() {}

    /** Once, in a static block: no fog of the world hides anything from whoever this names. A limit to their sight (combat/SightLimit) still does. */
    public static void addClearSight(java.util.function.Predicate<ServerPlayer> rule) { CLEAR.add(rule); }

    private static boolean seesThrough(ServerPlayer viewer) {
        for (var rule : CLEAR) if (rule.test(viewer)) return true;
        return false;
    }

    /** 'rgb' = 0xRRGGBB; 'near' and 'far' in blocks. Shown again, it lasts from now and glides to the new distances. */
    public static void show(ServerPlayer viewer, int rgb, float near, float far, int ticks) {
        show(viewer, PLAIN, rgb, near, far, ticks);
    }

    /** The same under a name of its own, beside whatever else lies over their view: the nearest one is seen. */
    public static void show(ServerPlayer viewer, String name, int rgb, float near, float far, int ticks) {
        if (ticks > 0 && seesThrough(viewer)) return;
        send(viewer, name, rgb, near, far, ticks);
    }

    /** The same, whatever they can see through: a rule about their eyes, not a fog. */
    static void send(ServerPlayer viewer, String name, int rgb, float near, float far, int ticks) {
        PacketHandler.sendToPlayer(new CFogVeilPacket(name, rgb, near, Math.max(near + 1, far), Math.max(0, ticks)), viewer);
    }

    /** It lifts. Does nothing if there is none. */
    public static void lift(ServerPlayer viewer) {
        lift(viewer, PLAIN);
    }

    /** The one with this name lifts. */
    public static void lift(ServerPlayer viewer, String name) {
        show(viewer, name, 0, 0, 0, 0);
    }
}
