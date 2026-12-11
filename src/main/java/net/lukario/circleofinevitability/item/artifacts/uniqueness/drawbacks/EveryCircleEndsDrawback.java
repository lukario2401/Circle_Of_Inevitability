package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/**
 * Every Circle Ends Something: when a turning uniqueness closes a circle (turns back into mode 0), something must have
 * ended in it: a life taken by the wielder. If nothing did, the circle ends a part of them: 'hearts' hearts, more for
 * each empty circle in a row (at most 'maxHearts'). Nothing softens it.
 */
public final class EveryCircleEndsDrawback implements UniquenessDrawback {
    static final String ENDED = "circle_ended", EMPTY = "circle_empty";
    private final float hearts, maxHearts;

    public EveryCircleEndsDrawback(float hearts, float maxHearts) {
        this.hearts = hearts;
        this.maxHearts = maxHearts;
    }

    @Override
    public Component describe() {
        return Component.literal("Every Circle Ends Something: end a life in every circle. If none ends, the circle ends a part of you: "
                + (int) hearts + " hearts, more for each empty circle in a row.");
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        w.state().putBoolean(ENDED, true);
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to != 0 || from != w.uniqueness().levels().size() - 1) return;     // only a circle closing (End -> Beginning)
        boolean ended = w.state().getBooleanOr(ENDED, false);
        w.state().putBoolean(ENDED, false);
        if (ended) {
            w.state().putInt(EMPTY, 0);
            return;
        }
        int empty = w.state().getIntOr(EMPTY, 0) + 1;
        w.state().putInt(EMPTY, empty);
        var player = w.player();
        player.invulnerableTime = 0;
        player.hurtServer(w.level(), w.uniqueness().damage(w.level()), Math.min(maxHearts, hearts * empty) * 2 * w.strength());
        w.level().sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1, player.getZ(), 20, .3, .6, .3, .02);
        w.hear(SoundEvents.BELL_BLOCK, 1f, .4f);
        player.sendSystemMessage(Component.literal("Nothing ended in this circle. So the circle ends a part of you.")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
