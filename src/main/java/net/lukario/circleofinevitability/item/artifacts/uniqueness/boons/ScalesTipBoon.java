package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The scales tip: against something with more maximum health than the wielder, every blow is multiplied by
 * 1 + (how many times stronger it is - 1) x 'perShare', up to 'cap'. The bigger they are, the harder the law falls.
 */
public final class ScalesTipBoon implements UniquenessBoon {
    private final float perShare, cap;

    public ScalesTipBoon(float perShare, float cap) {
        this.perShare = perShare;
        this.cap = cap;
    }

    @Override
    public Component describe() {
        return Component.literal("The scales tip: the more health a foe has than you, the harder you hit it (up to x" + cap + ").");
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        float mine = Math.max(1f, w.player().getMaxHealth());
        if (victim.getMaxHealth() <= mine) return amount;
        return amount * Math.min(cap, 1f + (victim.getMaxHealth() - mine) / mine * perShare);
    }
}
