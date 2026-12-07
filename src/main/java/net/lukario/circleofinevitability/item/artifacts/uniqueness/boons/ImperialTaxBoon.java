package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Imperial Tax: a hostile mob the wielder kills pays its tax in coins (uniqueness/Valuables): one for every
 * 'healthPerCoin' of its maximum health (the rest as a chance of one more), at most 'most'. Only what is hostile pays
 * (no cows, no villagers), and never the wielder's own servants. Reusable: any uniqueness that wants kills to pay.
 */
public final class ImperialTaxBoon implements UniquenessBoon {
    private final float healthPerCoin;
    private final int most;

    public ImperialTaxBoon(float healthPerCoin, int most) {
        this.healthPerCoin = healthPerCoin;
        this.most = most;
    }

    @Override
    public Component describe() {
        return Component.literal("Imperial Tax: hostile mobs you kill drop a coin for every " + (int) healthPerCoin
                + " of their maximum health (up to " + most + ").");
    }

    /** What 'victim' owes, before the chance on the rest. */
    public float owed(LivingEntity victim) {
        return Math.min(most, victim.getMaxHealth() / healthPerCoin);
    }

    /** Whether this one pays when the wielder kills it. */
    public static boolean taxable(Wielder w, LivingEntity victim) {
        return victim instanceof Enemy && !(victim instanceof Player) && !(victim instanceof FallenCourtier)
                && !(victim instanceof ShadowSoldier) && !Spells.isFriend(w.player(), victim);
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (!taxable(w, victim)) return;
        float owed = owed(victim);
        int coins = (int) owed + (w.player().getRandom().nextFloat() < owed - (int) owed ? 1 : 0);
        if (coins <= 0) return;
        Valuables.drop(w.level(), victim.position().add(0, victim.getBbHeight() * .5, 0), coins);
        w.uniqueness().effects().taxed(w.level(), w.player(), victim, coins);
    }
}
