package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/** The hourglass itself: the first line of its powers in the tooltip, and the once-a-second watch behind LastHourglass.onEnd. */
public final class HourglassCore implements UniquenessBoon {

    @Override
    public Component describe() {
        return Component.literal("The Last Hourglass: held in either hand it acts in full, elsewhere on you at half strength."
                + " Unsealed, everything sealed still works, and a fight passes through four Hours that never go back.");
    }

    @Override
    public void second(Wielder wielder) {
        LastHourglass.watch(wielder.player());
    }

    @Override
    public void idle(Wielder wielder) {
        LastHourglass.watch(wielder.player());
    }
}
