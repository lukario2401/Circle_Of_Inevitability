package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;

/**
 * Their Order, multiplied: what the wielder leaves standing with the lent Prince Of Abolition abilities (mausoleums,
 * Seals, fields, marks) lasts 'lasting' times as long, and every standing order counts 'weight' times (Law & Order,
 * Majesty, Last Rebirth). Read by PrinceOfAbolition.duration and PrinceOfAbolitionOrders.count via BlackEmperor.
 */
public record TheirOrderBoon(float lasting, int weight) implements UniquenessBoon {
    @Override
    public Component describe() {
        return Component.literal("Their Order: your mausoleums, Seals and fields last " + (lasting == 2 ? "twice" : lasting + " times")
                + " as long, and each order counts " + (weight == 2 ? "double" : weight + " times") + ".");
    }
}
