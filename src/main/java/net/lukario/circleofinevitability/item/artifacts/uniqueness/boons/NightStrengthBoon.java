package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Night Strength: in the dark the wielder takes up to 'cut' less (by mode) and deals up to 'bonus' more, both scaled
 * by how dark it is where they stand (Darkness.of).
 */
public final class NightStrengthBoon implements UniquenessBoon {
    private final float[] cut, bonus;

    public NightStrengthBoon(float[] cut, float[] bonus) {
        this.cut = cut;
        this.bonus = bonus;
    }

    @Override
    public Component describe() {
        return Component.literal("Night Strength: in the dark you take up to " + Math.round(cut[0] * 100) + "% less and deal up to x"
                + (1 + bonus[0]) + " (Active " + Math.round(cut[cut.length - 1] * 100) + "% and x" + (1 + bonus[bonus.length - 1]) + ").");
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        return amount * (1 + Darkness.scale(w.player(), w.at(bonus)));
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        return amount * (1 - Darkness.scale(w.player(), w.at(cut)));
    }
}
