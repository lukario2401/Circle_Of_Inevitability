package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;

/**
 * Downside 1 of the Mist Sphere, Deals Bind You Too, as the tooltip lists it. The rule itself lives with the deals
 * (Contracts.breach, ContractBreach, ContractEvents): this only puts its line among the sphere's downsides.
 */
public final class DealsBindDrawback implements UniquenessDrawback {

    @Override
    public Component describe() {
        return Component.literal("Deals Bind You Too: strike a mob you have a deal with and the deal breaks. The shadows of"
                + " the deal take " + Math.round(ChaosMistTuning.BREACH_HEALTH_SHARE * 100) + "% of your max health through"
                + " armour and wither you, you lose " + Math.round(ChaosMistTuning.BREACH_GRAY_LOSS) + " Gray, and it will"
                + " not deal with you again for a long while.");
    }
}
