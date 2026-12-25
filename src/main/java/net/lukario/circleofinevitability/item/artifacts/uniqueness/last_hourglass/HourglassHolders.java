package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

/**
 * Everybody who has the hourglass on them, for the powers that are asked about anyone near a holder (part 4: Entropy, One
 * Way). LastHourglass.power looks through a whole inventory, which is too much to do for every creature in every tick, so each
 * player is looked at only every LOOK_EVERY ticks and remembered.
 *
 *   for (HourglassHolders.Holder holder : HourglassHolders.all()) ...    // check that they are near, and in the same world
 *
 * It follows the player's own tick, which a game test's player does not have: there nobody is a holder until the test calls
 * look(player), and so the holder of one test never holds the creatures of the test next door.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class HourglassHolders {

    private static final int LOOK_EVERY = 5;

    /** power: LastHourglass.power when they were last looked at, never 0. */
    record Holder(ServerPlayer player, float power) {
        /** Alive, and not the body they have left behind. */
        boolean isHere() {
            return player.isAlive() && !player.isRemoved();
        }
    }

    private static final PlayerMap<Holder> HOLDERS = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION);

    private HourglassHolders() {}

    /** Once, from HourglassWiring. */
    static void connect() {
        LastHourglass.onEnd((player, why) -> {
            if (why != LastHourglass.End.SEALED) drop(player);
        });
    }

    static Collection<Holder> all() {
        return HOLDERS.values();
    }

    /** Whether they have it on them now, and how strong it is. */
    static void look(ServerPlayer player) {
        float power = player.isAlive() && !player.isRemoved() && !player.isSpectator() ? LastHourglass.power(player) : 0f;
        if (power > 0f) HOLDERS.put(player, new Holder(player, power));
        else HOLDERS.remove(player);
    }

    static void drop(ServerPlayer player) {
        HOLDERS.remove(player);
    }

    @SubscribeEvent
    public static void onHourglassHolderTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % LOOK_EVERY == 0) look(player);
    }

    @SubscribeEvent
    public static void onHourglassHoldersServerStops(ServerStoppingEvent event) {
        HOLDERS.clear();
    }
}
