package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Foreseen: in mode 'mode' (the End, the future) the wielder sees what is coming. Every foe within 'radius' blocks
 * glows through walls and carries a crimson mark over its head, and the wielder's blows land 'bonus' harder on a
 * marked foe (their end is already written).
 */
public final class ForeseenBoon implements UniquenessBoon {
    private final int mode;
    private final double radius;
    private final float bonus;

    public ForeseenBoon(int mode, double radius, float bonus) {
        this.mode = mode;
        this.radius = radius;
        this.bonus = bonus;
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("Foreseen: every foe within " + (int) radius + " blocks glows through walls with a crimson mark "
                + "over it, and your blows land " + Math.round(bonus * 100) + "% harder on them.");
    }

    @Override
    public void second(Wielder w) {
        if (w.corruptionLevel() != mode) return;
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && e.isAlive() && e.distanceToSqr(player) <= radius * radius && PentUpPowerBoon.foe(player, e))) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false), player);
            ParticleShapes.spawn(level, AngelOfRedemptionFx.MARK, e.position().add(0, e.getBbHeight() + .45, 0));
        }
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (w.corruptionLevel() != mode || !PentUpPowerBoon.foe(w.player(), victim)
                || victim.distanceToSqr(w.player()) > radius * radius) return amount;
        return amount * (1 + bonus);
    }
}
