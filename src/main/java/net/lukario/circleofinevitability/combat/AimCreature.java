package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Any creature the caster means, friend or foe: the one under the crosshair, or else the one nearest to the crosshair
 * in a narrow cone in front (so a small or moving target is not missed by a pixel). For abilities that act on whoever
 * you look at whichever side they are on: giving a bar away (the Wheel of Fortune), a swap, a mark.
 *
 *   LivingEntity who = AimCreature.pick(player, sl, 16, 20);      // 16 blocks, 20 degrees around the crosshair
 *
 * Never the caster, never someone an ability may not pick (Spells.canBeChosen: an Unnoticed mind, a veil), never an
 * armor stand or a spectator, never through walls. Spells.aimEnemy / aimAlly pick one side only.
 */
public final class AimCreature {

    private AimCreature() {}

    /** The creature the caster aims at within 'range', else the nearest to the crosshair within 'halfAngle' degrees; null if none. */
    public static @Nullable LivingEntity pick(LivingEntity caster, ServerLevel sl, double range, double halfAngle) {
        LivingEntity under = Spells.aimLiving(caster, sl, range, false, e -> allowed(caster, e));
        if (under != null) return under;
        return inCone(caster, sl, range, halfAngle);
    }

    /** The creature nearest to the crosshair (by angle) within 'range' and 'halfAngle' degrees of it; null if none. */
    public static @Nullable LivingEntity inCone(LivingEntity caster, ServerLevel sl, double range, double halfAngle) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle().normalize();
        double minCos = Math.cos(Math.toRadians(Math.clamp(halfAngle, 0, 90)));
        LivingEntity best = null;
        double bestCos = -2;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range),
                e -> allowed(caster, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist < 1e-4 || dist > range) continue;
            double cos = to.scale(1 / dist).dot(look);
            if (cos < minCos || cos <= bestCos || !caster.hasLineOfSight(e)) continue;
            best = e;
            bestCos = cos;
        }
        return best;
    }

    /** True if 'target' can be picked by 'caster' this way: alive, not them, not hidden from abilities. */
    public static boolean allowed(LivingEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !target.isSpectator() && !(target instanceof ArmorStand)
                && Spells.canBeChosen(caster, target);
    }
}
