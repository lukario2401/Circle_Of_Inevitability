package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Seize: take what another has for a while (the Black Emperor's Usurp; reusable by any ability that steals).
 *
 *   Seize.effects(from, to, 400)                         its helpful effects move to you (each at most 20 s), gone from it
 *   Seize.attribute(from, to, Attributes.ARMOR, .5, 10, 400, "usurp")
 *                                                        it loses half its armor for 20 s; you gain that much (up to 10)
 *
 * Attribute changes are transient (never saved), each named by its own id so a second seizure replaces the first,
 * and they wear off by themselves.
 */
public final class Seize {
    private Seize() {}

    /** Moves every helpful effect of 'from' to 'to', each for at most 'maxTicks'. Returns how many moved. */
    public static int effects(LivingEntity from, LivingEntity to, int maxTicks) {
        List<MobEffectInstance> taken = new ArrayList<>();
        for (MobEffectInstance effect : from.getActiveEffects())
            if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) taken.add(effect);
        for (MobEffectInstance effect : taken) {
            Holder<MobEffect> kind = effect.getEffect();
            from.removeEffect(kind);
            int ticks = effect.isInfiniteDuration() ? maxTicks : Math.min(maxTicks, effect.getDuration());
            to.addEffect(new MobEffectInstance(kind, ticks, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), true));
        }
        return taken.size();
    }

    /**
     * 'from' loses 'share' of 'attribute' for 'ticks'; 'to' gains what it lost, at most 'cap'. Returns the amount gained
     * (0: it had none of it).
     */
    public static double attribute(LivingEntity from, LivingEntity to, Holder<Attribute> attribute, double share, double cap,
                                   int ticks, String name) {
        AttributeInstance theirs = from.getAttribute(attribute), ours = to.getAttribute(attribute);
        if (theirs == null || ours == null || !(from.level() instanceof ServerLevel level)) return 0;
        Identifier lost = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "seize_lost_" + name);
        Identifier gained = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "seize_gained_" + name);
        theirs.removeModifier(lost);
        double amount = Math.min(cap, Math.max(0, theirs.getValue()) * share);
        if (amount <= 0) return 0;
        theirs.addTransientModifier(new AttributeModifier(lost, -share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        ours.removeModifier(gained);
        ours.addTransientModifier(new AttributeModifier(gained, amount, AttributeModifier.Operation.ADD_VALUE));
        Later.run(level, ticks, () -> {
            theirs.removeModifier(lost);
            ours.removeModifier(gained);
        });
        return amount;
    }
}
