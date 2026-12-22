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

/** Draws the fog of combat/FogVeil: the game's own distance fog, brought nearer and given another colour. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFogVeil {

    /** How much of it rolls in, or lifts, each tick. */
    private static final float EASE = 1 / 30f;
    /** At night the fog is not brighter than the world: this much of its colour is left at least. */
    private static final float DARKEST = 0.16f;
    /** The sky is lost this much sooner than the ground, up to right above. */
    private static final float SKY = 0.3f;

    private static int ticksLeft;
    private static int color;
    private static float near, far, wantedNear, wantedFar;
    private static float strength, strengthBefore;

    private ClientFogVeil() {}

    public static void show(int rgb, float nearBlocks, float farBlocks, int ticks) {
        ticksLeft = ticks;
        if (ticks <= 0) return;
        color = rgb;
        wantedNear = nearBlocks;
        wantedFar = farBlocks;
        if (strength > 0) return;
        near = nearBlocks;
        far = farBlocks;
    }

    @SubscribeEvent
    public static void onFogVeilTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ticksLeft = 0;
            strength = strengthBefore = 0;
            return;
        }
        if (mc.isPaused()) return;
        strengthBefore = strength;
        if (ticksLeft > 0) ticksLeft--;
        strength = Mth.clamp(strength + (ticksLeft > 0 ? EASE : -EASE), 0, 1);
        near += (wantedNear - near) * 0.1f;
        far += (wantedFar - far) * 0.1f;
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
