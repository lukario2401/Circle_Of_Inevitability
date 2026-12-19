package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The die itself, always on while it is on you: the first line of its powers in the tooltip, and its own clock. Every
 * WheelOfFortuneTuning.ROLL_EVERY_SECONDS it rolls (WheelOfFortune.roll). Held or in the inventory alike; the rate makes the
 * difference (a quarter of the amounts when it is not held). Nothing turns the clock off (downside 1).
 */
public final class WheelOfFortuneCore implements UniquenessBoon {
    /** The roll clock in Wielder.state(). */
    static final String CLOCK = "wheel_of_fortune_roll_clock";

    @Override
    public Component describe() {
        return Component.literal("The Die: while it is on you it rolls itself every " + WheelOfFortuneTuning.ROLL_EVERY_SECONDS
                + " seconds. A 4 or 5 adds Luck, a 6 adds Fortune, a 1 or 2 adds Hex, a 3 nothing. Held in either hand it"
                + " acts in full; elsewhere on you its bars fill at a quarter of the speed and it works at half strength. Held, you"
                + " see the Luck, Hex, Fortune and Misfortune of creatures near you. Frenzy (R, 4): it rolls "
                + WheelOfFortuneTuning.FRENZY_SPEED + "x as fast and Cast has no wait.");
    }

    @Override
    public void second(Wielder wielder) {
        int every = WheelOfFortuneTuning.rollEverySeconds(WheelOfFortuneFrenzy.on(wielder.player()));
        if (!wielder.every(CLOCK, every)) return;
        WheelOfFortune.roll(wielder.player(), false);
    }
}
