package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

/**
 * Made to Endure (in the listed modes): every healing that is not a spell reaches the wielder at 'share' only.
 * Carried but not worn, the loss shrinks with Wielder.strength().
 */
public final class EnduranceDrawback implements UniquenessDrawback {
    static final String SHOWN = "endurance_shown";
    private final float share;
    private final int[] modes;

    public EnduranceDrawback(float share, int... modes) {
        this.share = share;
        this.modes = modes.clone();
    }

    @Override
    public boolean appliesAt(int level) {
        return modes.length == 0 || Arrays.stream(modes).anyMatch(m -> m == level);
    }

    @Override
    public Component describe() {
        return Component.literal("Made to Endure: " + (modes.length == 0 ? "in every phase" : "until the End") + ", every healing reaches you at " + Math.round(share * 100) + "% only. You are meant to suffer first.");
    }

    @Override
    public float healed(Wielder w, float amount) {
        float kept = 1 - (1 - share) * w.strength();
        if (kept < 1 && amount > 0) {
            w.reveal(this);
            long now = w.level().getGameTime();
            if (now >= w.state().getLongOr(SHOWN, 0L)) {                       // say so, at most every 20 s
                w.state().putLong(SHOWN, now + 400);
                var player = w.player();
                w.level().sendParticles(net.minecraft.core.particles.ParticleTypes.ASH, player.getX(), player.getY() + 1, player.getZ(), 14, .3, .5, .3, .01);
                w.hear(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, .5f, .4f);
                player.sendOverlayMessage(Component.literal("The Circle takes " + Math.round((1 - kept) * 100) + "% of your healing. You are meant to endure.")
                        .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
            }
        }
        return amount * kept;
    }
}
