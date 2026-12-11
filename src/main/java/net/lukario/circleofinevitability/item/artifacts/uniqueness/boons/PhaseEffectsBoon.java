package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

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
public final class PhaseEffectsBoon implements UniquenessBoon {
    private record Effect(Holder<MobEffect> effect, int amplifier) {}

    private final String name, text;
    private final int mode;
    private final List<Effect> effects = new ArrayList<>();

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

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal(name + ": " + text);
    }

    @Override
    public void second(Wielder w) {
        if (mode >= 0 && w.corruptionLevel() != mode) return;
        for (Effect e : effects)
            w.player().addEffect(new MobEffectInstance(e.effect(), 50, e.amplifier(), true, false, true));
    }
}
