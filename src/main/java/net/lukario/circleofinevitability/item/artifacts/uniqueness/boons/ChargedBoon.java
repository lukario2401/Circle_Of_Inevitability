package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Charged: whoever hurts the wielder stands Charged for 'ticks' (it glows, Due Process no longer shields it) and takes
 * 'multiplier' times the damage from the wielder while the charge lasts.
 */
public final class ChargedBoon implements UniquenessBoon {
    private final int ticks;
    private final float multiplier;

    public ChargedBoon(int ticks, float multiplier) {
        this.ticks = ticks;
        this.multiplier = multiplier;
    }

    public int ticks() { return ticks; }

    @Override
    public Component describe() {
        return Component.literal("Charged: whoever hurts you glows for " + ticks / 20 + " s and takes x" + multiplier
                + " damage from you while the charge stands.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker && attacker != w.player())
            JusticiarCourt.charge(w.level(), w.player(), attacker, ticks);
        return amount;
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        return JusticiarCourt.charged(w.player(), victim) ? amount * multiplier : amount;
    }
}
