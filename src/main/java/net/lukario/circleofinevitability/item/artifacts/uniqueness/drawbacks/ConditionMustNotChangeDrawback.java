package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.item.artifacts.JusticiarLaws;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Its condition must not change (The Justiciar's Brass Book form): closing the book back into the sword while laws are
 * written in it lashes the bearer once for each law ('perLaw' damage that nothing softens).
 */
public final class ConditionMustNotChangeDrawback implements UniquenessDrawback {
    private final float perLaw;

    public ConditionMustNotChangeDrawback(float perLaw) {
        this.perLaw = perLaw;
    }

    @Override
    public Component describe() {
        return Component.literal("Its condition must not change: close the book while laws are written in it and you are "
                + "lashed once for each law (" + Math.round(perLaw) + " damage each, nothing softens it).");
    }

    @Override
    public void formSwitched(Wielder w, int from, int to) {
        int laws = JusticiarLaws.written(w.player()).size();
        // Called only because it acted in the old form (the stack is already the sword): only Suppression can spare them.
        if (laws == 0 || !w.suffering() || Suppression.resists(w.player(), w.uniqueness().id())) return;
        w.reveal(this);
        JusticiarPathwayFx.judged(w.level(), w.player(), Math.min(4, laws));
        w.player().sendOverlayMessage(Component.literal("You changed the Brass Book with " + laws + (laws == 1 ? " law" : " laws")
                + " still written in it.").withStyle(ChatFormatting.RED));
        JusticiarLaws.lash(w.level(), w.player(), perLaw * laws);
    }
}
