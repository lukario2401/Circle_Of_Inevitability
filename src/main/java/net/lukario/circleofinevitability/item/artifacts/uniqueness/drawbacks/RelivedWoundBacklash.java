package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * A DemandsDrawback backlash: the wielder relives their last wound (LedgerOfSufferingsBoon.lastWound), at least
 * 'minHearts', and 'perStreak' times more for each demand broken in a row. It is never softened, and it is not written
 * in the ledger.
 */
public final class RelivedWoundBacklash implements DemandsDrawback.Backlash {
    private final float minHearts, perStreak, maxHearts;

    public RelivedWoundBacklash(float minHearts, float perStreak, float maxHearts) {
        this.minHearts = minHearts;
        this.perStreak = perStreak;
        this.maxHearts = maxHearts;
    }

    @Override
    public String describe() {
        return "you relive your last wound (at least " + (int) minHearts + " heart" + (minHearts == 1 ? "" : "s") + ", more for each broken in a row)";
    }

    @Override
    public void strike(Wielder w, int streak) {
        var player = w.player();
        float wound = Math.max(minHearts * 2, LedgerOfSufferingsBoon.lastWound(w));
        float amount = Math.min(maxHearts * 2, wound * (1 + perStreak * (streak - 1))) * w.strength();
        player.invulnerableTime = 0;
        player.hurtServer(w.level(), w.uniqueness().damage(w.level()), amount);
        w.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 8, .3, .5, .3, .1);
        w.hear(SoundEvents.BELL_RESONATE, .7f, .5f);
        player.sendSystemMessage(Component.literal("You missed a step. The old wound opens again.").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
    }
}
