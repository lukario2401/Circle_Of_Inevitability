package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * Downside 1, One Way for you too: with a foe within NO_HEALING_RANGE the body does not mend by itself (food, peaceful).
 * Potions, spells and what the glass itself gives still heal. Dormant: half as much instead of nothing. Sealed only:
 * unsealed, NoHealingPrice stops every healing.
 */
public final class OneWayForYouDrawback implements UniquenessDrawback {

    @Override
    public boolean appliesAt(int level) {
        return level == LastHourglass.SEALED;
    }

    @Override
    public Component describe() {
        return Component.literal("One Way for you too: while an enemy is within " + Math.round(HourglassTuning.NO_HEALING_RANGE)
                + " blocks you do not heal by yourself; potions and spells still work.");
    }

    @Override
    public float healed(Wielder w, float amount) {
        if (!Healing.isNatural(w.player()) || HourglassFoes.near(w.player(), HourglassTuning.NO_HEALING_RANGE).isEmpty()) return amount;
        w.reveal(this);
        HourglassPrices.refused(w.player());
        return amount * Math.max(0, 1 - w.strength());
    }
}
