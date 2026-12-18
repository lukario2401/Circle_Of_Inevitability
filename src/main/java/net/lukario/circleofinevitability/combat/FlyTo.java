package net.lukario.circleofinevitability.combat;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * A little light that flies from a spot to a creature that may be moving: a soul going into a glove or lantern, a
 * spark drawn into a wand, essence pulled out of a corpse. Server side, made of particles only (nothing to hit or
 * stop it), and it follows the creature as it moves, so it always arrives where the creature is now.
 * docs/SPELL_KIT.md, "FlyTo".
 *
 *   FlyTo.fly(sl, victim.getEyePosition(), player, HangedMan::glovePos,     // where on the creature it lands
 *           ParticleTypes.SOUL, ParticleTypes.SOUL_FIRE_FLAME, 16, .8,     // head, trail, ticks, arc height
 *           () -> Spells.sound(sl, HangedMan.glovePos(player), SoundEvents.SOUL_ESCAPE.value(), 1f, 1.2f));
 *
 * It stops without arriving if the creature dies, leaves the level or is removed. 'arrived' runs once, on the last
 * tick, only if it got there.
 */
public final class FlyTo {
    private FlyTo() {}

    /** Lands at the creature's chest. */
    public static void fly(ServerLevel sl, Vec3 from, Entity target, ParticleOptions head, @Nullable ParticleOptions trail,
                           int ticks, double arc, @Nullable Runnable arrived) {
        fly(sl, from, target, e -> e.position().add(0, e.getBbHeight() * .6, 0), head, trail, ticks, arc, arrived);
    }

    /**
     * Flies over 'ticks' ticks (at least 1) from 'from' to aim(target), curving up to 'arc' blocks above the straight
     * line on the way (0: straight). 'head' is drawn where it is each tick, 'trail' (if any) a little behind it.
     */
    public static void fly(ServerLevel sl, Vec3 from, Entity target, Function<Entity, Vec3> aim, ParticleOptions head,
                           @Nullable ParticleOptions trail, int ticks, double arc, @Nullable Runnable arrived) {
        int total = Math.max(1, ticks);
        Vec3[] last = {from};
        Later.repeat(sl, 1, total + 1, tick -> {
            if (!target.isAlive() || target.isRemoved() || target.level() != sl) return false;
            double t = Math.min(1, (tick + 1) / (double) total);
            double eased = t * t * (3 - 2 * t);                               // slow start, slow landing
            Vec3 to = aim.apply(target);
            Vec3 at = from.lerp(to, eased).add(0, Math.sin(Math.PI * t) * arc, 0);
            sl.sendParticles(head, at.x, at.y, at.z, 2, .03, .03, .03, 0);
            if (trail != null) {
                Vec3 behind = last[0].lerp(at, .5);
                sl.sendParticles(trail, behind.x, behind.y, behind.z, 1, .02, .02, .02, 0);
            }
            last[0] = at;
            if (t >= 1) {
                if (arrived != null) arrived.run();
                return false;
            }
            return true;
        });
    }
}
