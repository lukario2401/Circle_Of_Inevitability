package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * Downside 4 of the Mist Sphere, the Hungry Mist: mist form and the Vortex drain your hunger fast, and once you are
 * starving they feed on your health. The rules and numbers are in ChaosMistHunger and ChaosMistTuning (part 10).
 */
public final class HungryMistDrawback implements UniquenessDrawback {

    @Override
    public Component describe() {
        return Component.literal("Hungry Mist: turning to mist and weaving the Vortex eat your hunger fast, and once you"
                + " are starving they feed on your health.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.bites(this, w)) {
            // still note what is on, so a drain that started while it was held off is not charged its entry later
            for (ChaosMistHunger.Drain drain : ChaosMistHunger.Drain.values())
                w.state().putBoolean(drain.wasKey(), drain.on(w.player()));
            return;
        }
        if (ChaosMistHunger.second(w) > 0) w.reveal(this);
    }
}
