package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Part 7 joined to the deals of part 2 (Contracts): what a deal leaves owed, and the contracts on the Gray Ledger.
 * connect() runs once, from ChaosMistWiring (part 7's section).
 *
 *  - A deal paid over the mob's price leaves favours owed (Favours.favoursFor: 1 at 125%, +1 per further 50%, 3 at
 *    most). A renewal counts what was paid in all, and only the favours not yet given from that deal are added.
 *  - A deal the mob took short of its price (part 2 lets 60% to 100% through, by chance) goes on credit: the rest is a
 *    debt (Favours.credit). Paying that mob again (a renewal) pays the debt first (Favours.settle).
 *  - Breaking a deal (a Breach) wipes the favours that mob owed you: it owes a cheat nothing.
 *  - Every open contract is a line under "Open contracts", its time left its term; "End fairly" is Contracts.cancel.
 *  - Any deal made or ended sends an open ledger again.
 *  - Round 2: a deal paid in full from far above (Sequence gap) leaves extra favours (gapFavours), a caught swindler
 *    owes DEAL_CAUGHT_FAVOURS on top, and each contract line says how many Sequences you stand above or below its mob.
 */
public final class LedgerLinks {

    private LedgerLinks() {}

    /** Per contract: what it had been paid and how many favours it gave so far (renewals add only the rest). */
    private record Seen(double paid, int favours) {}

    /** Saved in the sphere's per-player state (with the favours), so a relog does not give a renewal's favours twice. */
    static final String SEEN = "chaos_mist_deals_seen";
    private static boolean connected;

    /** Joins Favours and the ledger to Contracts. Safe to call more than once. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;

        Contracts.onMade(LedgerLinks::made);
        Contracts.onCaught((player, mob, contract) -> {
            if (ChaosMistTuning.DEAL_CAUGHT_FAVOURS > 0) Favours.owe(player, mob, ChaosMistTuning.DEAL_CAUGHT_FAVOURS);
            GrayLedger.changed(player);
        });
        Contracts.onBroken((player, contract) -> Favours.forgetFavours(player, contract.mob()));
        Contracts.onEnded((player, contract) -> {
            Favours.state(player).getCompoundOrEmpty(SEEN).remove(contract.id().toString());
            GrayLedger.changed(player);
        });
        GrayLedger.addSource(LedgerLinks::contractLines);
        GrayLedger.onEndContract((player, key) -> {
            UUID id = GrayLedger.uuid(key);
            return id != null && Contracts.cancel(player, id);
        });
    }

    /** A deal made or renewed: favours for an overpay, a debt for a short deal, a debt paid by a renewal. */
    static void made(ServerPlayer player, Contract contract) {
        Seen before = seen(player, contract.id());
        double paidNow = before == null ? contract.paid() : Math.max(0, contract.paid() - before.paid());
        Mob mob = mobOf(player, contract.mob());

        if (before != null && paidNow > 0) Favours.settle(player, contract.mob(), paidNow);   // a renewal pays its debt first

        int favours = before == null ? 0 : before.favours();
        int due = Favours.favoursFor(contract.paid(), contract.price());
        if (mob != null && contract.paid() >= contract.price()) due += gapFavours(Contracts.gap(player, mob));
        if (mob != null && due > favours) {
            Favours.owe(player, mob, due - favours);
            favours = due;
        }
        if (before == null && mob != null && contract.price() > 0 && contract.paid() < contract.price())
            Favours.credit(player, mob, contract.paid(), contract.price());

        remember(player, contract.id(), new Seen(contract.paid(), favours));
        GrayLedger.changed(player);
    }

    /** Extra favours a deal paid in full leaves at this Sequence gap: 1 per DEAL_GAP_FAVOUR_EVERY above, DEAL_GAP_FAVOUR_MAX at most. */
    public static int gapFavours(int gap) {
        if (gap <= 0 || ChaosMistTuning.DEAL_GAP_FAVOUR_EVERY <= 0) return 0;
        return Math.min(ChaosMistTuning.DEAL_GAP_FAVOUR_MAX, gap / ChaosMistTuning.DEAL_GAP_FAVOUR_EVERY);
    }

    private static @Nullable Seen seen(ServerPlayer player, UUID contract) {
        CompoundTag all = Favours.state(player).getCompoundOrEmpty(SEEN);
        String key = contract.toString();
        if (!all.contains(key)) return null;
        CompoundTag one = all.getCompoundOrEmpty(key);
        return new Seen(one.getDoubleOr("Paid", 0), one.getIntOr("Favours", 0));
    }

    private static void remember(ServerPlayer player, UUID contract, Seen seen) {
        CompoundTag state = Favours.state(player);
        CompoundTag all = state.getCompoundOrEmpty(SEEN);
        CompoundTag one = new CompoundTag();
        one.putDouble("Paid", seen.paid());
        one.putInt("Favours", seen.favours());
        all.put(contract.toString(), one);
        state.put(SEEN, all);
    }

    /** The player's open contracts as ledger lines. */
    static List<GrayLedger.Line> contractLines(ServerPlayer player) {
        long now = player.level().getGameTime();
        List<GrayLedger.Line> out = new ArrayList<>();
        for (Contract contract : Contracts.open(player)) {
            int pct = (int) Math.round(contract.ratio() * 100);
            String does = switch (contract.kind()) {
                case TRUCE -> ", it will not fight you";
                case HIRE -> ", it fights for you";
                case BRIBE -> ", it keeps away from you";
            };
            Mob mob = mobOf(player, contract.mob());
            String standing = mob == null ? "" : ". You stand " + SequenceGap.label(Contracts.gap(player, mob))
                    + (Contracts.gap(player, mob) == 0 ? " with it" : " it");
            String detail = contract.kind().label + ": paid " + pct + "% of its price" + does + standing
                    + ". Hitting it breaks the deal";
            out.add(GrayLedger.Line.of(GrayLedger.Section.CONTRACTS, contract.id().toString(), contract.mobName(), detail,
                    contract.ticksLeft(now), contract.term()).canEnd());
        }
        return out;
    }

    private static @Nullable Mob mobOf(ServerPlayer player, UUID id) {
        return player.level() instanceof ServerLevel sl && sl.getEntity(id) instanceof Mob mob && mob.isAlive() ? mob : null;
    }
}
