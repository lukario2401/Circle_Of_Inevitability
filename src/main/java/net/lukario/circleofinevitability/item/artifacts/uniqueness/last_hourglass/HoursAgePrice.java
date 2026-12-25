package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Unsealed price 4, Every Hour ages you: AGING_PER_HOUR Rot at each new Hour after Morning, held like that of Aging. */
public final class HoursAgePrice implements UniquenessDrawback {
    /** Hours says which Hour it is on the same line of the screen: this comes after it (ticks). */
    private static final int SAID_AFTER = 60;

    @Override public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Every Hour ages you: each new Hour of a fight gives you " + AgingDrawback.number(HourglassTuning.AGING_PER_HOUR)
                + " more Rot that only a full night's sleep takes away.");
    }

    /** A new Hour began. */
    void turned(ServerPlayer player, Hours.Hour hour) {
        if (hour == Hours.Hour.MORNING) return;
        Wielder w = HourglassPrices.bitten(player, this);
        if (w == null || HourglassPrices.age(player, HourglassTuning.AGING_PER_HOUR * w.strength()) <= 0) return;
        w.reveal(this);
        Later.run(w.level(), SAID_AFTER, () -> {
            if (player.isAlive() && !player.isRemoved()) HourglassPrices.tell(player, "The Hour has aged you.");
        });
    }
}
