package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Every Rot the hourglass gives an enemy, in one place (part 4), so that no part has to think of its strength, of who may
 * be given any, or of bosses:
 *
 *   float got = HourglassRot.give(player, foe, 2);     // 2 held, 1 from the inventory, 0 without the glass
 *
 * Only a foe (HourglassFoes.isFoe), in the same world and alive. The rest is status/Rot's own: less for each Sequence it
 * stands above the holder, bosses half, the undead twice as much, spirits half, and what the Pathways forbid. At 100 Rot an
 * ordinary creature dies at once if the holder is of Sequence 4 or stronger; else it wastes away. A boss never dies outright.
 *
 * What the hourglass costs its holder does not go through here (part 10).
 */
public final class HourglassRot {
    private HourglassRot() {}

    /** Gives 'foe' this much Rot from this player's hourglass, scaled. Returns what it really got. */
    public static float give(@Nullable ServerPlayer player, @Nullable LivingEntity foe, float amount) {
        float power = LastHourglass.power(player);
        if (power <= 0f || amount <= 0f || !HourglassFoes.isFoe(player, foe)) return 0f;
        return Rot.add(foe, player, amount * power);
    }
}
