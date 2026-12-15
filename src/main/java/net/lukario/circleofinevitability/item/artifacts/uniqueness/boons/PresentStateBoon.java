package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionLent;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The Sufferer's Present State, lent: while this boon works, the wielder is held in the present, so fear, madness,
 * sleep and silence slide off them (AngelOfRedemptionCircle.presentState). Bind it to a mode with InModeBoon.
 */
public final class PresentStateBoon implements UniquenessBoon {
    /** Ticks each second's hold lasts: a little over a second, so it never flickers between seconds. */
    static final int HOLD = 30;

    @Override
    public Component describe() {
        return Component.literal("Present State: you stand only in the present, so desire, fear, madness, sleep and silence slide off you.");
    }

    @Override
    public void second(Wielder w) {
        AngelOfRedemptionLent.holdPresent(w.player(), HOLD);
    }
}
