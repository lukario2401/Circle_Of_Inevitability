package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.SoulPower.Soul;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Runs the passives of the souls in a Hanged Man wielder's slots: once every HangedManPowers.PASSIVE_EVERY ticks,
 * each slotted Beyonder soul gives its Pathway's passives up to its Sequence. Which souls are slotted comes from the
 * glove's core (HangedManPowers.setSlotted); until the core sets it, nothing runs.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HangedManPowerEvents {

    private HangedManPowerEvents() {}

    static {
        HangedManPowers.hookIntoCore();
    }

    @SubscribeEvent
    public static void onHangedManPowersPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        if (!player.isAlive() || player.isSpectator()) return;
        if (player.tickCount % Math.max(1, HangedManPowers.PASSIVE_EVERY) != 0) return;
        tickSlotted(player, sl);
    }

    /** One beat of every slotted soul's passives (public so a test can run one at will). */
    public static void tickSlotted(ServerPlayer player, ServerLevel sl) {
        for (Soul soul : HangedManPowers.slotted(player)) {
            SoulPower power = HangedManPowers.of(soul);
            if (power.hasPassives()) power.tick().tick(player, sl, soul);
        }
    }
}
