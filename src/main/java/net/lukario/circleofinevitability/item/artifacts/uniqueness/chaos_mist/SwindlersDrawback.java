package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;

/**
 * Downside 2 of the Mist Sphere, Swindlers, as the tooltip lists it. The rule itself lives in Contracts.decide and
 * Contracts.offer: this only puts its line among the sphere's downsides.
 */
public final class SwindlersDrawback implements UniquenessDrawback {

    @Override
    public Component describe() {
        return Component.literal("Swindlers: " + Math.round(ChaosMistTuning.SWINDLE_CHANCE * 100) + "% of deals are crooked."
                + " Some take what you offer and give nothing; others hide a cost that fills your Hex.");
    }
}
