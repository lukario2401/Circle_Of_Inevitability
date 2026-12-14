package net.lukario.circleofinevitability.client.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.surge.PlayerDissolve;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightTendrilsBoon;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * In first person the body model (and the tentacles on it, UnlitRoadBootsModel) is not drawn, so when the Unlit Road's
 * tentacles strike (a new TentacleCombat strike on the worn boots) the local player sees them as whips of shadow
 * reaching from beside and below the view to the point struck, lasting as long as the strike. Client only; nothing here
 * touches the game.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class UnlitRoadTendrilsClient {
    private static final SlashFx WHIP = SlashFx.line("slash/smooth")
            .color(0xE03A1A4A).core(0xC08A5AA0).width(0.16f).taper(SlashFx.Taper.COMET).translucent();

    /** The 'started' of the last strike drawn (each strike is drawn once). */
    private static long drawn = Long.MIN_VALUE;

    private UnlitRoadTendrilsClient() {}

    @SubscribeEvent
    public static void onUnlitTendrilsTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            drawn = Long.MIN_VALUE;
            return;
        }
        CompoundTag data = player.getItemBySlot(EquipmentSlot.FEET).getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int shown = Math.min(data.getIntOr(NightTendrilsBoon.SHOWN, 0), 4);
        CompoundTag strike = data.getCompoundOrEmpty(TentacleCombat.VISUAL_KEY);
        long started = strike.getLongOr("started", Long.MIN_VALUE);
        if (shown <= 0 || started == Long.MIN_VALUE || started == drawn) return;
        drawn = started;
        int duration = strike.getIntOr("duration", 10), windup = strike.getIntOr("windup", 5);
        long elapsed = level.getGameTime() - started;
        if (elapsed < 0 || elapsed >= windup) return;                                    // too old to draw now
        if (!mc.options.getCameraType().isFirstPerson() || PlayerDissolve.of(player.getId()) > 0
                || player.getAbilities().flying || player.isFallFlying()) return;
        if (!strike.getStringOr("dimension", "").equals(level.dimension().identifier().toString())) return;

        Vec3 target = new Vec3(strike.getDoubleOr("x", player.getX()), strike.getDoubleOr("y", player.getY() + 1), strike.getDoubleOr("z", player.getZ()));
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(look).normalize();
        int sweep = Math.max(1, windup - (int) elapsed);
        SlashFx whip = WHIP.sweep(sweep).lifetime(Math.max(sweep + 1, duration - (int) elapsed));
        for (int i = 0; i < shown; i++) {
            double side = i % 2 == 0 ? -1 : 1;
            double low = i < 2 ? .3 : .55;                                               // the lower pair from lower down
            Vec3 from = eye.add(right.scale(side * (.55 + i / 2 * .15))).subtract(up.scale(low)).add(look.scale(.45));
            // A bend out to the side, so the whips curve in like the model's tentacles.
            Vec3 bend = from.lerp(target, .45).add(right.scale(side * .6)).add(up.scale(.25 - i / 2 * .3));
            ParticleShapes.slashBetween(level, whip, from, bend);
            ParticleShapes.slashBetween(level, whip, bend, target);
        }
    }
}
