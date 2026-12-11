package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The Past Reclaims: each time a turning uniqueness turns into mode 'beginMode', everything begins again: the wielder's
 * good effects (those that run out) are taken back, and 'xpLevels' experience levels with them.
 */
public final class PastReclaimsDrawback implements UniquenessDrawback {
    private final int beginMode, xpLevels;

    public PastReclaimsDrawback(int beginMode, int xpLevels) {
        this.beginMode = beginMode;
        this.xpLevels = xpLevels;
    }

    @Override
    public Component describe() {
        return Component.literal("The Past Reclaims: when the Circle begins again, everything does: your good effects are taken back, and "
                + xpLevels + " experience level" + (xpLevels == 1 ? "" : "s") + " with them.");
    }

    @Override
    public void modeSwitched(Wielder w, int to) {
        if (to != beginMode) return;
        var player = w.player();
        player.getActiveEffects().stream()
                .filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL && !e.isInfiniteDuration() && e.isVisible())
                .map(MobEffectInstance::getEffect).toList().forEach(player::removeEffect);
        if (player.experienceLevel > 0) player.giveExperienceLevels(-Math.min(xpLevels, player.experienceLevel));
        player.sendSystemMessage(Component.literal("Everything begins again. What you gained is the past's now.")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
