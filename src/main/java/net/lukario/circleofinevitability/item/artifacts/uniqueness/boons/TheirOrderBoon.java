package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;

/**
 * Their Order, multiplied: what the wielder leaves standing with the lent Black Emperor abilities (borders, laws,
 * definitions, what was struck out) lasts 'lasting' times as long, its mausoleums grow as much faster, and it weighs one more (black_emperor/Lent).
 * Of the Duke Of Entropy, whose crown it was, every standing order counts 'weight' times. Read through BlackEmperor.
 */
public record TheirOrderBoon(float lasting, int weight) implements UniquenessBoon {
    @Override
    public Component describe() {
        return Component.literal("Their Order: your borders, laws and definitions last " + (lasting == 2 ? "twice" : lasting + " times")
                + " as long, your mausoleums grow as much faster, and you weigh one more than you should.");
    }
}
