package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Sufferings Owed: the ledger (LedgerOfSufferingsBoon) is a debt as much as a promise. When the wielder takes the
 * uniqueness off with sufferings still unredeemed, the ledger closes on them: 'share' of its total falls due
 * 'delaySeconds' seconds later as damage nothing softens (at most 'maxHearts' hearts; it never kills by itself, it
 * leaves half a heart). Putting it back on does not cancel the debt; only death does. If the uniqueness is still in their
 * inventory when it falls due, they pay Wielder.strength() of it; put away entirely, they pay it whole.
 */
public final class SufferingsOwedDrawback implements UniquenessDrawback {
    static final String WAS_WORN = "owed_was_worn", OWED = "owed_amount", DUE_IN = "owed_due_in";

    private final int delaySeconds;
    private final float share, maxHearts;

    public SufferingsOwedDrawback(int delaySeconds, float share, float maxHearts) {
        this.delaySeconds = delaySeconds;
        this.share = share;
        this.maxHearts = maxHearts;
    }

    @Override
    public Component describe() {
        return Component.literal("Sufferings Owed: take it off with sufferings still in the ledger and they are owed: "
                + delaySeconds + " s later " + Math.round(share * 100) + "% of them comes back to you (at most " + (int) maxHearts + " hearts).");
    }

    /** What is owed now (health points), 0 if nothing. */
    public static float owed(Wielder w) { return w.state().getFloatOr(OWED, 0f); }

    @Override
    public void second(Wielder w) {
        boolean worn = w.worn();
        boolean wasWorn = w.state().getBooleanOr(WAS_WORN, false);
        w.state().putBoolean(WAS_WORN, worn);
        if (wasWorn && !worn && !w.exempt()) {
            float total = LedgerOfSufferingsBoon.total(w);
            if (total > 0) {
                LedgerOfSufferingsBoon.clear(w);
                w.state().putFloat(OWED, owed(w) + Math.min(maxHearts * 2, total * share));
                w.state().putInt(DUE_IN, delaySeconds);
                w.player().sendSystemMessage(Component.literal("The ledger closes on you. What you suffered is owed now.")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
                w.reveal(this);
            }
        }
        float owed = owed(w);
        if (owed <= 0) return;
        int due = w.state().getIntOr(DUE_IN, 0) - 1;
        if (due > 0) {
            w.state().putInt(DUE_IN, due);
            return;
        }
        w.state().remove(OWED);
        w.state().remove(DUE_IN);
        if (w.exempt()) return;
        var player = w.player();
        float pay = Math.min(maxHearts * 2, owed) * (w.stack().isEmpty() ? 1f : w.strength());
        pay = Math.min(pay, player.getHealth() - 1);
        if (pay <= 0) return;
        player.invulnerableTime = 0;
        player.hurtServer(w.level(), w.uniqueness().damage(w.level()), pay);
        w.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 8, .3, .4, .3, .1);
        w.hear(SoundEvents.BOOK_PAGE_TURN, 1f, .5f);
        player.sendSystemMessage(Component.literal("Your sufferings come due: " + Math.round(pay) / 2.0 + " hearts.")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }

    @Override
    public void died(Wielder w) {
        w.state().remove(OWED);
        w.state().remove(DUE_IN);
    }
}
