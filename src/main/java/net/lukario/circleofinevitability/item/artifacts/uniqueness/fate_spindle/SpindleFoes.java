package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassFoes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Who is an enemy of the spindle's bearer, and whether they are in a fight: one definition for every part (part 1). The
 * watch itself is The Last Hourglass's (HourglassFoes), which follows every player, hourglass or not.
 *
 *   SpindleFoes.near(player, 16)       // enemies within 16 blocks, nearest first
 *   SpindleFoes.isFoe(player, e)       // a monster, whatever hunts them, a player not on their side; never a friend or servant
 *   SpindleFoes.isBoss(e)              // never a player
 *   SpindleFoes.inFight(player)        // a blow given to or taken from a foe in the last 10 s
 *   SpindleFoes.sinceFight(player)     // ticks since the last such blow (Integer.MAX_VALUE: none remembered)
 *   SpindleFoes.fought(player)         // a power without damage was used on a foe: that is a fight too
 */
public final class SpindleFoes {
    private SpindleFoes() {}

    public static boolean isFoe(@Nullable Player player, @Nullable LivingEntity e) {
        return HourglassFoes.isFoe(player, e);
    }

    public static List<LivingEntity> near(@Nullable Player player, double radius) {
        return HourglassFoes.near(player, radius);
    }

    public static boolean isBoss(@Nullable LivingEntity e) {
        return HourglassFoes.isBoss(e);
    }

    public static boolean inFight(@Nullable Player player) {
        return HourglassFoes.inFight(player);
    }

    public static int sinceFight(@Nullable Player player) {
        return HourglassFoes.sinceFight(player);
    }

    public static int fightTicks(@Nullable Player player) {
        return HourglassFoes.fightTicks(player);
    }

    public static void fought(ServerPlayer player) {
        HourglassFoes.fought(player);
    }

    /** For tests, and whatever ends a fight outright. */
    public static void forget(ServerPlayer player) {
        HourglassFoes.forget(player);
    }
}
