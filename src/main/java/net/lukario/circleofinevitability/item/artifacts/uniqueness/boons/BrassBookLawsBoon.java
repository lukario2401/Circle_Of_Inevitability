package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.JusticiarLaws;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * Laws in mercury (The Justiciar's Brass Book form): while the book is open its bearer can write laws over the ground
 * round them, and the book enforces them (item/artifacts/JusticiarLaws). Closed, put away or turned back into the
 * sword, every law lapses. 'radius' and 'atOnce' are per Law level, for the tooltip.
 */
public final class BrassBookLawsBoon implements UniquenessBoon {
    private final int bookForm;
    private final int[] radius, atOnce;

    public BrassBookLawsBoon(int bookForm, int[] radius, int[] atOnce) {
        this.bookForm = bookForm;
        this.radius = radius.clone();
        this.atOnce = atOnce.clone();
    }

    @Override
    public Component describe() {
        return Component.literal("Laws in mercury: write laws over " + radius[0] + " to " + radius[radius.length - 1]
                + " blocks round you (" + atOnce[0] + " to " + atOnce[atOnce.length - 1] + " at once, by Law). Each is announced "
                + "and binds 2 s later; breakers are lashed, flogged, hanged, then sentenced to death.");
    }

    @Override
    public void second(Wielder w) {
        JusticiarLaws.second(w);
    }

    @Override
    public void idle(Wielder w) {
        if (JusticiarLaws.open(w.player()))
            JusticiarLaws.close(w.player(), Component.literal("The Brass Book is closed. Its laws no longer bind."));
    }

    @Override
    public void formSwitched(Wielder w, int from, int to) {
        if (from == bookForm && to != bookForm)
            JusticiarLaws.close(w.player(), Component.literal("The book folds back into the sword. Its laws no longer bind."));
    }
}
