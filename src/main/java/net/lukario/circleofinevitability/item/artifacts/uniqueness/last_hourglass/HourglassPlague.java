package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * What Outbreak, Collapse, Hollow Leader and Sand Husks (part 7) ask of the other parts, in one place: who is sick
 * (LivingSand), which Hour it is (Hours), and whether a stronger enemy shrugs a power off (SequenceGap).
 *
 * A game test can stand in for the disease and the Hours of one player (standIn), so these powers can be tested by
 * themselves, side by side, without waiting for a fight to reach Noon.
 */
final class HourglassPlague {

    /** The disease and the Hours of one player, as a test wants them. */
    interface StandIn {
        boolean isSick(LivingEntity e);
        boolean infect(LivingEntity e);
        boolean toCrisis(LivingEntity e);
        boolean isNoon();
    }

    private static final PlayerMap<StandIn> STAND_INS = PlayerMap.untilLogout();

    private HourglassPlague() {}

    /** For tests: 'stand' answers for this player from now on; null: the real thing again. */
    static void standIn(ServerPlayer player, @Nullable StandIn stand) {
        if (stand == null) STAND_INS.remove(player);
        else STAND_INS.put(player, stand);
    }

    static boolean isSick(ServerPlayer player, LivingEntity e) {
        StandIn stand = STAND_INS.get(player);
        return stand == null ? LivingSand.isSick(player, e) : stand.isSick(e);
    }

    static boolean infect(ServerPlayer player, LivingEntity e) {
        StandIn stand = STAND_INS.get(player);
        return stand == null ? LivingSand.infect(player, e) : stand.infect(e);
    }

    static boolean toCrisis(ServerPlayer player, LivingEntity e) {
        StandIn stand = STAND_INS.get(player);
        return stand == null ? LivingSand.toCrisis(player, e) : stand.toCrisis(e);
    }

    /** Unsealed, and the fight has come to Noon or further. */
    static boolean isNoon(ServerPlayer player) {
        if (!LastHourglass.unsealed(player)) return false;
        StandIn stand = STAND_INS.get(player);
        return stand == null ? Hours.atLeast(player, Hours.Hour.NOON) : stand.isNoon();
    }

    /** Their sick enemies within 'radius', nearest first. An animal or a villager that caught it is not one. */
    static List<LivingEntity> sickFoes(ServerPlayer player, double radius) {
        return HourglassFoes.near(player, radius).stream().filter(e -> isSick(player, e)).toList();
    }

    /** It takes hold of this one: always, unless it is of a stronger Sequence than the holder (15% less for each). */
    static boolean takes(ServerPlayer player, LivingEntity e) {
        int gap = SequenceGap.of(player, e);
        return gap >= 0 || player.getRandom().nextDouble() < SequenceGap.chance(1, gap);
    }

    /** Seconds at the holder's power, in ticks. */
    static int ticks(ServerPlayer player, int seconds) {
        return Math.round(seconds * 20 * LastHourglass.power(player));
    }
}
