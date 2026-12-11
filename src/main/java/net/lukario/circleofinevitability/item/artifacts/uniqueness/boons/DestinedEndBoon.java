package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;

/**
 * The Destined End (in mode 'mode', -1: any): a blow that leaves its victim at or under 'threshold' of its maximum
 * health ends it. Players and bosses (the Wither, the Ender Dragon) are spared: the blow hurts them double instead.
 */
public final class DestinedEndBoon implements UniquenessBoon {
    private final int mode;
    private final float threshold;

    public DestinedEndBoon(int mode, float threshold) {
        this.mode = mode;
        this.threshold = threshold;
    }

    @Override
    public Component describe() {
        return Component.literal("The Destined End: a blow that leaves a creature at " + Math.round(threshold * 100)
                + "% of its health or less ends it (players and bosses take double instead).");
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (mode >= 0 && w.corruptionLevel() != mode) return amount;
        if (victim.getHealth() - amount > victim.getMaxHealth() * threshold) return amount;
        if (victim instanceof Player || victim instanceof WitherBoss || victim instanceof EnderDragon) return amount * 2;
        w.level().sendParticles(ParticleTypes.SOUL, victim.getX(), victim.getY() + victim.getBbHeight() / 2, victim.getZ(), 16, .3, .4, .3, .05);
        w.hear(SoundEvents.BELL_BLOCK, .6f, .5f);
        w.reveal(this);
        return amount + victim.getHealth() + victim.getAbsorptionAmount() + victim.getMaxHealth();
    }
}
