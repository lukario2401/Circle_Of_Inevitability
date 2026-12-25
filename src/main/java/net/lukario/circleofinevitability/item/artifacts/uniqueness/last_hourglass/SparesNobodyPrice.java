package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;

/**
 * Unsealed price 3, It spares nobody: animals and villagers catch the disease from the sick around them. This is only its
 * line: ChangingSand does the spreading, and spares the holder's side, everyone's pets and befriended mobs. Their sickness is
 * worth nothing to the holder: HourglassPrices.isBystander.
 */
public final class SparesNobodyPrice implements UniquenessDrawback {

    @Override public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("It spares nobody: animals and villagers catch the disease from the sick around them too,"
                + " but not your friends or anyone's pets.");
    }
}
