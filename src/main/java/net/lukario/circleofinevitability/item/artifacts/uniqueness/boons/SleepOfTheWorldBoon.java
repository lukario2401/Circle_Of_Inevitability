package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * The World Sleeps (from mode 'fromMode'): ordinary mobs never notice the wielder on their own. Only one they have
 * hurt in the last 'provokedTicks' may hunt them; bosses are not lulled.
 */
public final class SleepOfTheWorldBoon implements UniquenessBoon {
    static final String PROVOKED = "circle_of_inevitability_world_sleeps_provoked";

    private final int fromMode, provokedTicks;

    public SleepOfTheWorldBoon(int fromMode, int provokedTicks) {
        this.fromMode = fromMode;
        this.provokedTicks = provokedTicks;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("The World Sleeps: ordinary mobs never notice you on their own; only those you hurt (for "
                + provokedTicks / 20 + " s) can hunt you.");
    }

    @Override
    public boolean refusesTarget(Wielder w, Mob mob) {
        return !Spells.isBoss(mob) && mob.getPersistentData().getLongOr(PROVOKED, 0L) < w.level().getGameTime();
    }

    @Override
    public void struck(Wielder w, LivingEntity victim) {
        victim.getPersistentData().putLong(PROVOKED, w.level().getGameTime() + provokedTicks);
    }
}
