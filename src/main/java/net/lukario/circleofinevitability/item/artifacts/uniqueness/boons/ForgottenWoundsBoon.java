package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Forgotten Wounds (from mode 'fromMode'): after 'calmTicks' unhurt, every 'everyTicks' the night hides the wielder's
 * harm: every harmful effect is forgotten and they heal 'heal' health.
 */
public final class ForgottenWoundsBoon implements UniquenessBoon {
    static final String HURT_AT = "forgotten_wounds_hurt_at";

    private final int fromMode, calmTicks, everyTicks;
    private final float heal;

    public ForgottenWoundsBoon(int fromMode, int calmTicks, int everyTicks, float heal) {
        this.fromMode = fromMode;
        this.calmTicks = calmTicks;
        this.everyTicks = everyTicks;
        this.heal = heal;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("Forgotten Wounds: " + calmTicks / 20 + " s unhurt and the night hides your harm: every "
                + everyTicks / 20 + " s your harmful effects are forgotten and you heal " + (int) (heal / 2) + " hearts.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount > 0) w.state().putLong(HURT_AT, w.level().getGameTime());
        return amount;
    }

    @Override
    public void second(Wielder w) {
        long now = w.level().getGameTime();
        if (now - w.state().getLongOr(HURT_AT, 0L) < calmTicks || now % everyTicks >= 20) return;
        var player = w.player();
        player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .map(e -> e.getEffect()).toList().forEach(player::removeEffect);
        if (player.getHealth() < player.getMaxHealth()) Healing.apply(player, heal);
    }
}
