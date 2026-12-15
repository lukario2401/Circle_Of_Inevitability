package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Sentence carried out: a blow that would leave something Charged under 'threshold' of its maximum health executes
 * it outright. Bosses and players cannot be executed; instead, once every 'heavyCooldownTicks', a blow on a Charged one
 * lands 'heavy' times as hard.
 */
public final class SentenceCarriedOutBoon implements UniquenessBoon {
    private static final String HEAVY_AT = "sentence_heavy_at";

    private final float threshold, heavy;
    private final int heavyCooldownTicks;

    public SentenceCarriedOutBoon(float threshold, float heavy, int heavyCooldownTicks) {
        this.threshold = threshold;
        this.heavy = heavy;
        this.heavyCooldownTicks = heavyCooldownTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Sentence carried out: a Charged foe your blow leaves under " + Math.round(threshold * 100)
                + "% health is executed. Bosses and players take x" + heavy + " instead, once every "
                + heavyCooldownTicks / 20 + " s.");
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0 || !victim.isAlive() || !JusticiarCourt.charged(w.player(), victim)) return amount;
        if (Spells.isBoss(victim) || victim instanceof Player) {
            long now = w.level().getGameTime();
            if (now - w.state().getLongOr(HEAVY_AT, Long.MIN_VALUE / 2) < heavyCooldownTicks) return amount;
            w.state().putLong(HEAVY_AT, now);
            HandOfOrderFx.executionStrike(w.level(), w.player(), victim, false);
            return amount * heavy;
        }
        if ((victim.getHealth() - amount) / victim.getMaxHealth() >= threshold) return amount;
        HandOfOrderFx.speak(w.level(), w.player(), HandOfOrderFx.Word.EXECUTE, 0.55f, false);
        HandOfOrderFx.executionStrike(w.level(), w.player(), victim, true);
        return victim.getHealth() + victim.getAbsorptionAmount() + 1000f;
    }
}
