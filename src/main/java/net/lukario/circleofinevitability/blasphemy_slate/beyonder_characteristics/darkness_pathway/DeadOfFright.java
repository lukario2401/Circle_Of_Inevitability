package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Dead of Fright: the heart of everybody in Horror stops for a moment, and the weak do not live through it. */
final class DeadOfFright {

    static final double REACH = 16, ALL = 48;
    /** Creatures with less than this share of their health die, by Sequence. */
    static final float[] DIES = {1 / 2f, 1 / 3f, 1 / 4f};

    private DeadOfFright() {}

    static List<LivingEntity> afraid(LivingEntity you, ServerLevel sl) {
        List<LivingEntity> all = Spells.enemiesAround(you, sl, you.position(), DarknessPathway.sequenceOf(you) == 0 ? ALL : DarknessPathway.grownReach(you, 2, REACH));
        all.removeIf(one -> !Moods.isInHorror(one));
        return all;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> afraid = afraid(player, sl);
        if (afraid.isEmpty()) return DarknessPathway.refuse(player, "Nobody near you is in Horror.");
        stops(player, sl, afraid);
        return AbilityWheel.Result.DONE;
    }

    static void stops(LivingEntity you, ServerLevel sl, List<LivingEntity> afraid) {
        int sequence = Math.min(2, DarknessPathway.sequenceOf(you));
        for (LivingEntity one : afraid) {
            HorrorFx.heartStops(Eyes.all(sl), one, you);
            Later.run(sl, HorrorFx.HEART_STOPS, () -> {
                if (!you.isAlive() || !one.isAlive() || one.level() != sl) return;
                if (!DarknessPathway.great(one) && one.getHealth() < one.getMaxHealth() * DIES[sequence]) Spells.execute(you, one);
                else DarknessPathway.strike(you, one, DarknessGrowth.FRIGHT.floatAt(sequence), DarknessPathway.How.TRUE);
                if (!one.isAlive()) HorrorFx.diesOfFright(Eyes.all(sl), one);
            });
        }
    }
}
