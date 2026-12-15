package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.JusticiarLaws;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * It writes itself (The Justiciar's Brass Book form): left to itself the book sets up laws with its own biases. Every
 * secondsPerLevel[level] seconds the book is open, it writes a law of its choosing that is not written yet (a full book
 * strikes out its oldest first).
 */
public final class WritesItselfDrawback implements UniquenessDrawback {
    private static final String LEFT = "writes_itself_left";

    private final int[] secondsPerLevel;

    public WritesItselfDrawback(int[] secondsPerLevel) {
        this.secondsPerLevel = secondsPerLevel.clone();
    }

    @Override
    public Component describe() {
        return Component.literal("It writes itself: every " + secondsPerLevel[0] + " s (down to " + secondsPerLevel[secondsPerLevel.length - 1]
                + " s) the open book writes a law of its own choosing, pushing out your oldest if it is full.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w) || !JusticiarLaws.open(w.player())) {
            w.state().remove(LEFT);
            return;
        }
        int left = w.state().getIntOr(LEFT, w.at(secondsPerLevel)) - 1;
        if (left > 0) {
            w.state().putInt(LEFT, left);
            return;
        }
        w.state().putInt(LEFT, w.at(secondsPerLevel));
        if (!UniquenessItem.bites(this, w)) return;
        List<JusticiarLaws.Law> unwritten = new ArrayList<>(JusticiarLaws.Law.writables());
        unwritten.removeAll(JusticiarLaws.written(w.player()));
        if (unwritten.isEmpty()) return;
        w.reveal(this);
        JusticiarLaws.write(w.player(), unwritten.get(w.player().getRandom().nextInt(unwritten.size())), true);
    }
}
