package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * What the spindle takes from its bearer (part 10), and what those prices share. Each is a UniquenessDrawback with one
 * tooltip line of its own; the numbers are SpindleTuning's part 10.
 *
 *  sealed and unsealed
 *   Fate Debt           FateDebt               each weave and swap adds; full, Fate collects; strong kills pay it back
 *   Fate's Backlash     Backlash               a weave, a swap and a web cost health and leave Wither
 *  unsealed
 *   Torn threads        Backlash.TornThreads   ...and half a heart of max health
 *
 * A power pays through the first two, nothing else is needed:
 *
 *   if (!Backlash.pay(player, Backlash.costFor(player, foe, SpindleTuning.BACKLASH_WEAVE))) return false;   // (it said why)
 *   FateDebt.add(player, SpindleTuning.DEBT_WEAVE);
 *
 * Dormant (carried, not in a hand) each is at half strength; for a Beyonder of its own Pathway the prices are no heavier
 * (share). Creative players, spectators and whoever Wielder.exempt spares pay nothing. Debt and torn hearts are the
 * player's, not the spindle's: dropping it, putting it away and logging out change neither. A full night's sleep does, but
 * only with the spindle put away (rested).
 */
public final class SpindlePrices {

    private SpindlePrices() {}

    /** Called once by SpindleWiring. */
    static void connect(Uniqueness spindle) {
        spindle.drawback(FateDebt.PRICE).drawback(Backlash.PRICE).drawback(Backlash.TORN);
        FateSpindle.onEnd((player, why) -> {
            if (why == FateSpindle.End.DEATH) FateDebt.bearerDied(player);
        });
        NightSlept.onSlept(SpindlePrices::rested);
    }

    /** Slept the night through. With the spindle on them it gives nothing back, however they came by the sleep. */
    public static void rested(ServerPlayer player) {
        if (FateSpindle.carries(player)) return;
        double mended = Backlash.mend(player);
        double owed = FateDebt.debt(player);
        FateDebt.pay(player, SpindleTuning.NIGHT_PAYS);
        if (mended > 0) tell(player, "You slept the night through, far from the spindle. Your torn threads are whole again.");
        else if (owed > 0) tell(player, "You slept the night through, far from the spindle. Fate forgets some of what you owe.");
    }

    // =========================
    // What they share
    // =========================

    /** Them as its prices see them, with the spindle or without (Wielder.carried). */
    static Wielder any(ServerPlayer player) {
        return FateSpindle.UNIQUENESS.wielder(player.level(), player, SealedArtifacts.carried(player, FateSpindle.ID));
    }

    /** As any, or null without the spindle on them. */
    static @Nullable Wielder wielder(@Nullable ServerPlayer player) {
        if (player == null) return null;
        Wielder w = any(player);
        return w.carried() ? w : null;
    }

    /** As wielder, and null too when this price does not act on them now (its mode, creative, suppressed). */
    static @Nullable Wielder bitten(@Nullable ServerPlayer player, UniquenessDrawback price) {
        Wielder w = wielder(player);
        return w != null && UniquenessItem.bites(price, w) ? w : null;
    }

    /** How much of each price they pay: whole with the spindle in hand, half with it elsewhere on them. */
    static float share(ServerPlayer player) {
        return FateSpindle.awake(player) ? SpindleTuning.AWAKE_POWER : SpindleTuning.CARRIED_POWER;
    }

    /**
     * Health that is simply gone: past armour, golden hearts and every ward. It is no blow: nothing that waits for one
     * (a save, a totem, a web of shared harm, a fight) hears of it. Never the last 'leaves' health. Returns what it took.
     */
    static float takeHealth(ServerPlayer player, float amount, float leaves) {
        float took = Math.min(amount, player.getHealth() - Math.max(1, leaves));
        return took > 0 && Spells.payBlood(player, took, 0) ? took : 0;
    }

    static void tell(ServerPlayer player, String text) {
        player.sendOverlayMessage(Component.literal(text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
