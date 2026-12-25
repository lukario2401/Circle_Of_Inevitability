package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/** The spindle itself: the first line of its powers in the tooltip, and the once-a-second watch behind FateSpindle.onEnd. */
public final class SpindleCore implements UniquenessBoon {

    @Override
    public Component describe() {
        return Component.literal("The Fate Spindle: held in either hand it acts in full and R casts; elsewhere on you it sleeps at half strength."
                + " Unsealed, everything sealed still works, and the three women of fate stand behind you.");
    }

    @Override
    public void second(Wielder wielder) {
        FateSpindle.watch(wielder.player());
    }

    @Override
    public void idle(Wielder wielder) {
        FateSpindle.watch(wielder.player());
    }
}
