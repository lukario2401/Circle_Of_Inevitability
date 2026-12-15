package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Contempt of court: killing an innocent (by any means: arrows, fire, abilities) brings the gavel down on the wielder.
 * Each contempt within 'memoryTicks' of the last one counts up: damage[count-1] (the last entry from then on) that
 * nothing softens, and Slowness and Weakness for 'sentenceTicks'.
 */
public final class ContemptOfCourtDrawback implements UniquenessDrawback {
    private static final String COUNT = "contempt_count", AT = "contempt_at";

    private final float[] damage;
    private final int memoryTicks, sentenceTicks;

    public ContemptOfCourtDrawback(float[] damage, int memoryTicks, int sentenceTicks) {
        this.damage = damage;
        this.memoryTicks = memoryTicks;
        this.sentenceTicks = sentenceTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Contempt of court: kill an innocent and the gavel falls on you for " + damage[0] + " damage, more each "
                + "time (up to " + damage[damage.length - 1] + "), with Slowness and Weakness.");
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (!UniquenessItem.bites(this, w) || !JusticiarCourt.innocent(w.player(), victim)) return;
        long now = w.level().getGameTime();
        int count = now - w.state().getLongOr(AT, Long.MIN_VALUE / 2) <= memoryTicks ? w.state().getIntOr(COUNT, 0) + 1 : 1;
        w.state().putInt(COUNT, count);
        w.state().putLong(AT, now);
        float amount = damage[Math.min(count, damage.length) - 1];
        ServerPlayer player = w.player();
        w.reveal(this);
        HandOfOrderFx.speak(w.level(), player, HandOfOrderFx.Word.GUILTY);
        HandOfOrderFx.judged(w.level(), player, Math.min(4, count));
        Later.run(w.level(), 6, () -> {
            if (!player.isAlive()) return;
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), amount);
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, sentenceTicks, Math.min(2, count - 1)));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, sentenceTicks, Math.min(2, count - 1)));
            player.sendOverlayMessage(Component.literal("Contempt of court. The innocent were yours to protect.")
                    .withStyle(ChatFormatting.RED));
        });
    }
}
