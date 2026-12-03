package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.function.IntToDoubleFunction;

/**
 * Everything has a price: every cast is a bribe the uniqueness collects, in coins by the ability's Sequence
 * (coinsBySequence, fractions add up between casts). The money vanishes from the inventory (uniqueness/Valuables);
 * each coin they do not have is taken as 'healthPerCoin' health instead (never softened).
 */
public final class TributeDrawback implements UniquenessDrawback {
    public static final String DEBT = "tribute_debt";

    private final IntToDoubleFunction coinsBySequence;
    private final float healthPerCoin;

    public TributeDrawback(IntToDoubleFunction coinsBySequence, float healthPerCoin) {
        this.coinsBySequence = coinsBySequence;
        this.healthPerCoin = healthPerCoin;
    }

    public double coins(int sequence) {
        return Math.max(0, coinsBySequence.applyAsDouble(sequence));
    }

    @Override
    public Component describe() {
        return Component.literal("Everything has a price: each cast takes emeralds, gold or diamonds from you (" + coins(9)
                + " coin for Sequence 9, " + coins(0) + " for Sequence 0); with none, it takes " + healthPerCoin + " health a coin.");
    }

    @Override
    public void cast(Wielder w, UniquePower power) {
        double debt = w.state().getDoubleOr(DEBT, 0) + coins(power.sequence());
        int owed = (int) Math.floor(debt + 1e-9);
        w.state().putDouble(DEBT, Math.max(0, debt - owed));
        if (owed <= 0) return;
        int short_ = Valuables.take(w.player(), owed);
        if (short_ < owed) Spells.sound(w.level(), w.player().position(), SoundEvents.AMETHYST_BLOCK_CHIME, .6f, .5f);
        if (short_ <= 0) return;
        w.player().invulnerableTime = 0;
        w.player().hurtServer(w.level(), w.uniqueness().damage(w.level()), short_ * healthPerCoin);
        w.player().sendOverlayMessage(Component.literal("You could not pay. It took its price in blood.").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
