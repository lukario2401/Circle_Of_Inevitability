package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Out of the Dark (from mode 'fromMode'): a blow at a mob that is not hunting the wielder (asleep, wandering, after
 * someone else) is 'multiplier' times as hard.
 */
public final class AmbushBoon implements UniquenessBoon {
    private final int fromMode;
    private final float multiplier;

    public AmbushBoon(int fromMode, float multiplier) {
        this.fromMode = fromMode;
        this.multiplier = multiplier;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("Out of the Dark: blows at mobs that are not hunting you strike x" + multiplier + ".");
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof Mob mob) || mob.getTarget() == w.player()) return amount;
        w.level().sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY() + victim.getBbHeight() / 2, victim.getZ(), 10, .2, .3, .2, .05);
        return amount * multiplier;
    }
}
