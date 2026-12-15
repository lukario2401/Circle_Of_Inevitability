package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;

/**
 * The law binds its maker (The Justiciar's Brass Book form): the bearer is judged by their own laws like anyone else
 * (no flying, shooting, teleporting or bloodshed while those laws stand), and the last rung of the ladder strikes them
 * for 'deathSentence'. Read by item/artifacts/JusticiarLaws, which asks whether it bites; it has no hooks of its own.
 */
public final class LawBindsItsMakerDrawback implements UniquenessDrawback {
    private final float deathSentence;

    public LawBindsItsMakerDrawback(float deathSentence) {
        this.deathSentence = deathSentence;
    }

    @Override
    public Component describe() {
        return Component.literal("The law binds its maker: your own laws judge you too, up to the death sentence ("
                + Math.round(deathSentence) + " damage that nothing softens).");
    }
}
