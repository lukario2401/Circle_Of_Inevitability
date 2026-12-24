package net.lukario.circleofinevitability.combat;
import net.minecraft.server.level.ServerPlayer;
/** Pretend: written down, and drawn as the colour of the background (see ../../scenes.py). */
public final class FogVeil {
    public static void show(ServerPlayer viewer, int rgb, float near, float far, int ticks) { film.Film.veil(viewer, rgb, near, far, ticks); }
    public static void lift(ServerPlayer viewer) { show(viewer, 0, 0, 0, 0); }
}
