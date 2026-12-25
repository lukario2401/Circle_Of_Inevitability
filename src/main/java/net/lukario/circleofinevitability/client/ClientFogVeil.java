package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Draws the fog of combat/FogVeil: the game's own distance fog, brought nearer and given another colour. Of several veils
 * (each has its name) the one that ends nearest is drawn, and the fog glides from one to the next.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFogVeil {

    /** How much of it rolls in, or lifts, each tick. */
    private static final float EASE = 1 / 30f;
    /** From one veil's distances to another's: this much of the way each tick. */
    private static final float GLIDE = 0.1f;
    /** At night the fog is not brighter than the world: this much of its colour is left at least. */
    private static final float DARKEST = 0.16f;
    /** The sky is lost this much sooner than the ground, up to right above. */
    private static final float SKY = 0.3f;

    /** One that lies over their view now, by its name. */
    private static final class Veil {
        final int color;
        final float near, far;
        int ticksLeft;

        Veil(int color, float near, float far, int ticksLeft) {
            this.color = color;
            this.near = near;
            this.far = far;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Map<String, Veil> VEILS = new HashMap<>();

    // what is drawn: the nearest of them, or the last one as it lifts
    private static int color;
    private static float near, far;
    private static float strength, strengthBefore;

    private ClientFogVeil() {}

    public static void show(String name, int rgb, float nearBlocks, float farBlocks, int ticks) {
        if (ticks <= 0) VEILS.remove(name);
        else VEILS.put(name, new Veil(rgb, nearBlocks, farBlocks, ticks));
    }

    /** Counts them down, and gives the one that ends nearest. */
    private static @Nullable Veil tickVeils() {
        Veil nearest = null;
        for (Iterator<Veil> all = VEILS.values().iterator(); all.hasNext(); ) {
            Veil one = all.next();
            if (--one.ticksLeft <= 0) all.remove();
            else if (nearest == null || one.far < nearest.far) nearest = one;
        }
        return nearest;
    }

    @SubscribeEvent
    public static void onFogVeilTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            VEILS.clear();
            strength = strengthBefore = 0;
            return;
        }
        if (mc.isPaused()) return;
        strengthBefore = strength;
        Veil veil = tickVeils();
        strength = Mth.clamp(strength + (veil != null ? EASE : -EASE), 0, 1);
        if (veil == null) return;
        boolean first = strengthBefore <= 0;                                              // nothing to glide from
        color = veil.color;
        near = first ? veil.near : near + (veil.near - near) * GLIDE;
        far = first ? veil.far : far + (veil.far - far) * GLIDE;
    }

    private static float strengthNow() {
        if (strength <= 0 && strengthBefore <= 0) return 0;
        float now = Mth.lerp(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), strengthBefore, strength);
        return now * now * (3 - 2 * now);
    }

    @SubscribeEvent
    public static void onFogVeilDistance(ViewportEvent.RenderFog event) {
        float now = strengthNow();
        if (now <= 0 || event.getType() != FogType.ATMOSPHERIC) return;               // under water or in lava there is another fog
        FogData fog = event.getData();
        fog.environmentalStart = Math.min(fog.environmentalStart, Mth.lerp(now, Math.min(fog.environmentalEnd, fog.renderDistanceEnd) * 0.5f, near));
        fog.environmentalEnd = nearer(fog.environmentalEnd, now);
        fog.skyEnd = nearer(fog.skyEnd, now) * Mth.lerp(now, 1, SKY);
        fog.cloudEnd = nearer(fog.cloudEnd, now) * Mth.lerp(now, 1, SKY);
    }

    /** From where a fog ends without the veil to where it ends with it: even steps of thickness, not of blocks. */
    private static float nearer(float without, float now) {
        return without <= far ? without : 1 / Mth.lerp(now, 1 / Math.max(1, without), 1 / far);
    }

    @SubscribeEvent
    public static void onFogVeilColor(ViewportEvent.ComputeFogColor event) {
        float now = strengthNow();
        if (now <= 0 || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        float light = Mth.clamp(Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue())), DARKEST, 1);
        event.setRed(Mth.lerp(now, event.getRed(), (color >> 16 & 0xFF) / 255f * light));
        event.setGreen(Mth.lerp(now, event.getGreen(), (color >> 8 & 0xFF) / 255f * light));
        event.setBlue(Mth.lerp(now, event.getBlue(), (color & 0xFF) / 255f * light));
    }
}
