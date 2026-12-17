package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;

/**
 * Concealed: a mob hunting the wielder that cannot see them for 'forgetSeconds' forgets them entirely, and cannot
 * think of them again for 'graceTicks' unless they hurt it.
 */
public final class ConcealedBoon implements UniquenessBoon {
    static final String LOST = "circle_of_inevitability_concealed_lost", FORGOT = "circle_of_inevitability_concealed_forgot";

    private final int forgetSeconds, graceTicks;

    public ConcealedBoon(int forgetSeconds, int graceTicks) {
        this.forgetSeconds = forgetSeconds;
        this.graceTicks = graceTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Concealed: an enemy that loses sight of you for " + forgetSeconds + " s forgets you were ever there.");
    }

    @Override
    public void second(Wielder w) {
        var player = w.player();
        for (Mob mob : w.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48), m -> m.getTarget() == player)) {
            var data = mob.getPersistentData();
            if (mob.hasLineOfSight(player)) {
                data.remove(LOST);
                continue;
            }
            int lost = data.getIntOr(LOST, 0) + 1;
            data.putInt(LOST, lost);
            if (lost < forgetSeconds) continue;
            data.remove(LOST);
            Timers.of(data, w.level().getGameTime()).start(FORGOT, graceTicks);
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    @Override
    public boolean refusesTarget(Wielder w, Mob mob) {
        return Timers.of(mob.getPersistentData(), w.level().getGameTime()).active(FORGOT) && mob.getLastHurtByMob() != w.player();
    }

    @Override
    public void struck(Wielder w, net.minecraft.world.entity.LivingEntity victim) {
        Timers.clear(victim, FORGOT);
    }
}
