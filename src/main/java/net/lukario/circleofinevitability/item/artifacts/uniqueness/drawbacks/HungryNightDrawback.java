package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/** The Hungry Night (from mode 'fromMode'): it feeds on the wielder while awake: 'exhaustion' hunger a second. */
public final class HungryNightDrawback implements UniquenessDrawback {
    private final int fromMode;
    private final float exhaustion;

    public HungryNightDrawback(int fromMode, float exhaustion) {
        this.fromMode = fromMode;
        this.exhaustion = exhaustion;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("The Hungry Night: awake, it feeds on you. Your hunger never stops draining.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        w.player().causeFoodExhaustion(w.scaled(exhaustion));
        if (w.player().getFoodData().getFoodLevel() < 6) w.reveal(this);
    }
}
