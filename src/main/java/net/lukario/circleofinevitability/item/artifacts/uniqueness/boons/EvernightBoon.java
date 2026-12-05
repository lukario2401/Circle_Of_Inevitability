package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Evernight Walks With You: a sphere of night ('radius' by mode) follows the wielder. Mobs inside it see them only
 * from close by (their sight is cut to 'visibility' in the dark), and shots fired at them from inside drift off with
 * 'drift' chance. From mode 'afflictFrom' on, enemies inside are also blinded by Darkness and weakened.
 */
public final class EvernightBoon implements UniquenessBoon {
    private final double[] radius;
    private final double[] visibility;
    private final float[] drift;
    private final int afflictFrom;

    public EvernightBoon(double[] radius, double[] visibility, float[] drift, int afflictFrom) {
        this.radius = radius;
        this.visibility = visibility;
        this.drift = drift;
        this.afflictFrom = afflictFrom;
    }

    @Override
    public Component describe() {
        return Component.literal("Evernight Walks With You: a sphere of night (" + (int) radius[0] + " blocks, Active "
                + (int) radius[radius.length - 1] + ") follows you even at noon. Mobs in it see you only from close by, and their shots drift off "
                + Math.round(drift[0] * 100) + "% of the time (Active " + Math.round(drift[drift.length - 1] * 100)
                + "%). Active: enemies in it are blinded and weakened.");
    }

    @Override
    public double visibility(Wielder w, @Nullable Entity looker) {
        if (looker == null || looker.distanceTo(w.player()) > w.at(radius)) return 1;
        float dark = Darkness.of(w.player());
        return 1 - (1 - w.at(visibility)) * Math.max(.5f, dark);   // the sphere's night: at least half, even at noon
    }

    @Override
    public boolean deflects(Wielder w, Projectile shot) {
        if (shot.getOwner() == null || shot.getOwner().distanceTo(w.player()) > w.at(radius)) return false;
        if (w.player().getRandom().nextFloat() >= w.at(drift)) return false;
        Vec3 motion = shot.getDeltaMovement();
        double turn = (w.player().getRandom().nextBoolean() ? 1 : -1) * (.6 + w.player().getRandom().nextDouble() * .6);
        shot.setDeltaMovement(motion.yRot((float) turn).add(0, .15, 0));
        w.level().sendParticles(ParticleTypes.SQUID_INK, shot.getX(), shot.getY(), shot.getZ(), 6, .15, .15, .15, .01);
        return true;
    }

    @Override
    public void second(Wielder w) {
        var player = w.player();
        double r = w.at(radius);
        var random = player.getRandom();
        for (int i = 0; i < 8; i++) {                                    // the night around them, drifting
            Vec3 at = player.position().add((random.nextDouble() - .5) * r * 1.4, random.nextDouble() * 3, (random.nextDouble() - .5) * r * 1.4);
            w.level().sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 1, .2, .2, .2, 0);
        }
        if (w.corruptionLevel() < afflictFrom) return;
        for (LivingEntity enemy : Spells.enemiesAround(player, w.level(), player.position(), r)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
        }
    }
}
