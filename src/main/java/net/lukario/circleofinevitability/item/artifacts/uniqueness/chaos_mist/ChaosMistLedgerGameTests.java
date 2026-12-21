package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.HealthDrop;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Real-server checks for part 7: Debts and Favours (Favours, LedgerLinks), the Gray Ledger (GrayLedger and its packet)
 * and the two shared helpers it added (combat/HealthDrop, combat/HelpingHand). Run with -PonlyTests=chaos_mist_ledger
 * (or chaos_mist for every part).
 */
public final class ChaosMistLedgerGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_ledger_favours_for", () -> ChaosMistLedgerGameTests::favoursFor);
        FUNCTIONS.register("chaos_mist_ledger_owe_spend", () -> ChaosMistLedgerGameTests::oweSpend);
        FUNCTIONS.register("chaos_mist_ledger_favour_fades", () -> ChaosMistLedgerGameTests::favourFades);
        FUNCTIONS.register("chaos_mist_ledger_dead_owe_nothing", () -> ChaosMistLedgerGameTests::deadOweNothing);
        FUNCTIONS.register("chaos_mist_ledger_call_for_help", () -> ChaosMistLedgerGameTests::callForHelp);
        FUNCTIONS.register("chaos_mist_ledger_call_below_40", () -> ChaosMistLedgerGameTests::callBelow40);
        FUNCTIONS.register("chaos_mist_ledger_dormant_reach", () -> ChaosMistLedgerGameTests::dormantReach);
        FUNCTIONS.register("chaos_mist_ledger_helper_ends", () -> ChaosMistLedgerGameTests::helperEnds);
        FUNCTIONS.register("chaos_mist_ledger_credit_settle", () -> ChaosMistLedgerGameTests::creditSettle);
        FUNCTIONS.register("chaos_mist_ledger_pay_with_gray", () -> ChaosMistLedgerGameTests::payWithGray);
        FUNCTIONS.register("chaos_mist_ledger_debt_defaults", () -> ChaosMistLedgerGameTests::debtDefaults);
        FUNCTIONS.register("chaos_mist_ledger_debt_comes_due", () -> ChaosMistLedgerGameTests::debtComesDue);
        FUNCTIONS.register("chaos_mist_ledger_lines", () -> ChaosMistLedgerGameTests::lines);
        FUNCTIONS.register("chaos_mist_ledger_open_close", () -> ChaosMistLedgerGameTests::openClose);
        FUNCTIONS.register("chaos_mist_ledger_overpaid_deal", () -> ChaosMistLedgerGameTests::overpaidDeal);
        FUNCTIONS.register("chaos_mist_ledger_end_contract", () -> ChaosMistLedgerGameTests::endContract);
        FUNCTIONS.register("chaos_mist_ledger_breach_wipes_favours", () -> ChaosMistLedgerGameTests::breachWipesFavours);
        FUNCTIONS.register("chaos_mist_ledger_packet", () -> ChaosMistLedgerGameTests::packet);
        FUNCTIONS.register("chaos_mist_ledger_health_drop", () -> ChaosMistLedgerGameTests::healthDrop);
        FUNCTIONS.register("chaos_mist_ledger_wired", () -> ChaosMistLedgerGameTests::wired);
    }
    private ChaosMistLedgerGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;

    /** A test player holding the sphere as 'hold', with clean favours, debts, Gray and call cooldown. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        Favours.state(p).remove(Favours.FAVOURS);
        Favours.state(p).remove(Favours.DEBTS);
        Favours.state(p).remove(LedgerLinks.SEEN);
        Timers.kept(p).clear(Favours.CALL_UNTIL);
        GrayBar.set(p, 0);
        return p;
    }

    private static Zombie zombie(GameTestHelper h, int x, int z) {
        Zombie mob = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(x, 1, z));
        h.addCleanup(ok -> { if (HelpingHand.isHelping(mob)) HelpingHand.end(mob); });
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    // =========================
    // Favours owed to you
    // =========================

    /** How many favours a deal leaves: none below 125% of the price, then one more per further 50%, 3 at most. */
    private static void favoursFor(GameTestHelper h) {
        h.assertTrue(Favours.favoursFor(100, 100) == 0, "Paid exactly the price: no favour");
        h.assertTrue(Favours.favoursFor(124, 100) == 0, "124%: no favour");
        h.assertTrue(Favours.favoursFor(125, 100) == 1, "125%: one favour");
        h.assertTrue(Favours.favoursFor(174, 100) == 1, "174%: still one");
        h.assertTrue(Favours.favoursFor(175, 100) == 2, "175%: two");
        h.assertTrue(Favours.favoursFor(225, 100) == 3, "225%: three");
        h.assertTrue(Favours.favoursFor(400, 100) == 3, "400%: three at most from one deal");
        h.assertTrue(Favours.favoursFor(10, 0) == 1, "Paid a mob that asked nothing: one favour");
        h.assertTrue(Favours.favoursFor(0, 100) == 0, "Paid nothing: none");
        h.succeed();
    }

    /** Owed, capped at 3 per mob, spent one at a time, and counted across mobs. */
    private static void oweSpend(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-owe");
        Zombie a = zombie(h, 1, 1), b = zombie(h, 0, 1);
        h.assertTrue(Favours.owe(p, a, 2) == 2 && Favours.owed(p, a.getUUID()) == 2, "The zombie owes two favours");
        h.assertTrue(Favours.owe(p, a, 5) == ChaosMistTuning.FAVOURS_PER_MOB, "A mob owes 3 at most");
        Favours.owe(p, b, 1);
        h.assertTrue(Favours.total(p) == ChaosMistTuning.FAVOURS_PER_MOB + 1, "Four favours owed in all");
        h.assertTrue(Favours.spend(p, a.getUUID()) && Favours.owed(p, a.getUUID()) == ChaosMistTuning.FAVOURS_PER_MOB - 1, "One spent");
        h.assertTrue(Favours.spend(p, b.getUUID()) && Favours.owed(p, b.getUUID()) == 0, "The other's only favour spent");
        h.assertTrue(!Favours.spend(p, b.getUUID()), "Nothing left to spend from it");
        h.assertTrue(Favours.favours(p).size() == 1, "Only the first mob is still listed");
        h.succeed();
    }

    /** A favour fades FAVOUR_FADE_SECONDS after it was owed (0 here, so it is gone at once). */
    private static void favourFades(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-fade");
        Zombie a = zombie(h, 1, 1);
        int fade = ChaosMistTuning.FAVOUR_FADE_SECONDS;
        try {
            Favours.owe(p, a, 1);
            h.assertTrue(Favours.owed(p, a.getUUID()) == 1, "Owed while its clock runs");
            ChaosMistTuning.FAVOUR_FADE_SECONDS = 0;
            Favours.owe(p, a, 1);                                  // a new favour starts the clock again: now ending now
            h.assertTrue(Favours.owed(p, a.getUUID()) == 0 && Favours.favours(p).isEmpty(), "Faded: nothing owed");
        } finally {
            ChaosMistTuning.FAVOUR_FADE_SECONDS = fade;
        }
        h.succeed();
    }

    /** A mob that dies owes nothing and is owed nothing. */
    private static void deadOweNothing(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-dead");
        Zombie a = zombie(h, 1, 1);
        Favours.owe(p, a, 2);
        Favours.credit(p, a, 80, 100);
        h.assertTrue(Favours.owed(p, a.getUUID()) == 2 && Favours.debt(p, a.getUUID()) != null, "Owes and is owed");
        a.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 1000f);
        h.assertTrue(!a.isAlive(), "It died");
        h.assertTrue(Favours.owed(p, a.getUUID()) == 0 && Favours.debt(p, a.getUUID()) == null, "Both are gone with it");
        h.succeed();
    }

    /** Every owing mob near comes, one per favour, the attacker never; favours spent, Gray paid, then a cooldown. */
    private static void callForHelp(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-call");
        Zombie a = zombie(h, 1, 1), b = zombie(h, 0, 1), foe = zombie(h, 2, 1);
        Favours.owe(p, a, 2);
        Favours.owe(p, b, 1);
        Favours.owe(p, foe, 1);
        int came = Favours.callForHelp(p, foe);
        h.assertTrue(came == 2, "Two helpers came (" + came + ")");
        h.assertTrue(HelpingHand.isHelping(a, p) && HelpingHand.isHelping(b, p), "Both help the player");
        h.assertTrue(!HelpingHand.isHelping(foe), "The attacker owes a favour but does not help against itself");
        h.assertTrue(MobFriends.isFriendOf(a, p), "A helper is the player's friend while it helps");
        h.assertTrue(Favours.owed(p, a.getUUID()) == 1, "The mob owing two came once and keeps one");
        h.assertTrue(Favours.owed(p, b.getUUID()) == 0, "The other's favour is spent");
        h.assertTrue(Favours.owed(p, foe.getUUID()) == 1, "The attacker's favour is untouched");
        h.assertTrue(near(GrayBar.get(p), ChaosMistTuning.GRAY_PER_FAVOUR_REPAID * 2 * ChaosMist.rate(p)), "Gray for two favours repaid");
        h.assertTrue(Favours.callCoolingDown(p), "A cooldown follows");
        h.assertTrue(Favours.callForHelp(p, foe) == 0, "No second call during it");
        h.succeed();
    }

    /** A real blow taking the bearer below 40% calls the favours in, a tick later. */
    private static void callBelow40(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-low");
        Zombie a = zombie(h, 1, 1);
        Favours.owe(p, a, 1);
        p.setHealth(p.getMaxHealth() * .5f);                         // 10 of 20
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), p.getMaxHealth() * .15f);   // to 7
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.isAlive() && p.getHealth() < p.getMaxHealth() * ChaosMistTuning.FAVOUR_CALL_BELOW, "Below 40%");
            h.assertTrue(HelpingHand.isHelping(a, p), "The owing zombie came to help");
            h.assertTrue(Favours.owed(p, a.getUUID()) == 0, "Its favour is spent");
            h.succeed();
        });
    }

    /** Merely carried, the sphere's call reaches FAVOUR_CALL_RADIUS_DORMANT (16), not 32. */
    private static void dormantReach(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = bearer(h, Hold.INVENTORY, "cm-ledger-sleep");
        h.assertTrue(!ChaosMist.awake(p) && ChaosMist.carries(p), "Carried, not held");
        Zombie close = zombie(h, 1, 10), far = zombie(h, 1, 22);
        Favours.owe(p, close, 1);
        Favours.owe(p, far, 1);
        h.assertTrue(Favours.callForHelp(p, null) == 1, "Only the near one came");
        h.assertTrue(HelpingHand.isHelping(close, p) && !HelpingHand.isHelping(far), "The far one stays where it is");
        h.assertTrue(Favours.owed(p, far.getUUID()) == 1, "And keeps its favour");
        h.succeed();
    }

    /** A helper goes back to itself when its time is up, and then leaves its player alone for a while. */
    private static void helperEnds(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-ends");
        Zombie a = zombie(h, 1, 1);
        h.assertTrue(HelpingHand.send(a, p, null, 10, 200), "Sent for half a second");
        h.assertTrue(HelpingHand.ticksLeft(a) > 0 && HelpingHand.ownerOf(a).equals(p.getUUID()), "It helps the player");
        h.runAfterDelay(30, () -> {
            h.assertTrue(!HelpingHand.isHelping(a), "Its time is up");
            h.assertTrue(!MobFriends.isFriendMob(a), "No one's friend again");
            h.assertTrue(Forgotten.isForgotten(a, p), "It leaves the player alone for a while");
            h.succeed();
        });
    }

    // =========================
    // Debts you owe
    // =========================

    /** A short deal goes on credit (60% to 100% of the price); items pay it off, first the debt, then the deal. */
    private static void creditSettle(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-credit");
        Zombie a = zombie(h, 1, 1), b = zombie(h, 0, 1);
        h.assertTrue(!Favours.credit(p, a, 100, 100), "Paid in full: no debt");
        h.assertTrue(!Favours.credit(p, b, 50, 100), "Half the price is too short for credit");
        h.assertTrue(Favours.credit(p, a, 80, 100), "80%: on credit");
        Favours.Debt debt = Favours.debt(p, a.getUUID());
        h.assertTrue(debt != null && near(debt.owed(), 20) && near(debt.share(), .2), "Owes 20, a fifth of the price");
        h.assertTrue(near(Favours.settle(p, a.getUUID(), 5), 0), "5 offered goes into the debt");
        h.assertTrue(near(Favours.debt(p, a.getUUID()).owed(), 15), "15 left");
        double gray = GrayBar.get(p);
        h.assertTrue(near(Favours.settle(p, a.getUUID(), 30), 15), "30 offered: 15 pays the debt, 15 goes to the deal");
        h.assertTrue(Favours.debt(p, a.getUUID()) == null, "Paid off");
        h.assertTrue(near(GrayBar.get(p) - gray, ChaosMistTuning.GRAY_PER_DEBT_PAID * ChaosMist.rate(p)), "A debt paid is a deal kept: Gray");
        h.assertTrue(near(Favours.settle(p, b.getUUID(), 7), 7), "No debt: all of it goes to the deal");
        h.succeed();
    }

    /** Paying with Gray from the ledger: 40 Gray per whole price, 5 at least; refused without the Gray. */
    private static void payWithGray(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-paygray");
        Zombie a = zombie(h, 1, 1), b = zombie(h, 0, 1);
        Favours.credit(p, a, 80, 100);
        Favours.credit(p, b, 98, 100);
        int cost = Favours.grayToPay(Favours.debt(p, a.getUUID()));
        h.assertTrue(cost == 8, "A fifth of the price: 8 Gray (" + cost + ")");
        h.assertTrue(Favours.grayToPay(Favours.debt(p, b.getUUID())) == ChaosMistTuning.DEBT_GRAY_MIN, "A small debt still costs 5");
        GrayBar.set(p, 3);
        GrayLedger.act(p, GrayLedger.Action.PAY_DEBT, a.getUUID().toString());
        h.assertTrue(Favours.debt(p, a.getUUID()) != null && near(GrayBar.get(p), 3), "3 Gray is not enough: nothing paid");
        GrayBar.set(p, 20);
        GrayLedger.act(p, GrayLedger.Action.PAY_DEBT, a.getUUID().toString());
        h.assertTrue(Favours.debt(p, a.getUUID()) == null && near(GrayBar.get(p), 12), "Paid from the ledger: 8 Gray gone");
        GrayLedger.act(p, GrayLedger.Action.PAY_DEBT, "not-a-mob");
        h.assertTrue(near(GrayBar.get(p), 12), "A made-up key does nothing");
        h.succeed();
    }

    /** A debt left unpaid: Hex, lost Gray, the mob turns on you, the listeners hear it, the debt is gone. */
    private static void debtDefaults(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-default");
        Zombie a = zombie(h, 1, 1);
        GrayBar.set(p, 30);
        double hex = FortuneBars.get(p, FortuneBars.Bar.HEX);
        Favours.credit(p, a, 80, 100);
        AtomicInteger heard = new AtomicInteger();
        Favours.onDefault((who, debt) -> { if (who == p && debt.mob().equals(a.getUUID())) heard.incrementAndGet(); });
        Favours.defaultOn(p, Favours.debt(p, a.getUUID()));
        h.assertTrue(Favours.debt(p, a.getUUID()) == null, "The debt is gone");
        h.assertTrue(near(GrayBar.get(p), 30 - ChaosMistTuning.DEBT_DEFAULT_GRAY_LOST), "Gray lost");
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.HEX) > hex, "Hex filled");
        h.assertTrue(Taunt.targetOf(a) == p, "The mob comes after the debtor");
        h.assertTrue(heard.get() == 1, "The listener heard it once");
        h.succeed();
    }

    /** With DEBT_DUE_SECONDS 0 a debt comes due at the next once-a-second check, sphere or not. */
    private static void debtComesDue(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "cm-ledger-due");
        Zombie a = zombie(h, 1, 1);
        int due = ChaosMistTuning.DEBT_DUE_SECONDS;
        ChaosMistTuning.DEBT_DUE_SECONDS = 0;
        h.addCleanup(ok -> ChaosMistTuning.DEBT_DUE_SECONDS = due);
        Favours.credit(p, a, 90, 100);
        ChaosMistTuning.DEBT_DUE_SECONDS = due;
        h.assertTrue(Favours.debt(p, a.getUUID()) != null, "A debt, due now");
        Favours.check(p);                                            // the once-a-second check (test players do not tick)
        h.assertTrue(Favours.debt(p, a.getUUID()) == null, "It came due without the sphere on them");
        h.assertTrue(Taunt.targetOf(a) == p, "And the mob came after them");
        h.succeed();
    }

    // =========================
    // The ledger
    // =========================

    /** Every section reaches the ledger, in screen order, with the right buttons. */
    private static void lines(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-lines");
        Zombie owing = zombie(h, 1, 1), owed = zombie(h, 0, 1), guilty = zombie(h, 2, 1);
        Favours.owe(p, owing, 2);
        Favours.credit(p, owed, 80, 100);
        Guilt.mark(guilty, p, 2);
        String key = "test-conflict-" + UUID.randomUUID();
        GrayLedger.addSource(who -> who == p
                ? List.of(GrayLedger.Line.of(GrayLedger.Section.CONFLICTS, key, "A against B", "They fight", 200, 400))
                : List.of());

        List<GrayLedger.Line> lines = GrayLedger.lines(p);
        GrayLedger.Line favour = find(lines, GrayLedger.Section.FAVOURS, owing.getUUID().toString());
        GrayLedger.Line debt = find(lines, GrayLedger.Section.DEBTS, owed.getUUID().toString());
        GrayLedger.Line guilt = find(lines, GrayLedger.Section.GUILT, guilty.getUUID().toString());
        GrayLedger.Line conflict = find(lines, GrayLedger.Section.CONFLICTS, key);
        h.assertTrue(favour != null && favour.detail().contains("2 favours") && favour.ticksLeft() > 0, "The favour is listed with its time");
        h.assertTrue(debt != null && debt.grayCost() == 8 && !debt.endable(), "The debt is listed, payable with 8 Gray");
        h.assertTrue(guilt != null && guilt.detail().contains("x2"), "The guilty zombie is listed with its stacks");
        h.assertTrue(conflict != null && conflict.ticksLeft() == 200, "A part's own source is listed");
        for (int i = 1; i < lines.size(); i++)
            h.assertTrue(lines.get(i - 1).section().ordinal() <= lines.get(i).section().ordinal(), "In screen order");
        h.assertTrue(GrayLedger.count(p, GrayLedger.Section.FAVOURS) == 1, "One favour line");
        h.succeed();
    }

    private static GrayLedger.Line find(List<GrayLedger.Line> lines, GrayLedger.Section section, String key) {
        for (GrayLedger.Line line : lines) if (line.section() == section && line.key().equals(key)) return line;
        return null;
    }

    /** sneak + R routes to GrayLedger.open; it is open until the screen says it closed; a refresh is fine either way. */
    private static void openClose(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-open");
        ChaosMist.UNIQUENESS.id();                                   // the item is registered and its parts joined
        ChaosMistKeys.Hooks.openLedger.accept(p);
        h.assertTrue(GrayLedger.isOpen(p), "The sneak + R hook opens the ledger");
        GrayLedger.act(p, GrayLedger.Action.REFRESH, "");
        h.assertTrue(GrayLedger.isOpen(p), "A refresh keeps it open");
        GrayLedger.act(p, GrayLedger.Action.CLOSE, "");
        h.assertTrue(!GrayLedger.isOpen(p), "Closed by the screen");
        h.succeed();
    }

    /** An offer the zombie takes, paid well over its price (up to 3 favours), and the stack it would take. */
    private static Contracts.Offer dealWith(GameTestHelper h, ServerPlayer p, Zombie mob) {
        ItemStack stack = new ItemStack(Items.NETHER_STAR, 64);
        double price = Contracts.price(mob, p), per = ItemWorth.perItem(stack);
        h.assertTrue(per * 64 >= price * 3, "64 nether stars are worth three times a zombie's price");
        Contracts.Offer offer = Contracts.offer(p, mob, stack, Contracts.Rolls.FAIR);
        h.assertTrue(offer.deal(), "The zombie took the deal");
        return offer;
    }

    /** A deal paid over the price leaves the favours it is worth (LedgerLinks); its contract is on the ledger. */
    private static void overpaidDeal(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-overpay");
        Zombie a = zombie(h, 1, 1);
        Contract contract = dealWith(h, p, a).contract();
        int expect = Favours.favoursFor(contract.paid(), contract.price());
        h.assertTrue(expect > 0, "It was overpaid");
        h.assertTrue(Favours.owed(p, a.getUUID()) == expect, "It owes " + expect + " favours (" + Favours.owed(p, a.getUUID()) + ")");
        GrayLedger.Line line = find(GrayLedger.lines(p), GrayLedger.Section.CONTRACTS, contract.id().toString());
        h.assertTrue(line != null && line.endable() && line.ticksLeft() > 0 && line.totalTicks() == contract.term(),
                "The contract is listed with its term and can be ended");
        h.succeed();
    }

    /** "End fairly" from the ledger ends the deal as CANCELLED (no breach); a key not listed does nothing. */
    private static void endContract(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-endc");
        Zombie a = zombie(h, 1, 1);
        Contract contract = dealWith(h, p, a).contract();
        GrayLedger.act(p, GrayLedger.Action.END_CONTRACT, UUID.randomUUID().toString());
        h.assertTrue(Contracts.isBound(p, a), "A made-up contract key ends nothing");
        double gray = GrayBar.get(p);
        GrayLedger.act(p, GrayLedger.Action.END_CONTRACT, contract.id().toString());
        h.assertTrue(!Contracts.isBound(p, a) && Contracts.open(p).isEmpty(), "The deal is over");
        boolean cancelled = false;
        for (Contract old : Contracts.history(p)) cancelled |= old.id().equals(contract.id()) && old.state() == Contract.State.CANCELLED;
        h.assertTrue(cancelled, "Ended as a fair end (cancelled), not broken");
        h.assertTrue(near(GrayBar.get(p), gray), "No Gray for it");
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "And no shadows hurt the player");
        h.succeed();
    }

    /** A Breach wipes the favours that mob owed. */
    private static void breachWipesFavours(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-breach");
        Zombie a = zombie(h, 1, 1);
        dealWith(h, p, a);
        h.assertTrue(Favours.owed(p, a.getUUID()) > 0, "It owes favours");
        h.assertTrue(Contracts.breach(p, a) != null, "The deal is broken");
        h.assertTrue(Favours.owed(p, a.getUUID()) == 0, "It owes a cheat nothing");
        h.succeed();
    }

    /** The ledger's packet carries every field there and back, an endless line (-1) too. */
    private static void packet(GameTestHelper h) {
        List<GrayLedger.Line> lines = new ArrayList<>();
        lines.add(GrayLedger.Line.of(GrayLedger.Section.CONTRACTS, "k1", "Zombie", "Truce", 1200, 2400).endable());
        lines.add(GrayLedger.Line.of(GrayLedger.Section.DEBTS, "k2", "Skeleton", "You owe 20%", 600, 12000).payable(8));
        lines.add(GrayLedger.Line.of(GrayLedger.Section.CONFLICTS, "k3", "A against B", "", -1, 0));
        GrayLedgerPacket out = new GrayLedgerPacket(true, 42.5f, false, 120, lines);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        out.encode(buffer);
        GrayLedgerPacket in = new GrayLedgerPacket(buffer);
        h.assertTrue(in.refresh() && in.gray() == 42.5f && !in.awake() && in.callCooldown() == 120, "The header comes through");
        h.assertTrue(in.lines().equals(lines), "Every line comes through unchanged");
        GrayLedgerActionPacket action = new GrayLedgerActionPacket(GrayLedger.Action.PAY_DEBT, "k2");
        FriendlyByteBuf back = new FriendlyByteBuf(Unpooled.buffer());
        action.encode(back);
        h.assertTrue(new GrayLedgerActionPacket(back).equals(action), "The screen's action comes through");
        h.succeed();
    }

    /** HealthDrop.crosses: only the blow that carries it from at or above the share to below it, alive. */
    private static void healthDrop(GameTestHelper h) {
        Zombie a = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1), 20, 20);
        h.assertTrue(HealthDrop.crosses(a, .4, 13), "20 to 7: below 40%");
        h.assertTrue(!HealthDrop.crosses(a, .4, 11), "20 to 9: still above");
        h.assertTrue(!HealthDrop.crosses(a, .4, 25), "A killing blow is no crossing");
        a.setHealth(7);
        h.assertTrue(!HealthDrop.crosses(a, .4, 2), "Already below: no new crossing");
        a.setHealth(8);
        h.assertTrue(HealthDrop.crosses(a, .4, 1), "Exactly at 40% counts as above");
        h.succeed();
    }

    /** Part 7 is joined: sneak + R reaches the ledger. */
    private static void wired(GameTestHelper h) {
        ChaosMist.UNIQUENESS.id();
        h.assertTrue(ChaosMistWiring.connected(), "The parts are joined");
        ServerPlayer p = bearer(h, Hold.HAND, "cm-ledger-wired");
        GrayLedger.act(p, GrayLedger.Action.CLOSE, "");
        ChaosMistKeys.Hooks.openLedger.accept(p);
        h.assertTrue(GrayLedger.isOpen(p), "ChaosMistKeys.Hooks.openLedger is GrayLedger.open");
        GrayLedger.act(p, GrayLedger.Action.CLOSE, "");
        h.succeed();
    }
}
