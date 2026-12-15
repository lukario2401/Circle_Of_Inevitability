package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionLent;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The Angel of Redemption's Redemption Instinct, lent: while this boon works, an ally within 24 blocks who would die
 * is redeemed instead, once every 5 minutes (AngelOfRedemptionTrinity.redeem). Bind it to a mode with InModeBoon.
 */
public final class RedemptionInstinctBoon implements UniquenessBoon {
    static final int HOLD = 30;

    @Override
    public Component describe() {
        return Component.literal("Redemption Instinct: an ally within 24 blocks who would die is redeemed instead (once every 5 minutes).");
    }

    @Override
    public void second(Wielder w) {
        AngelOfRedemptionLent.holdRedemption(w.player(), HOLD);
    }
}
