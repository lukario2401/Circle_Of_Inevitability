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
        return Component.literal("Swindlers: " + Math.round(ChaosMistTuning.SWINDLE_CHANCE * 100) + "% of deals with a mob"
                + " of your own Sequence are crooked, fewer the higher you stand, more when it stands above you."
                + " Only one above you gets away with it: it takes what you offer and gives nothing, or hides a cost that"
                + " fills your Hex. One that is not above you is caught, hurt, marked guilty and bound to you for free.");
    }
}
