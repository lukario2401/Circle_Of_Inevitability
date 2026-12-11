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
        return Component.literal("Made to Endure: until the End, every healing reaches you at " + Math.round(share * 100) + "% only. You are meant to suffer first.");
    }

    @Override
    public float healed(Wielder w, float amount) {
        float kept = 1 - (1 - share) * w.strength();
        if (kept < 1) w.reveal(this);
        return amount * kept;
    }
}
