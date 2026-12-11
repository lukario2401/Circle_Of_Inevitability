package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Destined Fate: every 'everyNthCircle'-th circle a turning uniqueness closes (Uniqueness.CIRCLES), the wielder's fate is
 * fixed for a moment: full health, every harmful effect gone, 'absorptionHearts' hearts of Absorption for
 * 'absorptionSeconds' seconds, and for 'untouchableSeconds' seconds nothing hurts them (the uniqueness's own price
 * still does).
 */
public final class DestinedFateBoon implements UniquenessBoon {
    static final String UNTIL = "destined_fate_until";

    private final int everyNthCircle, absorptionHearts, absorptionSeconds, untouchableSeconds;

    public DestinedFateBoon(int everyNthCircle, int absorptionHearts, int absorptionSeconds, int untouchableSeconds) {
        this.everyNthCircle = Math.max(1, everyNthCircle);
        this.absorptionHearts = absorptionHearts;
        this.absorptionSeconds = absorptionSeconds;
        this.untouchableSeconds = untouchableSeconds;
    }

    @Override
    public Component describe() {
        return Component.literal("Destined Fate: as every " + (everyNthCircle == 1 ? "" : ordinal(everyNthCircle) + " ")
                + "circle closes, your fate is fixed: full health, every harm undone, " + absorptionHearts + " hearts of Absorption, and for "
                + untouchableSeconds + " s nothing can hurt you.");
    }

    /** True while the wielder cannot be hurt. */
    public static boolean untouchable(Wielder w) {
        return w.level().getGameTime() < w.state().getLongOr(UNTIL, 0L);
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to != 0 || from != w.uniqueness().levels().size() - 1) return;
        int circles = w.state().getIntOr(Uniqueness.CIRCLES, 0);
        if (circles <= 0 || circles % everyNthCircle != 0) return;
        fix(w);
    }

    /** Fixes the wielder's fate now. */
    public void fix(Wielder w) {
        var player = w.player();
        Healing.apply(player, player.getMaxHealth());
        player.clearFire();
        player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .map(MobEffectInstance::getEffect).toList().forEach(player::removeEffect);
        if (absorptionHearts > 0)
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, absorptionSeconds * 20, Math.max(0, absorptionHearts / 2 - 1)));
        w.state().putLong(UNTIL, w.level().getGameTime() + untouchableSeconds * 20L);
        AngelOfRedemptionFx.flash(w.level(), AngelOfRedemptionFx.DESTINED_FATE, player.position().add(0, 1.2, 0), player.getYRot(),
                AngelOfRedemptionFx.HOLY_GOLD, 2f, 40);
        w.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 60, .6, 1, .6, .08);
        w.hear(SoundEvents.TOTEM_USE, .6f, 1.2f);
        player.sendSystemMessage(Component.literal("The circle closes as it was destined to. For a moment, so is your fate.")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD, ChatFormatting.ITALIC));
        w.reveal(this);
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (!untouchable(w)) return amount;
        w.level().sendParticles(ParticleTypes.ENCHANTED_HIT, w.player().getX(), w.player().getY() + 1, w.player().getZ(), 6, .3, .4, .3, .1);
        return 0;
    }

    /** "2nd", "3rd", "4th"... */
    private static String ordinal(int n) {
        return switch (n) { case 2 -> "2nd"; case 3 -> "3rd"; default -> n + "th"; };
    }
}
