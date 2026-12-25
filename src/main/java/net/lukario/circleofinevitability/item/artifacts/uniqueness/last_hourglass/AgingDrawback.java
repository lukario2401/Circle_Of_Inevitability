package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Downside 3, Aging: AGING_PER_MINUTE Rot for each minute of fighting, counted over fights (the seconds are saved), up to
 * AGING_STOPS_AT. Dormant, a second counts for half. The Rot is held (Rot.hold): only a full night's sleep takes it away.
 */
public final class AgingDrawback implements UniquenessDrawback {
    /** Seconds fought since the last Rot, in the glass's saved state. */
    static final String FOUGHT = "last_hourglass/fought";

    @Override
    public Component describe() {
        return Component.literal("Aging: every minute of fighting gives you " + number(HourglassTuning.AGING_PER_MINUTE)
                + " Rot (" + number(HourglassTuning.AGING_STOPS_AT) + " at most), and only a full night's sleep takes it away.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w) || !HourglassFoes.inFight(w.player())) return;
        double fought = w.state().getDoubleOr(FOUGHT, 0) + w.strength();
        if (fought >= 60 - 1e-6) {
            fought = Math.max(0, fought - 60);
            if (HourglassPrices.age(w.player(), HourglassTuning.AGING_PER_MINUTE) > 0) w.reveal(this);      // whole: the seconds went slower
        }
        w.state().putDouble(FOUGHT, fought);
    }

    /** The seconds begin anew (a full night's sleep). */
    static void forget(ServerPlayer player) {
        LastHourglass.UNIQUENESS.state(player).remove(FOUGHT);
    }

    /** "1", "1.5" */
    static String number(float value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : Float.toString(value);
    }
}
