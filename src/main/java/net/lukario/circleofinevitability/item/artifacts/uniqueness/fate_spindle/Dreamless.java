package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Dreamless (part 10, sealed and unsealed): no bed takes whoever has the spindle on them, in a hand or not. So nothing that
 * only a night mends (torn threads, some of the debt) comes back until they put it away.
 *
 * It is not the Pathway's own passive of that name (EternalEdictPassives): that one keeps powers of sleep and the phantoms away,
 * and lets its Beyonders lie down in a bed as they please. Without the Pathway, whoever never sleeps has the phantoms to answer to.
 */
public final class Dreamless implements UniquenessDrawback {

    public static final Dreamless PRICE = new Dreamless();

    private Dreamless() {}

    @Override
    public Component describe() {
        return Component.literal("Dreamless: you cannot sleep while the spindle is on you, in your hand or not. To mend what only a night mends, put it away first.");
    }

    @Override
    public Component refusesSleep(Wielder w) {
        w.reveal(this);
        FateSpindleFx.dreamless(w.player());
        return Component.literal("You close your eyes, and nothing comes. The Dreamless do not sleep. Put the spindle away first.").withStyle(ChatFormatting.GRAY);
    }
}
