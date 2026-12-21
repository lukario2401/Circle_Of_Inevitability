package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The sphere itself, always on while it is on you: the first line of its powers in the tooltip. The Gray bar keeps its
 * own clock (GrayBar drains itself when idle, whether the sphere is on you or not), so this only describes it and keeps
 * the bar's client copy fresh once a second while the sphere is carried.
 */
public final class ChaosMistCore implements UniquenessBoon {

    @Override
    public Component describe() {
        return Component.literal("The Mist Sphere: every deal you make, every deal kept to its term, every Accusation that"
                + " lands and every fight you broker fills its Gray bar (0 to " + (int) ChaosMistTuning.GRAY_MAX + "). Idle for "
                + ChaosMistTuning.GRAY_IDLE_AFTER_SECONDS + " seconds, the bar drains, " + fmt(ChaosMistTuning.GRAY_DRAIN_AMOUNT)
                + " every " + ChaosMistTuning.GRAY_DRAIN_EVERY_SECONDS + " seconds. Held in either hand it acts in full;"
                + " elsewhere on you the bar fills at a quarter of the speed and it works at half strength.");
    }

    @Override
    public void second(Wielder wielder) {
        GrayBar.syncIfDirty(wielder.player());
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
