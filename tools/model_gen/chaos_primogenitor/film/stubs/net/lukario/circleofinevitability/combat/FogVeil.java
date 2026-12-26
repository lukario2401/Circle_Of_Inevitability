package net.lukario.circleofinevitability.combat;
import net.minecraft.server.level.ServerPlayer;
/** Pretend: written down like everything else, and drawn by scenes.py as the colour that lies over all of that player's view (names count for nothing: the newest one is seen). */
public final class FogVeil {
    public static void show(ServerPlayer viewer, int rgb, float near, float far, int ticks) { film.Film.veil(viewer, rgb, near, Math.max(near + 1, far), Math.max(0, ticks)); }
    public static void show(ServerPlayer viewer, String name, int rgb, float near, float far, int ticks) { show(viewer, rgb, near, far, ticks); }
    public static void lift(ServerPlayer viewer) { show(viewer, 0, 0, 0, 0); }
    public static void lift(ServerPlayer viewer, String name) { lift(viewer); }
}
