package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

/**
 * Fate sight (luka, 2026-12-19): while the die is held (either hand), its holder sees the four bars (Luck, Hex, Fortune,
 * Misfortune) of every creature near them, players too, above their heads.
 *
 * The bars live on the server only (fate/FortuneBars, in each entity's persistent data), so every
 * WheelOfFortuneTuning.SIGHT_EVERY_TICKS the server sends the holder the bars of the nearest SIGHT_MAX creatures within
 * SIGHT_RANGE (WheelOfFortuneSightPacket). client/wheel_of_fortune/ClientFortuneSight draws them and forgets any it
 * stops hearing about, so putting the die away clears the view by itself.
 *
 * Another power that should show the bars only needs to call send(player) on its own clock.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WheelOfFortuneSight {

    private WheelOfFortuneSight() {}

    /** The creatures 'player' sees the bars of now: alive, not themself, nearest first. */
    public static List<LivingEntity> seen(ServerPlayer player) {
        double range = WheelOfFortuneTuning.SIGHT_RANGE;
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                        e -> e != player && e.isAlive() && !e.isSpectator() && e.distanceToSqr(player) <= range * range)
                .stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .limit(Math.max(0, WheelOfFortuneTuning.SIGHT_MAX))
                .toList();
    }

    /** Sends 'player' the bars of the creatures near them. */
    public static void send(ServerPlayer player) {
        if (player.connection == null) return;                          // a game-test player
        List<LivingEntity> seen = seen(player);
        int[] ids = new int[seen.size()];
        float[] bars = new float[seen.size() * 4];
        for (int i = 0; i < ids.length; i++) {
            LivingEntity e = seen.get(i);
            ids[i] = e.getId();
            FortuneBars.Snapshot s = FortuneBars.snapshot(e);
            bars[i * 4] = (float) s.luck();
            bars[i * 4 + 1] = (float) s.hex();
            bars[i * 4 + 2] = (float) s.fortune();
            bars[i * 4 + 3] = (float) s.misfortune();
        }
        PacketHandler.sendToPlayer(new WheelOfFortuneSightPacket(ids, bars), player);
    }

    @SubscribeEvent
    public static void onWheelOfFortuneSightTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        if ((player.level().getGameTime() + player.getId()) % Math.max(1, WheelOfFortuneTuning.SIGHT_EVERY_TICKS) != 0) return;
        if (WheelOfFortune.awake(player)) send(player);
    }
}
