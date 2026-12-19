package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Twice a second, any player whose Fortune bar has reached 100 gets a fortuitous encounter and Fortune drops to 0
 * (FortuneEncounters.checkFull). Every player, not only die holders: Fortune can be given to an ally. A mob that was
 * given Fortune is checked by whoever gave it (FortuneEncounters.checkFull after the transfer).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FortuneEncounterEvents {

    /** How often a player's Fortune is looked at, in ticks. */
    public static final int CHECK_EVERY = 10;

    private FortuneEncounterEvents() {}

    @SubscribeEvent
    public static void onFortuneEncountersPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        if (!player.isAlive() || player.isSpectator()) return;
        if (player.tickCount % CHECK_EVERY != 0) return;
        FortuneEncounters.checkFull(player);
    }
}
