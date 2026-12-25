package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Unsealed price 1, Lost for good: each time the glass keeps them from dying (SavedByTheGlass) LOST_PER_SAVE max health
 * is gone, never below LOST_LEAVES, until they sleep a full night (HourglassPrices.rested). Kept through death and logout.
 */
public final class LostForGoodPrice implements UniquenessDrawback {

    @Override public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Lost for good: each time the hourglass saves you from death you lose "
                + AgingDrawback.number(HourglassTuning.LOST_PER_SAVE) + " max health until you sleep a full night ("
                + AgingDrawback.number(HourglassTuning.LOST_LEAVES) + " is always left).");
    }

    /** The glass saved them. */
    void saved(ServerPlayer player) {
        Wielder w = HourglassPrices.bitten(player, this);
        if (w == null) return;
        double lost = MaxHealthDrain.last(player, HourglassPrices.LOST, HourglassTuning.LOST_PER_SAVE * w.strength(), HourglassTuning.LOST_LEAVES);
        if (lost <= 0) return;
        w.reveal(this);
        HourglassFx.heartLost(player);
        HourglassPrices.tell(player, "The hourglass kept you alive. Part of your life is gone until you sleep the night through.");
    }
}
