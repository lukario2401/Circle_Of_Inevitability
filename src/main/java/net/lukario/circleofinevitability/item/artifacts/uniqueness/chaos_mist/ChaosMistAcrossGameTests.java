package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * The Mist Sphere's parts working together (part 10's broad tests): a deal's Gray at the dormant rate, a kept deal's
 * Gray, a bound mob no longer an enemy (so neither the Vortex nor sneak + R counts it), a swindler marked guilty and
 * open to the guilt bonus, a hidden cost filling the Wheel of Fortune's Hex, Accusation's Gray at the rate, a breach
 * costing health, Gray and peace, and the tuning's own sanity (the numbers fit each other). Each part has its own tests;
 * these check the seams. Run with -PonlyTests=chaos_mist*.
 */
public final class ChaosMistAcrossGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_across_deal_gray", () -> ChaosMistAcrossGameTests::dealGray);
        FUNCTIONS.register("chaos_mist_across_deal_gray_dormant", () -> ChaosMistAcrossGameTests::dealGrayDormant);
        FUNCTIONS.register("chaos_mist_across_kept_gray", () -> ChaosMistAcrossGameTests::keptGray);
        FUNCTIONS.register("chaos_mist_across_bound_no_enemy", () -> ChaosMistAcrossGameTests::boundNoEnemy);
        FUNCTIONS.register("chaos_mist_across_swindler_guilty", () -> ChaosMistAcrossGameTests::swindlerGuilty);
        FUNCTIONS.register("chaos_mist_across_hidden_cost_hex", () -> ChaosMistAcrossGameTests::hiddenCostHex);
        FUNCTIONS.register("chaos_mist_across_accusation_gray", () -> ChaosMistAcrossGameTests::accusationGray);
        FUNCTIONS.register("chaos_mist_across_breach", () -> ChaosMistAcrossGameTests::breach);
        FUNCTIONS.register("chaos_mist_across_tuning_sane", () -> ChaosMistAcrossGameTests::tuningSane);
        FUNCTIONS.register("chaos_mist_across_accused_broker_free", () -> ChaosMistAcrossGameTests::accusedBrokerFree);
        FUNCTIONS.register("chaos_mist_across_innocent_broker_pays", () -> ChaosMistAcrossGameTests::innocentBrokerPays);
        FUNCTIONS.register("chaos_mist_across_guilt_bounce_cap", () -> ChaosMistAcrossGameTests::guiltBounceCap);
    }
    private ChaosMistAcrossGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        GrayBar.set(p, 0);
        p.setHealth(p.getMaxHealth());
        return p;
    }

    /** A still zombie in front of the player (no AI, so it neither walks off nor hits back). */
    private static Zombie zombie(GameTestHelper h) {
        return zombie(h, new BlockPos(1, 1, 2));
    }

    private static Zombie zombie(GameTestHelper h, BlockPos at) {
        Zombie z = TestKit.dummy(h, EntityTypes.ZOMBIE, at, 20, 20);
        z.setNoAi(true);
        return z;
    }

    /** Diamonds: worth far over a zombie's price, so a fair offer is a sure deal. */
    private static ItemStack diamonds() {
        return new ItemStack(Items.DIAMOND, 16);
    }

    /** A fair deal (no swindle) between p and z. Fails the test if none was made. */
    private static Contract deal(GameTestHelper h, ServerPlayer p, Zombie z) {
        Contracts.Offer offer = Contracts.offer(p, z, diamonds(), Contracts.Rolls.FAIR);
        h.assertTrue(offer.deal(), "A fair offer of diamonds to a zombie is a deal, got " + offer.terms().result() + " " + offer.terms().refusal());
        return offer.contract();
    }

    // =========================
    // Gray from deals (parts 1 + 2)
    // =========================

    /** Held: a deal pays GRAY_PER_DEAL. */
    private static void dealGray(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-deal");
        deal(h, p, zombie(h));
        h.assertTrue(TestKit.near(GrayBar.get(p), ChaosMistTuning.GRAY_PER_DEAL), "A deal: " + ChaosMistTuning.GRAY_PER_DEAL + " Gray, got " + GrayBar.get(p));
        h.succeed();
    }

    /** Carried: a deal pays a quarter (the dormant rate), and the deal itself still holds in full. */
    private static void dealGrayDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, "cma-deal-dorm");
        Zombie z = zombie(h);
        deal(h, p, z);
        h.assertTrue(TestKit.near(GrayBar.get(p), ChaosMistTuning.GRAY_PER_DEAL * ChaosMistTuning.CARRIED_RATE),
                "Carried: a quarter of a deal's Gray, got " + GrayBar.get(p));
        h.assertTrue(Contracts.isBound(p, z), "The deal holds all the same");
        h.succeed();
    }

    /** A deal run to its term pays GRAY_PER_DEAL_KEPT on top. */
    private static void keptGray(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-kept");
        Zombie z = zombie(h);
        Contract c = deal(h, p, z);
        double before = GrayBar.get(p);
        Contracts.keep(p, c);
        h.assertTrue(TestKit.near(GrayBar.get(p) - before, ChaosMistTuning.GRAY_PER_DEAL_KEPT), "Kept: " + ChaosMistTuning.GRAY_PER_DEAL_KEPT + " Gray more, got " + (GrayBar.get(p) - before));
        h.assertTrue(!Contracts.isBound(p, z), "Kept to its term, the mob is free again");
        h.succeed();
    }

    // =========================
    // Contracts and the keys, the Vortex (parts 1 + 2 + 6)
    // =========================

    /** A mob you have a deal with is no enemy: sneak + R does not count it and the Vortex would not tie it in. */
    private static void boundNoEnemy(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-bound");
        Zombie z = zombie(h);
        h.assertTrue(ChaosMistKeys.enemies(p, ChaosMistTuning.VORTEX_SNEAK_RANGE).contains(z), "Before the deal the zombie is an enemy");
        deal(h, p, z);
        h.assertTrue(!ChaosMistKeys.enemies(p, ChaosMistTuning.VORTEX_SNEAK_RANGE).contains(z), "Under a deal it is not");
        h.assertTrue(!ChaosMistVortex.foes(p).contains(z), "And the Vortex leaves it out");
        h.succeed();
    }

    // =========================
    // Swindlers and the other parts (parts 2 + 4, Wheel of Fortune's Hex)
    // =========================

    /** A swindler who took everything is marked guilty toward you, so your hits on it gain the guilt bonus. */
    private static void swindlerGuilty(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-swindle");
        Zombie z = zombie(h);
        Contracts.Offer offer = Contracts.offer(p, z, diamonds(), new Contracts.Rolls(0, 0, 0), Contracts.Standing.UNKNOWN);
        h.assertTrue(offer.terms().result() == Contracts.Result.SWINDLED && !offer.deal(), "Rolled to swindle: no deal");
        h.assertTrue(!Contracts.isBound(p, z), "A swindler is bound to nothing");
        h.assertTrue(Guilt.stacks(z, p) >= Math.min(ChaosMistTuning.SWINDLE_GUILT, Guilt.maxStacks()), "Guilty toward you, got " + Guilt.stacks(z, p));
        h.assertTrue(Accusation.bonus(p, z) > 1f, "Your hits on it gain the guilt bonus, got x" + Accusation.bonus(p, z));
        h.succeed();
    }

    /** A deal with a hidden cost still holds, and fills the Wheel of Fortune's Hex. */
    private static void hiddenCostHex(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-hidden");
        FortuneBars.clear(p);
        Zombie z = zombie(h);
        Contracts.Offer offer = Contracts.offer(p, z, diamonds(), new Contracts.Rolls(0, 0, .99), Contracts.Standing.UNKNOWN);
        h.assertTrue(offer.deal() && offer.terms().hiddenCost(), "Rolled to a hidden cost: a deal all the same");
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.HEX) > 0, "The hidden cost filled Hex, got " + FortuneBars.get(p, FortuneBars.Bar.HEX));
        h.assertTrue(Contracts.isBound(p, z), "The deal holds");
        h.succeed();
    }

    // =========================
    // Accusation and the Gray bar (parts 1 + 4)
    // =========================

    /** An Accusation pays GRAY_PER_ACCUSATION held, a quarter carried. */
    private static void accusationGray(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.HAND, "cma-acc-h");
        ServerPlayer carried = bearer(h, Hold.INVENTORY, "cma-acc-c");
        h.assertTrue(Accusation.accuse(held, zombie(h)), "Held: the zombie is accused");
        h.assertTrue(Accusation.accuse(carried, zombie(h)), "Carried: accused too");
        h.assertTrue(TestKit.near(GrayBar.get(held), ChaosMistTuning.GRAY_PER_ACCUSATION * ChaosMistTuning.GUILT_PER_HIT),
                "Held: full Gray, got " + GrayBar.get(held));
        h.assertTrue(TestKit.near(GrayBar.get(carried), ChaosMistTuning.GRAY_PER_ACCUSATION * ChaosMistTuning.GUILT_PER_HIT * ChaosMistTuning.CARRIED_RATE),
                "Carried: a quarter, got " + GrayBar.get(carried));
        h.succeed();
    }

    // =========================
    // Breach (downside 1) and the Gray bar
    // =========================

    /** Breaking a deal: the deal ends, health and Gray are lost, Wither, and the mob will not deal again. */
    private static void breach(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-breach");
        Zombie z = zombie(h);
        deal(h, p, z);
        GrayBar.set(p, 50);
        float before = p.getHealth();
        h.assertTrue(Contracts.breach(p, z) != null, "There was a deal to break");
        h.assertTrue(!Contracts.isBound(p, z), "Broken: no deal any more");
        h.assertTrue(p.getHealth() < before, "The shadows of the deal hurt, health " + p.getHealth());
        h.assertTrue(p.hasEffect(MobEffects.WITHER) || ChaosMistTuning.BREACH_WITHER_SECONDS <= 0, "And Wither");
        h.assertTrue(TestKit.near(GrayBar.get(p), Math.max(0, 50 - ChaosMistTuning.BREACH_GRAY_LOSS)), "Gray lost, got " + GrayBar.get(p));
        Contracts.Offer again = Contracts.offer(p, z, diamonds(), Contracts.Rolls.FAIR);
        h.assertTrue(!again.deal() && again.terms().refusal() == Contracts.Refusal.BURNED, "It will not deal again: " + again.terms().refusal());
        h.succeed();
    }

    // =========================
    // The numbers fit each other (the balance pass's own checks)
    // =========================

    private static void tuningSane(GameTestHelper h) {
        double perKept = ChaosMistTuning.GRAY_PER_DEAL + ChaosMistTuning.GRAY_PER_DEAL_KEPT;
        int dealsToVortex = (int) Math.ceil(ChaosMistTuning.VORTEX_COST / perKept);
        h.assertTrue(ChaosMistTuning.VORTEX_COST <= ChaosMistTuning.GRAY_MAX, "The Vortex's cost fits in the bar");
        h.assertTrue(dealsToVortex >= 5 && dealsToVortex <= 12, "Five to twelve kept deals weave the Vortex, got " + dealsToVortex);
        h.assertTrue(ChaosMistTuning.GRAY_PER_DEAL_KEPT > ChaosMistTuning.GRAY_PER_DEAL, "Keeping a deal pays more than making it");
        h.assertTrue(ChaosMistTuning.BREACH_GRAY_LOSS >= perKept, "Breaking a deal costs at least what keeping it would pay");
        h.assertTrue(ChaosMistTuning.CARRIED_RATE < ChaosMistTuning.CARRIED_POWER, "Carried, the bar fills slower than its powers weaken");
        // the Hungry Mist never empties a full stomach with one use
        double vortexFood = ChaosMistTuning.VORTEX_ENTRY_FOOD + ChaosMistTuning.VORTEX_FOOD_PER_SECOND * ChaosMistTuning.VORTEX_SECONDS;
        h.assertTrue(vortexFood < 20, "One full Vortex (no blinks) eats less than a full food bar, got " + vortexFood);
        h.assertTrue(vortexFood >= 6, "But it is felt: at least three drumsticks, got " + vortexFood);
        h.assertTrue(ChaosMistTuning.MIST_ENTRY_FOOD + 3 * ChaosMistTuning.MIST_FOOD_PER_SECOND <= 8, "One 3 s mist form eats at most four drumsticks");
        h.assertTrue(ChaosMistTuning.STARVED_HEALTH_FLOOR > 0, "Starving never kills by itself");
        h.assertTrue(ChaosMistTuning.SWINDLE_CHANCE > 0 && ChaosMistTuning.SWINDLE_CHANCE < .5, "Swindlers are the exception, not the rule");
        h.assertTrue(ChaosMistTuning.BROKER_COST > ChaosMistTuning.GRAY_PER_BROKERED, "Paid brokering costs more Gray than it gives back");
        h.assertTrue(ChaosMistTuning.BROKER_COST < ChaosMistTuning.VORTEX_COST, "Brokering is cheaper than the Vortex");
        h.assertTrue(1 - ChaosMistTuning.PROTECTION_BOUNCE_MAX >= 1 / 3.0, "An ordinary blow always lands at least a third on you");
        h.assertTrue(ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS > ChaosMistTuning.WHITE_MIST_SECONDS * 10, "White Mist waits far longer than it lasts");
        h.succeed();
    }

    // =========================
    // Accusation and brokering, guilt and the protection (parts 3 + 4 + 8)
    // =========================

    private static void endConflicts(GameTestHelper h, ServerPlayer p) {
        h.addCleanup(ok -> {
            for (BrokeredConflicts.Conflict c : BrokeredConflicts.active(p)) BrokeredConflicts.cancel(p, c.id());
        });
    }

    /** Two mobs that hit you are both guilty, so brokering them costs nothing (with an empty bar). */
    private static void accusedBrokerFree(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-brk-free");
        endConflicts(h, p);
        Zombie a = zombie(h, new BlockPos(0, 1, 2)), b = zombie(h, new BlockPos(2, 1, 2));
        h.assertTrue(Accusation.accuse(p, a) && Accusation.accuse(p, b), "Both accused");
        GrayBar.set(p, 0);
        h.assertTrue(BrokeredConflicts.isFree(p, a, b), "Two guilty ones deal for free");
        BrokeredConflicts.Conflict c = BrokeredConflicts.broker(p, a, b);
        h.assertTrue(c != null, "Brokered with no Gray at all");
        h.assertTrue(GrayBar.get(p) == 0, "Nothing spent, got " + GrayBar.get(p));
        h.succeed();
    }

    /** One innocent in the deal: it costs BROKER_COST, and refuses on a bar too low for it. */
    private static void innocentBrokerPays(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-brk-pay");
        endConflicts(h, p);
        Zombie a = zombie(h, new BlockPos(0, 1, 2)), b = zombie(h, new BlockPos(2, 1, 2));
        Accusation.accuse(p, a);
        h.assertTrue(!BrokeredConflicts.isFree(p, a, b), "One innocent: not free");
        h.assertTrue(TestKit.near(BrokeredConflicts.price(a, b), ChaosMistTuning.BROKER_COST), "It costs " + ChaosMistTuning.BROKER_COST);
        GrayBar.set(p, ChaosMistTuning.BROKER_COST - 1);
        h.assertTrue(BrokeredConflicts.broker(p, a, b) == null, "Refused one Gray short");
        GrayBar.set(p, ChaosMistTuning.BROKER_COST + 5);
        h.assertTrue(BrokeredConflicts.broker(p, a, b) != null, "Brokered with enough Gray");
        h.assertTrue(TestKit.near(GrayBar.get(p), 5), "It took " + ChaosMistTuning.BROKER_COST + ", got " + GrayBar.get(p));
        h.succeed();
    }

    /** However guilty an ordinary foe is, the bounce stops at PROTECTION_BOUNCE_MAX: you always take the rest. */
    private static void guiltBounceCap(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cma-bounce");
        Zombie z = zombie(h);
        float clean = ChaosMistProtection.bounceShare(p, z);
        h.assertTrue(TestKit.near(clean, ChaosMistTuning.PROTECTION_BOUNCE_SHARE, 1.0E-4), "No guilt: the plan's half, got " + clean);
        Guilt.mark(z, p, Guilt.maxStacks());
        float guilty = ChaosMistProtection.bounceShare(p, z);
        h.assertTrue(guilty > clean, "Guilt bounces more, got " + guilty);
        h.assertTrue(guilty <= ChaosMistTuning.PROTECTION_BOUNCE_MAX + 1.0E-4f, "Never past the top, got " + guilty);
        h.assertTrue(1 - guilty >= 1 - ChaosMistTuning.PROTECTION_BOUNCE_MAX - 1.0E-4f, "You keep at least " + (1 - ChaosMistTuning.PROTECTION_BOUNCE_MAX));
        h.succeed();
    }
}
