package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * All Things Rest: after standing still 'stillSeconds' in the dark (at least 'minDark'), ordinary mobs within 'radius'
 * (by mode) fall asleep where they stand for 'sleepTicks' or until hurt (status/Slumber). Bosses and players only drowse.
 */
public final class AllThingsRestBoon implements UniquenessBoon {
    static final String STILL = "rest_still", AT_X = "rest_x", AT_Y = "rest_y", AT_Z = "rest_z";
    /** On a mob: the game time until which it sleeps by this power (DreamHarvestBoon reads it). */
    public static final String LULLED = "circle_of_inevitability_lulled_until";

    private final int stillSeconds, sleepTicks;
    private final double[] radius;
    private final float minDark;

    public AllThingsRestBoon(int stillSeconds, double[] radius, float minDark, int sleepTicks) {
        this.stillSeconds = stillSeconds;
        this.radius = radius;
        this.minDark = minDark;
        this.sleepTicks = sleepTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("All Things Rest: stand still " + stillSeconds + " s in the dark and ordinary mobs within "
                + (int) radius[0] + " blocks (Active " + (int) radius[radius.length - 1] + ") fall asleep where they stand until hurt. "
                + "Bosses and players only grow slow and heavy.");
    }

    @Override
    public void second(Wielder w) {
        var player = w.player();
        var state = w.state();
        Vec3 at = player.position();
        boolean still = at.distanceToSqr(new Vec3(state.getDoubleOr(AT_X, 0), state.getDoubleOr(AT_Y, 0), state.getDoubleOr(AT_Z, 0))) < .01;
        state.putDouble(AT_X, at.x);
        state.putDouble(AT_Y, at.y);
        state.putDouble(AT_Z, at.z);
        int seconds = still ? state.getIntOr(STILL, 0) + 1 : 0;
        state.putInt(STILL, seconds);
        if (seconds < stillSeconds || Darkness.of(player) < minDark) return;
        for (LivingEntity enemy : Spells.enemiesAround(player, w.level(), at, w.at(radius))) {
            if (enemy instanceof Mob mob && !Spells.isBoss(mob)) {
                if (!Slumber.isAsleep(mob) && Slumber.put(mob, sleepTicks, Slumber.Kind.SLEEP))
                    Timers.of(mob.getPersistentData(), w.level().getGameTime()).start(LULLED, sleepTicks);
            } else {
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, true));
                enemy.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 40, 1, false, true));
            }
        }
    }
}
