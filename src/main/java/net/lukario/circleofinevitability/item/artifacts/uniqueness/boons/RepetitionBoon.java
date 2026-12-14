package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Repetition (in mode 'mode', -1: any): every 'everyNth' blow of the wielder happens again 'delayTicks' later, at
 * 'share' of its strength. The repeated blow is not counted and never repeats itself.
 */
public final class RepetitionBoon implements UniquenessBoon {
    static final String COUNT = "repetition_count";
    private static boolean repeating;

    private final int mode, everyNth, delayTicks;
    private final float share;

    public RepetitionBoon(int mode, int everyNth, float share, int delayTicks) {
        this.mode = mode;
        this.everyNth = Math.max(1, everyNth);
        this.share = share;
        this.delayTicks = delayTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Repetition: every " + ordinal(everyNth) + " blow you strike happens again a moment later, at "
                + Math.round(share * 100) + "% of its strength.");
    }

    private static String ordinal(int n) {
        return switch (n) { case 1 -> "single"; case 2 -> "2nd"; case 3 -> "3rd"; default -> n + "th"; };
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (repeating || amount <= 0 || (mode >= 0 && w.corruptionLevel() != mode)) return amount;
        int count = w.state().getIntOr(COUNT, 0) + 1;
        w.state().putInt(COUNT, count % everyNth);
        if (count < everyNth) return amount;
        var player = w.player();
        var level = w.level();
        float again = amount * share;
        Later.run(level, delayTicks, () -> {
            if (!victim.isAlive() || !player.isAlive()) return;
            repeating = true;
            try {
                victim.invulnerableTime = 0;
                victim.hurtServer(level, level.damageSources().indirectMagic(player, player), again);
            } finally {
                repeating = false;
            }
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY() + victim.getBbHeight() / 2, victim.getZ(), 12, .3, .3, .3, .1);
            level.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .8f, .6f);
            // The same blow, seen again: the loop's arrows round the one struck and a pale echo of the wielder.
            net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.loopLook(level, victim);
            net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.flash(level,
                    net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.PAST_SELF,
                    player.position(), player.getYRot(),
                    net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.RIVER_BLUE, .95f, 10);
        });
        return amount;
    }
}
