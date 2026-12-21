package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Round 2 part A: the Sequence gap in the Mist Sphere's deals (Contracts, LedgerLinks, the shared SequenceGap). The
 * bigger the gap in your favour, the cheaper, longer, stronger and safer the deal; a swindler that is not a higher
 * Sequence than you is caught. Named chaos_mist_deal_gap_*, run with -PonlyTests=chaos_mist_deal_gap.
 */
public final class ChaosMistDealGapGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_deal_gap_helper", () -> ChaosMistDealGapGameTests::helper);
        FUNCTIONS.register("chaos_mist_deal_gap_scale", () -> ChaosMistDealGapGameTests::scale);
        FUNCTIONS.register("chaos_mist_deal_gap_decide", () -> ChaosMistDealGapGameTests::decide);
        FUNCTIONS.register("chaos_mist_deal_gap_price", () -> ChaosMistDealGapGameTests::price);
        FUNCTIONS.register("chaos_mist_deal_gap_caught", () -> ChaosMistDealGapGameTests::caught);
        FUNCTIONS.register("chaos_mist_deal_gap_higher_swindles", () -> ChaosMistDealGapGameTests::higherSwindles);
        FUNCTIONS.register("chaos_mist_deal_gap_hire_strength", () -> ChaosMistDealGapGameTests::hireStrength);
        FUNCTIONS.register("chaos_mist_deal_gap_ledger", () -> ChaosMistDealGapGameTests::ledger);
    }
    private ChaosMistDealGapGameTests() {}

    private static final double EPS = 1e-6;
    private static final Contracts.Rolls FAIR = Contracts.Rolls.FAIR;
    /** Rolled to swindle, the kind that takes everything. */
    private static final Contracts.Rolls CROOKED = new Contracts.Rolls(0, 0, 0);

    private static ServerPlayer bearer(GameTestHelper h, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, ChaosMist.UNIQUENESS, Hold.HAND, name);
        GrayBar.set(p, 0);
        ContractStore.wipe(p);
        return p;
    }

    private static Zombie zombie(GameTestHelper h, BlockPos at) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, at);
    }

    /** Emeralds in the other hand worth about 'ratio' times 'price'. */
    private static ItemStack emeraldsFor(ServerPlayer p, double price, double ratio) {
        double per = ItemWorth.perItem(new ItemStack(Items.EMERALD));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.EMERALD, Math.clamp((int) Math.ceil(ratio * price / per), 1, 64)));
        return p.getItemInHand(InteractionHand.OFF_HAND);
    }

    /** The price at this standing, as offer(...) works it out. */
    private static double priceAt(Zombie z, ServerPlayer p, Contracts.Standing standing) {
        return Math.max(1, Contracts.basePrice(z, p) / standing.scale());
    }

    // =========================
    // Pure
    // =========================

    private static void helper(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cmg-helper");
        Zombie plain = zombie(h, new BlockPos(1, 1, 1)), beyonder = zombie(h, new BlockPos(1, 1, 2));
        h.assertTrue(SequenceGap.of(p, plain) == 0, "A player with no Pathway stands level with a plain zombie (both 10)");
        h.assertTrue(BeyonderMobs.make(beyonder, "Hand Of Order", 5), "The zombie can be made a Beyonder");
        h.assertTrue(SequenceGap.of(p, beyonder) == -5 && SequenceGap.stronger(beyonder, p), "A Sequence 5 mob stands 5 above them");
        h.assertTrue(Math.abs(SequenceGap.scale(0) - 1) < EPS && SequenceGap.scale(3) > 1 && SequenceGap.scale(-3) < 1, "Scale: 1 level, more ahead, less behind");
        h.assertTrue(SequenceGap.odds(.2, 5) < .2 && SequenceGap.odds(.2, -2) > .2, "Their odds shrink as you stand higher");
        h.assertTrue(SequenceGap.chance(.2, 5) > .2 && SequenceGap.chance(.9, 10) <= 1, "Your chance grows, never past sure");
        h.assertTrue(SequenceGap.longer(200, 4) > 200 && SequenceGap.longer(1, -10) == 1, "Durations scale, never below 1");
        h.assertTrue(SequenceGap.cheaper(100, 5) < 100 && SequenceGap.cheaper(100, -5) > 100, "Prices fall as you stand higher");
        h.assertTrue(SequenceGap.label(3).equals("3 Sequences above") && SequenceGap.label(-1).equals("1 Sequence below")
                && SequenceGap.label(0).equals("level"), "Labels");
        h.succeed();
    }

    private static void scale(GameTestHelper h) {
        h.assertTrue(Math.abs(Contracts.dealScale(0) - 1) < EPS, "Level: x1");
        h.assertTrue(Math.abs(Contracts.dealScale(5) - (1 + 5 * ChaosMistTuning.DEAL_GAP_PER_SEQUENCE)) < EPS, "+5: x1.75");
        h.assertTrue(Math.abs(Contracts.dealScale(-20) - ChaosMistTuning.DEAL_GAP_MIN) < EPS
                && Math.abs(Contracts.dealScale(20) - ChaosMistTuning.DEAL_GAP_MAX) < EPS, "Kept within its bounds");
        h.assertTrue(Math.abs(Contracts.acceptFloor(0) - ChaosMistTuning.ACCEPT_FLOOR) < EPS
                && Contracts.acceptFloor(5) < ChaosMistTuning.ACCEPT_FLOOR && Contracts.acceptFloor(-3) > ChaosMistTuning.ACCEPT_FLOOR,
                "The haggling floor falls as you stand higher");
        h.assertTrue(Contracts.acceptFloor(99) >= ChaosMistTuning.DEAL_FLOOR_MIN - EPS && Contracts.acceptFloor(-99) <= ChaosMistTuning.DEAL_FLOOR_MAX + EPS,
                "...within its bounds");
        h.assertTrue(Contracts.acceptChance(.8, 4) > Contracts.acceptChance(.8, 0) && Contracts.acceptChance(.8, 0) > Contracts.acceptChance(.8, -2),
                "It resists a haggled offer less the higher you stand");
        h.assertTrue(Math.abs(Contracts.swindleChance(0) - ChaosMistTuning.SWINDLE_CHANCE) < EPS
                && Contracts.swindleChance(5) < ChaosMistTuning.SWINDLE_CHANCE
                && Contracts.swindleChance(-6) > ChaosMistTuning.SWINDLE_CHANCE
                && Contracts.swindleChance(-99) <= ChaosMistTuning.DEAL_SWINDLE_MAX + EPS, "Fewer swindles the higher you stand");
        h.assertTrue(Contracts.hireStrength(2) == -1 && Contracts.hireStrength(3) == 0 && Contracts.hireStrength(6) == 1
                && Contracts.hireStrength(12) == ChaosMistTuning.DEAL_HIRE_STRENGTH_MAX_AMPLIFIER, "Hires grow stronger every 3 Sequences");
        h.assertTrue(!Contracts.hireResists(ChaosMistTuning.DEAL_HIRE_RESISTANCE_GAP - 1) && Contracts.hireResists(ChaosMistTuning.DEAL_HIRE_RESISTANCE_GAP),
                "...and resist at 5");
        h.assertTrue(LedgerLinks.gapFavours(0) == 0 && LedgerLinks.gapFavours(-4) == 0 && LedgerLinks.gapFavours(3) == 1
                && LedgerLinks.gapFavours(99) == ChaosMistTuning.DEAL_GAP_FAVOUR_MAX, "More favours from far above");
        h.succeed();
    }

    private static void decide(GameTestHelper h) {
        double per = 10, price = 20;
        Contracts.Standing level = Contracts.Standing.of(0), far = Contracts.Standing.of(5), under = Contracts.Standing.of(-2);
        // longer terms
        Contracts.Terms a = Contracts.decide(per, 3, price, false, true, true, FAIR, level);
        Contracts.Terms b = Contracts.decide(per, 3, price, false, true, true, FAIR, far);
        h.assertTrue(a.deal() && b.deal() && a.kind() == b.kind() && b.ticks() > a.ticks(), "The same deal runs longer from higher up");
        h.assertTrue(Contracts.decide(per, 3, price, false, true, true, FAIR, under).ticks() < a.ticks(), "...and shorter from below");
        // less resistance: half its price is scoffed at level, but taken from 5 above
        h.assertTrue(Contracts.decide(per, 1, price, false, true, true, FAIR, level).refusal() == Contracts.Refusal.TOO_LITTLE,
                "Level: half the price is too little");
        h.assertTrue(Contracts.decide(per, 1, price, false, true, true, new Contracts.Rolls(.3, 1, 1), far).deal(),
                "5 above: half the price may be taken");
        // swindles: caught when it is not above you
        Contracts.Terms c = Contracts.decide(per, 3, price, false, true, true, CROOKED, level);
        h.assertTrue(c.result() == Contracts.Result.CAUGHT && c.taken() == 0 && c.kind() == Contract.Kind.HIRE && c.deal(),
                "Level: a swindle is caught, nothing is taken, and it is hired for free");
        h.assertTrue(c.paid() >= c.price() - EPS && !c.hiddenCost(), "...as paid in full, with no hidden cost");
        h.assertTrue(Contracts.decide(per, 3, price, false, false, true, CROOKED, far).kind() == Contract.Kind.TRUCE,
                "One that cannot fight is bound to a truce");
        h.assertTrue(Contracts.decide(per, 3, price, false, true, true, CROOKED, under).result() == Contracts.Result.SWINDLED,
                "A mob above you still swindles");
        h.assertTrue(Contracts.decide(per, 3, price, false, true, true, CROOKED).result() == Contracts.Result.SWINDLED,
                "Without a standing (round 1) it works as before");
        h.succeed();
    }

    // =========================
    // On real mobs
    // =========================

    private static void price(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cmg-price");
        Zombie z = zombie(h, new BlockPos(1, 1, 2));
        h.assertTrue(Math.abs(Contracts.price(z, p) - Contracts.basePrice(z, p)) < EPS, "Level: the price as before");
        BeyonderMobs.make(z, "Hand Of Order", 5);
        h.assertTrue(Contracts.gap(p, z) == -5 && Contracts.price(z, p) > Contracts.basePrice(z, p) + EPS,
                "A Beyonder above you asks more than its price");
        h.succeed();
    }

    private static void caught(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cmg-caught");
        Zombie z = zombie(h, new BlockPos(1, 1, 2));
        float before = z.getHealth();
        ItemStack stack = emeraldsFor(p, Contracts.price(z, p), 1.6);
        int count = stack.getCount();
        Contracts.Offer o = Contracts.offer(p, z, stack, CROOKED);          // level gap: it cannot cheat
        h.assertTrue(o.terms().result() == Contracts.Result.CAUGHT && o.deal(), "Caught swindling");
        h.assertTrue(stack.getCount() == count, "You keep every emerald");
        h.assertTrue(z.isAlive() && z.getHealth() < before, "It is hurt, not killed");
        h.assertTrue(Guilt.stacks(z, p) >= Math.min(Guilt.maxStacks(), ChaosMistTuning.DEAL_CAUGHT_GUILT), "Marked guilty");
        h.assertTrue(Contracts.isBound(p, z) && o.contract().kind() == Contract.Kind.HIRE, "Bound to you for free, as a hire");
        h.assertTrue(Contracts.open(p).size() == 1, "The hurt was no breach: the deal stands");
        h.assertTrue(Favours.owed(p, z.getUUID()) >= ChaosMistTuning.DEAL_CAUGHT_FAVOURS, "It owes you a favour");
        h.assertTrue(GrayBar.get(p) > 0, "Gray for the deal");
        h.succeed();
    }

    private static void higherSwindles(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cmg-higher");
        Zombie z = zombie(h, new BlockPos(1, 1, 2));
        Contracts.Standing above = Contracts.Standing.of(-3);
        ItemStack stack = emeraldsFor(p, priceAt(z, p, above), 1.6);
        int count = stack.getCount();
        Contracts.Offer o = Contracts.offer(p, z, stack, CROOKED, above);
        h.assertTrue(o.terms().result() == Contracts.Result.SWINDLED && !o.deal(), "3 above you: it gets away with the swindle");
        h.assertTrue(stack.getCount() < count && !Contracts.isBound(p, z), "...takes the emeralds and gives nothing");
        h.succeed();
    }

    private static void hireStrength(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cmg-hire");
        Zombie z = zombie(h, new BlockPos(1, 1, 2));
        Contracts.Standing far = Contracts.Standing.of(6);
        Contracts.Offer o = Contracts.offer(p, z, emeraldsFor(p, priceAt(z, p, far), 3), FAIR, far);
        h.assertTrue(o.deal() && o.contract().kind() == Contract.Kind.HIRE, "Hired");
        h.assertTrue(z.hasEffect(MobEffects.STRENGTH) && z.getEffect(MobEffects.STRENGTH).getAmplifier() == Contracts.hireStrength(6),
                "6 above: it fights with Strength II");
        h.assertTrue(z.hasEffect(MobEffects.RESISTANCE), "...and Resistance");
        Zombie other = zombie(h, new BlockPos(0, 1, 2));
        Contracts.offer(p, other, emeraldsFor(p, Contracts.price(other, p), 3), FAIR);
        h.assertTrue(!other.hasEffect(MobEffects.STRENGTH), "A hire at a level gap gets nothing extra");
        h.succeed();
    }

    private static void ledger(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cmg-ledger");
        Zombie z = zombie(h, new BlockPos(1, 1, 2));
        Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.8), FAIR);
        List<GrayLedger.Line> lines = LedgerLinks.contractLines(p);
        h.assertTrue(lines.size() == 1 && lines.getFirst().detail().contains("level with it"), "The ledger shows where you stand");
        h.succeed();
    }
}
