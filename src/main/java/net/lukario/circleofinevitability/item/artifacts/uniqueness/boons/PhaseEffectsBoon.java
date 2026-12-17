package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;

/**
 * Effects that last as long as the uniqueness is in mode 'mode' (-1: any mode) and works for the wielder:
 *   new PhaseEffectsBoon("What Was Endures", 0, "you endure: Resistance I and Regeneration I.")
 *           .effect(MobEffects.RESISTANCE, 0).effect(MobEffects.REGENERATION, 0)
 */
public final class PhaseEffectsBoon implements UniquenessBoon, OnlyInMode.Bound {
    private record Effect(Holder<MobEffect> effect, int amplifier) {}

    private final String name, text;
    private final int mode;
    private final List<Effect> effects = new ArrayList<>();
    private float taken = 1, dealt = 1, killHeal = 0;

    public PhaseEffectsBoon(String name, int mode, String text) {
        this.name = name;
        this.mode = mode;
        this.text = text;
    }

    /** Adds an effect at this amplifier (0 = level I). */
    public PhaseEffectsBoon effect(Holder<MobEffect> effect, int amplifier) {
        effects.add(new Effect(effect, amplifier));
        return this;
    }

    /** In its mode, damage taken is multiplied by 'share' (.6: 40% less). */
    public PhaseEffectsBoon taken(float share) { this.taken = share; return this; }

    /** In its mode, damage dealt is multiplied by 'multiplier'. */
    public PhaseEffectsBoon dealt(float multiplier) { this.dealt = multiplier; return this; }

    /** In its mode, each kill heals this share of the victim's maximum health. */
    public PhaseEffectsBoon killHeal(float share) { this.killHeal = share; return this; }

    @Override public int mode() { return mode; }

    private boolean in(Wielder w) { return OnlyInMode.in(w, mode); }

    @Override
    public float taken(Wielder w, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return in(w) && !source.is(w.uniqueness().damageType()) ? amount * taken : amount;
    }

    @Override
    public float dealt(Wielder w, net.minecraft.world.entity.LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return in(w) ? amount * dealt : amount;
    }

    @Override
    public void killed(Wielder w, net.minecraft.world.entity.LivingEntity victim) {
        if (!in(w) || killHeal <= 0) return;
        net.lukario.circleofinevitability.combat.Healing.apply(w.player(), victim.getMaxHealth() * killHeal);
        w.level().sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, w.player().getX(), w.player().getY() + 2, w.player().getZ(), 3, .3, .1, .3, 0);
    }

    @Override
    public Component describe() {
        return Component.literal(name + ": " + text);
    }

    @Override
    public void second(Wielder w) {
        if (!in(w)) return;
        for (Effect e : effects)
            w.player().addEffect(new MobEffectInstance(e.effect(), 50, e.amplifier(), true, false, true));
    }
}
