package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;

/**
 * Unsealed price 2, No healing at all: One Way holds them all the time, foes or not. Food, potions, effects and anyone's
 * spells do nothing; a golden apple's Regeneration heals GOLDEN_APPLE_SHARE. Dormant, half of every loss. Health that is
 * set, not healed (One Virus, Equilibrium, a respawn), still works. HourglassPrices.onHourglassHeal does it.
 */
public final class NoHealingPrice implements UniquenessDrawback {

    @Override public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("No healing at all: food, potions and spells do not heal you, and a golden apple heals "
                + Math.round(HourglassTuning.GOLDEN_APPLE_SHARE * 100) + "%.");
    }

    /** What is left of a heal at this strength of the glass. */
    static float share(float strength, boolean goldenApple) {
        return Math.max(0, 1 - strength * (1 - (goldenApple ? HourglassTuning.GOLDEN_APPLE_SHARE : 0)));
    }
}
