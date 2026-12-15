package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;

/**
 * The most precious item (The Justiciar's Brass Book form): one law is always written in the open book, "No Harm Shall
 * Come to the Book": whoever hurts its bearer climbs the book's ladder (JusticiarLaws.Law.PRECIOUS) like any lawbreaker.
 * The book reads this boon each second (JusticiarLaws.second); it does nothing by itself.
 */
public final class MostPreciousItemBoon implements UniquenessBoon {
    @Override
    public Component describe() {
        return Component.literal("The most precious item: one law is always written. Whoever hurts you breaks it, and is "
                + "lashed, flogged, hanged, then sentenced to death.");
    }
}
