package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;

/**
 * No loopholes (The Justiciar's Brass Book form): the book hates having loopholes found. Striking a law out by hand
 * within 'seconds' of writing it counts as breaking it. Read by item/artifacts/JusticiarLaws (strike); no hooks.
 */
public final class NoLoopholesDrawback implements UniquenessDrawback {
    private final int seconds;

    public NoLoopholesDrawback(int seconds) {
        this.seconds = seconds;
    }

    @Override
    public Component describe() {
        return Component.literal("No loopholes: strike out a law within " + seconds + " s of writing it and you have broken it.");
    }
}
