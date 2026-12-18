package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The glove itself, always on while it is on you: the first line of its powers in the tooltip. The soul bookkeeping
 * lives in HangedManSouls, capture in HangedManCapture.
 */
public final class HangedManCore implements UniquenessBoon {
    @Override
    public Component describe() {
        return Component.literal("The Glove: hold it and every Beyonder you kill gives up its soul to it, "
                + HangedManSouls.MAX_SOULS + " at most. Put up to " + HangedManSouls.SLOTS + " souls in its slots to use"
                + " their powers, or let a soul out to fight or guard for you. A servant that dies is lost for good.");
    }

    @Override
    public void second(Wielder wielder) {}
}
