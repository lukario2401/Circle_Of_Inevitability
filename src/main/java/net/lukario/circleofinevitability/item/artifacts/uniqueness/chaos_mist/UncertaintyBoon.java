package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;

/**
 * The tooltip line of Uncertainty (system 9). Its two halves (the uncertain blow, uncertain arrows) are Uncertainty's own
 * events, so they work even before this boon is on the sphere. Goes on ChaosMist.UNIQUENESS as .boon(new UncertaintyBoon()).
 */
public final class UncertaintyBoon implements UniquenessBoon {

    @Override
    public Component describe() {
        return Component.literal("Uncertainty: once every " + WhiteMistBoon.seconds(ChaosMistTuning.UNCERTAIN_EVERY_SECONDS)
                + ", a blow that would take half your health becomes uncertain: " + WhiteMistBoon.percent(ChaosMistTuning.UNCERTAIN_NEVER_CHANCE)
                + " of the time it never happened. Arrows at you sometimes take a new, uncertain path ("
                + WhiteMistBoon.percent(ChaosMistTuning.UNCERTAIN_ARROW_CHANCE) + ").");
    }
}
