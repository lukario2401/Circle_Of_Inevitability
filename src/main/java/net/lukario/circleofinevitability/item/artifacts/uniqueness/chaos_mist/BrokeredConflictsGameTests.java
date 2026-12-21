package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Real-server checks for brokering conflicts (Chaos Mist part 8, BrokeredConflicts) and the shared Feud helper it
 * stands on: picking A then B, the price (15 Gray, free for two guilty), refusals, the 5 s window, withdrawing, how a
 * deal ends (kept, killed, meddled, put away) and what each pays, dormant length, the cap, R routing and the client
 * packet. Run with -PonlyTests=chaos_mist_broker (or chaos_mist for every part).
 */
public final class BrokeredConflictsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_broker_pick", () -> BrokeredConflictsGameTests::pick);
        FUNCTIONS.register("chaos_mist_broker_deal", () -> BrokeredConflictsGameTests::deal);
        FUNCTIONS.register("chaos_mist_broker_free_guilty", () -> BrokeredConflictsGameTests::freeGuilty);
        FUNCTIONS.register("chaos_mist_broker_one_guilty_pays", () -> BrokeredConflictsGameTests::oneGuiltyPays);
        FUNCTIONS.register("chaos_mist_broker_no_gray", () -> BrokeredConflictsGameTests::noGray);
        FUNCTIONS.register("chaos_mist_broker_refusals", () -> BrokeredConflictsGameTests::refusals);
        FUNCTIONS.register("chaos_mist_broker_too_far", () -> BrokeredConflictsGameTests::tooFar);
        FUNCTIONS.register("chaos_mist_broker_max", () -> BrokeredConflictsGameTests::max);
        FUNCTIONS.register("chaos_mist_broker_withdraw", () -> BrokeredConflictsGameTests::withdraw);
        FUNCTIONS.register("chaos_mist_broker_expired", () -> BrokeredConflictsGameTests::expired);
        FUNCTIONS.register("chaos_mist_broker_kept", () -> BrokeredConflictsGameTests::kept);
        FUNCTIONS.register("chaos_mist_broker_killed", () -> BrokeredConflictsGameTests::killed);
        FUNCTIONS.register("chaos_mist_broker_meddled", () -> BrokeredConflictsGameTests::meddled);
        FUNCTIONS.register("chaos_mist_broker_cancel", () -> BrokeredConflictsGameTests::cancel);
        FUNCTIONS.register("chaos_mist_broker_put_away", () -> BrokeredConflictsGameTests::putAway);
        FUNCTIONS.register("chaos_mist_broker_dormant", () -> BrokeredConflictsGameTests::dormant);
        FUNCTIONS.register("chaos_mist_broker_keys", () -> BrokeredConflictsGameTests::keys);
        FUNCTIONS.register("chaos_mist_broker_packet", () -> BrokeredConflictsGameTests::packet);
        FUNCTIONS.register("chaos_mist_broker_ledger", () -> BrokeredConflictsGameTests::ledger);
        FUNCTIONS.register("chaos_mist_broker_feud_strikes", () -> BrokeredConflictsGameTests::feudStrikes);
        FUNCTIONS.register("chaos_mist_broker_feud_apart", () -> BrokeredConflictsGameTests::feudApart);
        FUNCTIONS.register("chaos_mist_broker_feud_cleanup", () -> BrokeredConflictsGameTests::feudCleanup);
    }
    private BrokeredConflictsGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;
    private static final double EPS = 1e-6;

    /** A test player holding the sphere as 'hold' with 'gray' Gray. Names stay within 16 characters. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name, double gray) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        GrayBar.set(p, gray);
        h.addCleanup(ok -> BrokeredConflicts.endAll(p, BrokeredConflicts.Outcome.CANCELLED));
        return p;
    }

    /** A zombie with no AI at (x, 1, z) of the test. */
    private static Mob zombie(GameTestHelper h, int x, int z) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(x, 1, z));
    }

    /** Puts every part 8 number back as it was when the test ends. */
    private static void keepTuning(GameTestHelper h) {
        int pick = ChaosMistTuning.BROKER_PICK_SECONDS, max = ChaosMistTuning.BROKER_MAX_ACTIVE, guilt = ChaosMistTuning.BROKER_KILLER_GUILT;
        double seconds = ChaosMistTuning.BROKER_SECONDS, cost = ChaosMistTuning.BROKER_COST, apart = ChaosMistTuning.BROKER_APART;
        h.addCleanup(ok -> {
            ChaosMistTuning.BROKER_PICK_SECONDS = pick;
            ChaosMistTuning.BROKER_MAX_ACTIVE = max;
            ChaosMistTuning.BROKER_KILLER_GUILT = guilt;
            ChaosMistTuning.BROKER_SECONDS = seconds;
            ChaosMistTuning.BROKER_COST = cost;
            ChaosMistTuning.BROKER_APART = apart;
        });
    }

    /** Picks a, then b: the deal (or null). */
    private static BrokeredConflicts.Conflict strike(ServerPlayer p, Mob a, Mob b) {
        BrokeredConflicts.onDoubleTap(p, a);
        BrokeredConflicts.onDoubleTap(p, b);
        return BrokeredConflicts.of(a);
    }

    // =========================
    // Picking and paying
    // =========================

    /** The first double tap picks A: it waits, glows, and nothing is paid yet. */
    private static void pick(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-pick", 50);
        Mob a = zombie(h, 1, 2);
        h.assertTrue(BrokeredConflicts.onDoubleTap(p, a), "A is picked");
        h.assertTrue(BrokeredConflicts.pending(p) == a, "A waits for its partner");
        h.assertTrue(BrokeredConflicts.pendingTicksLeft(p) > 0, "Its window is running");
        h.assertTrue(a.hasEffect(MobEffects.GLOWING), "A glows while it listens");
        h.assertTrue(Math.abs(GrayBar.get(p) - 50) < EPS, "Picking costs nothing");
        h.assertTrue(BrokeredConflicts.count(p) == 0, "No deal yet");
        h.succeed();
    }

    /** A then B: they are set on each other, 15 Gray paid, the deal listed for its full time. */
    private static void deal(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-deal", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null, "The deal is struck");
        h.assertTrue(!c.free() && Math.abs(c.paid() - ChaosMistTuning.BROKER_COST) < EPS, "It cost BROKER_COST");
        h.assertTrue(Math.abs(GrayBar.get(p) - (20 - ChaosMistTuning.BROKER_COST)) < EPS, "Gray went down by it, now " + GrayBar.get(p));
        h.assertTrue(Taunt.targetOf(a) == b && Taunt.targetOf(b) == a, "Each is made to go after the other");
        h.assertTrue(Feud.of(a) == c.feud() && Feud.of(b) == c.feud(), "Both are in the one feud");
        h.assertTrue(c.length() == (int) Math.round(ChaosMistTuning.BROKER_SECONDS * 20), "It lasts BROKER_SECONDS held");
        h.assertTrue(BrokeredConflicts.active(p).size() == 1 && BrokeredConflicts.pending(p) == null, "Listed; the pick is used up");
        h.assertTrue(!a.hasEffect(MobEffects.GLOWING), "A stops glowing once the deal is struck");
        h.succeed();
    }

    /** Two mobs guilty toward the holder are brokered for free, with no Gray at all. */
    private static void freeGuilty(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-free", 0);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        Guilt.mark(a, p);
        Guilt.mark(b, p);
        h.assertTrue(BrokeredConflicts.isFree(p, a, b), "Both guilty: free");
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null && c.free() && c.paid() == 0, "Struck for nothing");
        h.assertTrue(GrayBar.get(p) == 0, "No Gray spent");
        h.succeed();
    }

    /** One guilty is not enough: the deal costs as usual. Guilt toward someone else does not count. */
    private static void oneGuiltyPays(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-one", 30);
        ServerPlayer other = TestKit.player(h, "cm-broker-oth");
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        Guilt.mark(a, p);
        Guilt.mark(b, other);
        h.assertTrue(!BrokeredConflicts.isFree(p, a, b), "One guilty toward me, one toward another: not free");
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null && !c.free(), "Struck, paid");
        h.assertTrue(Math.abs(GrayBar.get(p) - (30 - ChaosMistTuning.BROKER_COST)) < EPS, "15 Gray paid");
        h.succeed();
    }

    /** Short of Gray: refused, nothing spent, nobody taunted, the pick gone. */
    private static void noGray(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-poor", 10);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c == null && BrokeredConflicts.count(p) == 0, "No deal");
        h.assertTrue(Math.abs(GrayBar.get(p) - 10) < EPS, "Nothing spent");
        h.assertTrue(!Taunt.isTaunted(a) && !Taunt.isTaunted(b), "Nobody was set on anybody");
        h.assertTrue(BrokeredConflicts.pending(p) == null, "The pick is used up");
        h.succeed();
    }

    /** The same mob twice, a player, a mob already in a deal: refused, with the pick kept for the same-mob case. */
    private static void refusals(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-ref", 100);
        ServerPlayer other = TestKit.player(h, "cm-broker-ref2");
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2), c = zombie(h, 1, 2);
        h.assertTrue(BrokeredConflicts.refusal(p, other) == BrokeredConflicts.Fail.PLAYER, "Players make their own deals");
        h.assertTrue(!BrokeredConflicts.pickFirst(p, other), "A player cannot be picked");
        BrokeredConflicts.onDoubleTap(p, a);
        h.assertTrue(!BrokeredConflicts.onDoubleTap(p, a), "A twice is no deal");
        h.assertTrue(BrokeredConflicts.pending(p) == a, "...and A still waits for a real partner");
        h.assertTrue(BrokeredConflicts.onDoubleTap(p, b) && BrokeredConflicts.of(a) != null, "A and B deal");
        h.assertTrue(BrokeredConflicts.refusal(p, a) == BrokeredConflicts.Fail.BUSY, "A is bound already");
        h.assertTrue(!BrokeredConflicts.pickFirst(p, a), "So it cannot be picked again");
        h.assertTrue(BrokeredConflicts.refusal(p, c) == null, "A free zombie can");
        h.succeed();
    }

    /** Two further apart than BROKER_APART cannot be brokered. */
    private static void tooFar(GameTestHelper h) {
        keepTuning(h);
        ChaosMistTuning.BROKER_APART = 1.5;
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-far", 100);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        h.assertTrue(strike(p, a, b) == null, "Two blocks apart, 1.5 allowed: refused");
        h.assertTrue(Math.abs(GrayBar.get(p) - 100) < EPS, "Nothing spent");
        h.succeed();
    }

    /** No more than BROKER_MAX_ACTIVE deals at once. */
    private static void max(GameTestHelper h) {
        keepTuning(h);
        ChaosMistTuning.BROKER_MAX_ACTIVE = 1;
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-max", 100);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2), c = zombie(h, 0, 1), d = zombie(h, 2, 1);
        h.assertTrue(strike(p, a, b) != null, "The first deal");
        h.assertTrue(!BrokeredConflicts.onDoubleTap(p, c), "A second cannot even be started");
        h.assertTrue(BrokeredConflicts.broker(p, c, d) == null && BrokeredConflicts.count(p) == 1, "Nor struck directly");
        h.succeed();
    }

    /** Double-tap on nothing withdraws a waiting pick; with none waiting it does nothing. */
    private static void withdraw(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-wd", 50);
        Mob a = zombie(h, 1, 2);
        h.assertTrue(!BrokeredConflicts.withdraw(p), "Nothing to withdraw");
        BrokeredConflicts.onDoubleTap(p, a);
        h.assertTrue(BrokeredConflicts.withdraw(p), "The offer is withdrawn");
        h.assertTrue(BrokeredConflicts.pending(p) == null && !a.hasEffect(MobEffects.GLOWING), "No pick, no glow");
        h.succeed();
    }

    /** A pick that waits past BROKER_PICK_SECONDS lapses. */
    private static void expired(GameTestHelper h) {
        keepTuning(h);
        ChaosMistTuning.BROKER_PICK_SECONDS = 1;
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-exp", 50);
        Mob a = zombie(h, 1, 2);
        BrokeredConflicts.onDoubleTap(p, a);
        h.runAfterDelay(25, () -> {
            h.assertTrue(BrokeredConflicts.pending(p) == null, "After 1 s and a bit the offer has lapsed");
            h.succeed();
        });
    }

    // =========================
    // How deals end
    // =========================

    /** A deal kept to its end pays GRAY_PER_BROKERED and takes the taunts off. */
    private static void kept(GameTestHelper h) {
        keepTuning(h);
        ChaosMistTuning.BROKER_SECONDS = 1;
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-kept", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null, "Struck");
        double after = GrayBar.get(p);
        h.runAfterDelay(30, () -> {
            h.assertTrue(BrokeredConflicts.count(p) == 0 && c.feud().over(), "It ran its course");
            h.assertTrue(Math.abs(GrayBar.get(p) - (after + ChaosMistTuning.GRAY_PER_BROKERED)) < EPS,
                    "Kept: +GRAY_PER_BROKERED, Gray now " + GrayBar.get(p));
            h.assertTrue(!Taunt.isTaunted(a) && !Taunt.isTaunted(b), "Neither is taunted any more");
            h.assertTrue(a.getTarget() != b && b.getTarget() != a, "Neither goes after the other");
            h.succeed();
        });
    }

    /** One kills the other: the deal closes, pays more, and the winner is guilty toward the holder. */
    private static void killed(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-kill", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        AtomicReference<BrokeredConflicts.Outcome> heard = new AtomicReference<>();
        BrokeredConflicts.onEnd((player, conflict, how, survivor, gray) -> {
            if (conflict.involves(a)) heard.set(how);
        });
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null, "Struck");
        double after = GrayBar.get(p);
        ServerLevel sl = h.getLevel();
        b.hurtServer(sl, sl.damageSources().mobAttack(a), 1000f);
        h.runAfterDelay(2, () -> {
            h.assertTrue(heard.get() == BrokeredConflicts.Outcome.KILLED, "The end listener heard KILLED, got " + heard.get());
            h.assertTrue(BrokeredConflicts.count(p) == 0, "The deal is closed");
            h.assertTrue(Math.abs(GrayBar.get(p) - (after + ChaosMistTuning.GRAY_PER_BROKERED + ChaosMistTuning.BROKER_GRAY_KILL)) < EPS,
                    "Closed with a death: kept + kill Gray, now " + GrayBar.get(p));
            h.assertTrue(Guilt.stacks(a, p) == ChaosMistTuning.BROKER_KILLER_GUILT, "The winner is guilty toward the holder");
            h.succeed();
        });
    }

    /** The holder hitting one of the two: the deal is off and nothing is paid. */
    private static void meddled(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-med", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null, "Struck");
        double after = GrayBar.get(p);
        ServerLevel sl = h.getLevel();
        a.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
        h.assertTrue(BrokeredConflicts.count(p) == 0 && c.feud().over(), "Meddling ends it at once");
        h.assertTrue(Math.abs(GrayBar.get(p) - after) < EPS, "Nothing paid for a meddled deal");
        h.assertTrue(!Taunt.isTaunted(b), "B is let go too");
        h.succeed();
    }

    /** The Ledger's cancel: a fair end, no Gray either way. */
    private static void cancel(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-can", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        double after = GrayBar.get(p);
        h.assertTrue(BrokeredConflicts.cancel(p, c.id()), "Cancelled");
        h.assertTrue(!BrokeredConflicts.cancel(p, c.id()), "Only once");
        h.assertTrue(BrokeredConflicts.count(p) == 0 && Math.abs(GrayBar.get(p) - after) < EPS, "Gone, no Gray back, none paid");
        h.succeed();
    }

    /** Putting the sphere away (not on you at all) ends every deal unpaid within half a second. */
    private static void putAway(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-away", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null, "Struck");
        double after = GrayBar.get(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.runAfterDelay(12, () -> {
            h.assertTrue(BrokeredConflicts.count(p) == 0 && c.feud().over(), "No broker, no deal");
            h.assertTrue(Math.abs(GrayBar.get(p) - after) < EPS, "And no Gray");
            h.succeed();
        });
    }

    /** Carried, not held: the deal lasts half as long. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, "cm-broker-dorm", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.Conflict c = strike(p, a, b);
        h.assertTrue(c != null, "Struck while carried");
        int expected = (int) Math.round(ChaosMistTuning.BROKER_SECONDS * ChaosMistTuning.CARRIED_POWER * 20);
        h.assertTrue(c.length() == expected, "Half as long carried: " + c.length() + " vs " + expected);
        h.succeed();
    }

    // =========================
    // Wiring and sync
    // =========================

    /** ChaosMistKeys' double tap reaches part 8: the mob straight ahead is picked. */
    private static void keys(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-keys", 50);
        p.setYRot(0);
        p.setYHeadRot(0);
        p.setXRot(0);
        Mob a = zombie(h, 1, 2);
        h.assertTrue(ChaosMistWiring.connected(), "The parts are joined");
        ChaosMistKeys.doubleTap(p);
        h.assertTrue(BrokeredConflicts.pending(p) == a, "Double-tap R on the zombie ahead picks it");
        p.setXRot(-90);                                                   // look at the sky: nothing there
        ChaosMistKeys.doubleTap(p);
        h.assertTrue(BrokeredConflicts.pending(p) == null, "Double-tap R on nothing withdraws it");
        h.succeed();
    }

    /** What the holder's client is told: the waiting pick, then the deal's two ids and its time. */
    private static void packet(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-pkt", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.onDoubleTap(p, a);
        BrokeredConflictsPacket first = BrokeredConflictsPacket.of(p);
        h.assertTrue(first.pending() == a.getId() && first.pendingLeft() > 0 && first.a().length == 0, "The pick, no deal");
        BrokeredConflicts.onDoubleTap(p, b);
        BrokeredConflictsPacket then = BrokeredConflictsPacket.of(p);
        h.assertTrue(then.pending() == -1, "No pick waiting");
        h.assertTrue(then.a().length == 1 && then.a()[0] == a.getId() && then.b()[0] == b.getId(), "The deal's two ids");
        h.assertTrue(then.left()[0] > 0 && then.total()[0] >= then.left()[0] && !then.free()[0], "Its time, paid");
        h.succeed();
    }

    /** The Gray Ledger lists the waiting pick, then the deal under "Brokered conflicts" with its time. */
    private static void ledger(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-broker-led", 20);
        Mob a = zombie(h, 0, 2), b = zombie(h, 2, 2);
        BrokeredConflicts.onDoubleTap(p, a);
        h.assertTrue(GrayLedger.count(p, GrayLedger.Section.CONFLICTS) == 1, "The waiting pick is listed");
        BrokeredConflicts.Conflict c = strike2(p, b, a);
        h.assertTrue(c != null, "Struck");
        boolean found = false;
        for (GrayLedger.Line line : GrayLedger.lines(p))
            if (line.section() == GrayLedger.Section.CONFLICTS && line.key().equals("broker:" + c.id()))
                found = line.ticksLeft() > 0 && line.totalTicks() == c.length() && !line.endable();
        h.assertTrue(found, "The deal is a Brokered conflicts line with its time");
        h.assertTrue(GrayLedger.count(p, GrayLedger.Section.CONFLICTS) == 1, "And the pick line is gone");
        h.succeed();
    }

    /** The second double tap only (A is already waiting). */
    private static BrokeredConflicts.Conflict strike2(ServerPlayer p, Mob second, Mob first) {
        BrokeredConflicts.onDoubleTap(p, second);
        return BrokeredConflicts.of(first);
    }

    // =========================
    // Feud (the shared helper)
    // =========================

    /** Two pigs cannot fight by themselves: the feud walks them over and makes them hit. */
    private static void feudStrikes(GameTestHelper h) {
        Mob a = TestKit.dummy(h, EntityTypes.PIG, new BlockPos(1, 1, 1));
        Mob b = TestKit.dummy(h, EntityTypes.PIG, new BlockPos(1, 1, 2));
        float before = b.getHealth();
        Feud feud = Feud.start(a, b, 200, 16, null);
        h.assertTrue(feud != null && Feud.of(a) == feud && feud.opponent(a) == b, "The feud runs");
        h.assertTrue(Feud.start(a, b, 200, 16, null) == null, "A mob is in one feud only");
        h.runAfterDelay(Feud.STRIKE_EVERY + 5, () -> {
            h.assertTrue(b.getHealth() < before, "A pig hit the other pig: " + b.getHealth() + " < " + before);
            feud.end(Feud.End.CANCELLED);
            h.succeed();
        });
    }

    /** Further apart than allowed: APART, and the listener hears it once. */
    private static void feudApart(GameTestHelper h) {
        Mob a = zombie(h, 0, 1), b = zombie(h, 1, 1);
        AtomicReference<Feud.End> heard = new AtomicReference<>();
        int[] calls = {0};
        Feud feud = Feud.start(a, b, 200, 3, (f, how, winner) -> {
            heard.set(how);
            calls[0]++;
        });
        h.assertTrue(feud != null, "Started");
        b.teleportTo(b.getX() + 8, b.getY(), b.getZ());
        h.runAfterDelay(3, () -> {
            h.assertTrue(heard.get() == Feud.End.APART && calls[0] == 1, "APART, told once: " + heard.get() + " x" + calls[0]);
            feud.end(Feud.End.CANCELLED);
            h.assertTrue(calls[0] == 1, "Ending an ended feud tells nobody");
            h.succeed();
        });
    }

    /** Ending a feud takes off only its own taunts: a newer one put on since stays. */
    private static void feudCleanup(GameTestHelper h) {
        Mob a = zombie(h, 0, 1), b = zombie(h, 1, 1), c = zombie(h, 2, 1);
        Feud feud = Feud.start(a, b, 200, 16, null);
        h.assertTrue(feud != null, "Started");
        Taunt.apply(b, c, 200);                                    // something else takes b over
        h.runAfterDelay(2, () -> {
            h.assertTrue(feud.over(), "A feud whose mob was taunted elsewhere is off (GONE)");
            h.assertTrue(!Taunt.isTaunted(a), "a's feud taunt is off");
            h.assertTrue(Taunt.targetOf(b) == c, "b keeps the newer taunt");
            h.succeed();
        });
    }
}
