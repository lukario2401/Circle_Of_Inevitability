package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The Contract with the Circle: the wielder signed to see every circle through. A bed takes them only in the first
 * 'windowSeconds' seconds after a turning uniqueness closes a circle (turns into mode 'openMode'); at any other time
 * sleep is refused, and they are told how long until the circle closes. From the inventory the window is wider
 * (windowSeconds / Wielder.strength()).
 */
public final class ContractWithTheCircleDrawback implements UniquenessDrawback {
    private final int openMode, windowSeconds;

    public ContractWithTheCircleDrawback(int openMode, int windowSeconds) {
        this.openMode = openMode;
        this.windowSeconds = windowSeconds;
    }

    @Override
    public Component describe() {
        return Component.literal("The Contract with the Circle: you signed to see every circle through. No bed takes you until the circle "
                + "closes, and then only for the first " + windowSeconds + " s of the new one.");
    }

    /** True while a bed would take them: the window just after a circle closed. */
    public boolean open(Wielder w) {
        if (w.stack().isEmpty() || w.corruptionLevel() != openMode) return false;
        int length = w.uniqueness().turnSeconds(openMode);
        int left = w.state().getIntOr(Uniqueness.TURN_LEFT, length);
        float window = windowSeconds / Math.max(.01f, w.strength());
        return length - left < window;
    }

    @Override
    public Component refusesSleep(Wielder w) {
        if (open(w)) return null;
        w.reveal(this);
        int untilClose = secondsToClose(w);
        return Component.literal("The contract holds you: no rest until the circle closes"
                + (untilClose > 0 ? " (" + untilClose + " s)." : "."));
    }

    /** Seconds until the circle closes (the turn into openMode), if it is turning; 0 if unknown. */
    private static int secondsToClose(Wielder w) {
        if (w.stack().isEmpty() || !w.uniqueness().turnsByItself()) return 0;
        int modes = w.uniqueness().levels().size();
        int mode = w.corruptionLevel();
        int total = w.state().getIntOr(Uniqueness.TURN_LEFT, w.uniqueness().turnSeconds(mode));
        for (int m = mode + 1; m < modes; m++) total += w.uniqueness().turnSeconds(m);
        return total;
    }
}
