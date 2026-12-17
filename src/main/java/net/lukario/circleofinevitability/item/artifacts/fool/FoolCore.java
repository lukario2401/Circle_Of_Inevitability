package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The mask itself, always on while worn: the first line of its powers in the tooltip (what wearing it looks like),
 * and the worn streak FoolState keeps (seconds worn without a long break; Losing Yourself grows with it).
 */
public final class FoolCore implements UniquenessBoon {
    @Override
    public Component describe() {
        return Component.literal("The Mask: while you wear it, only the mask and a gray cape show on you, wrapped in"
                + " gray fog. Every power below wakes by itself.");
    }

    @Override
    public void second(Wielder wielder) {
        if (wielder.worn()) FoolState.countWornSecond(wielder.player());
    }
}
