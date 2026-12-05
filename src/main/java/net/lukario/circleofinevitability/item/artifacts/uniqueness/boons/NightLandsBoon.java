package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Night Lands With You: the wielder never takes fall damage, and landing from 'minDistance' blocks or more sends
 * out a wave of darkness ('radius' plus half the fall) that blinds and slows enemies, and hurts them
 * 'damagePerBlock' (by mode) for each block fallen.
 */
public final class NightLandsBoon implements UniquenessBoon {
    private final double minDistance, radius;
    private final float[] damagePerBlock;

    public NightLandsBoon(double minDistance, double radius, float[] damagePerBlock) {
        this.minDistance = minDistance;
        this.radius = radius;
        this.damagePerBlock = damagePerBlock;
    }

    @Override
    public Component describe() {
        return Component.literal("The Night Lands With You: no fall damage, ever. A fall of " + (int) minDistance
                + "+ blocks sends out a wave of darkness that blinds and slows enemies (Active: and hurts them).");
    }

    @Override
    public boolean landed(Wielder w, double distance) {
        if (distance < minDistance) return true;
        var player = w.player();
        double r = radius + distance / 2;
        float damage = (float) (w.at(damagePerBlock) * Math.min(distance, 40));
        for (LivingEntity enemy : Spells.enemiesAround(player, w.level(), player.position(), r)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
            if (damage > 0) enemy.hurtServer(w.level(), player.damageSources().playerAttack(player), damage);
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            w.level().sendParticles(ParticleTypes.SQUID_INK, player.getX() + Math.cos(a) * r * .6, player.getY() + .2,
                    player.getZ() + Math.sin(a) * r * .6, 3, .3, .1, .3, .02);
        }
        Spells.sound(w.level(), player.position(), SoundEvents.WARDEN_SONIC_BOOM, .5f, .4f);
        return true;
    }
}
