package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolition;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Real-server checks for the Mist Sphere's core (part 1): registration and drops, awake / dormant, the Gray bar
 * (rate, clamp, spend, listeners, idle drain, saving), R routing (tap, double tap, sneak + R, the chooser), the HUD's
 * decisions and the joined wiring. Run with -PonlyTests=chaos_mist (every part's chaos_mist_* tests).
 */
public final class ChaosMistGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_registered", () -> ChaosMistGameTests::registered);
        FUNCTIONS.register("chaos_mist_drops", () -> ChaosMistGameTests::drops);
        FUNCTIONS.register("chaos_mist_awake", () -> ChaosMistGameTests::awake);
        FUNCTIONS.register("chaos_mist_gray_rate", () -> ChaosMistGameTests::grayRate);
        FUNCTIONS.register("chaos_mist_gray_spend", () -> ChaosMistGameTests::graySpend);
        FUNCTIONS.register("chaos_mist_gray_listeners", () -> ChaosMistGameTests::grayListeners);
        FUNCTIONS.register("chaos_mist_gray_idle_drain", () -> ChaosMistGameTests::grayIdleDrain);
        FUNCTIONS.register("chaos_mist_gray_saved", () -> ChaosMistGameTests::graySaved);
        FUNCTIONS.register("chaos_mist_keys_tap", () -> ChaosMistGameTests::keysTap);
        FUNCTIONS.register("chaos_mist_keys_double_tap", () -> ChaosMistGameTests::keysDoubleTap);
        FUNCTIONS.register("chaos_mist_keys_sneak", () -> ChaosMistGameTests::keysSneak);
        FUNCTIONS.register("chaos_mist_hud_model", () -> ChaosMistGameTests::hudModel);
        FUNCTIONS.register("chaos_mist_joined", () -> ChaosMistGameTests::joined);
    }
    private ChaosMistGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;
    private static final double EPS = 1e-6;

    /** A test player holding the sphere as 'hold', Gray at 0. Names stay within 16 characters. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        GrayBar.set(p, 0);
        return p;
    }

    /** Faces the player due south (+Z), level: what R aims at is the mob straight ahead. */
    private static void faceSouth(ServerPlayer p) {
        p.setYRot(0);
        p.setYHeadRot(0);
        p.setXRot(0);
    }

    /** Puts every R hook back as it was after the test (other tests and the real game use them). */
    private static void keepHooks(GameTestHelper h) {
        var offer = ChaosMistKeys.Hooks.underTheTable;
        var inVortex = ChaosMistKeys.Hooks.inVortex;
        var blink = ChaosMistKeys.Hooks.blink;
        var broker = ChaosMistKeys.Hooks.broker;
        var brokerNothing = ChaosMistKeys.Hooks.brokerNothing;
        var vortex = ChaosMistKeys.Hooks.vortex;
        var ledger = ChaosMistKeys.Hooks.openLedger;
        h.addCleanup(ok -> {
            ChaosMistKeys.Hooks.underTheTable = offer;
            ChaosMistKeys.Hooks.inVortex = inVortex;
            ChaosMistKeys.Hooks.blink = blink;
            ChaosMistKeys.Hooks.broker = broker;
            ChaosMistKeys.Hooks.brokerNothing = brokerNothing;
            ChaosMistKeys.Hooks.vortex = vortex;
            ChaosMistKeys.Hooks.openLedger = ledger;
        });
    }

    // =========================
    // The item
    // =========================

    /** The item, its shape as a Uniqueness and the core boon first. */
    private static void registered(GameTestHelper h) {
        h.assertTrue(U.is(new ItemStack(ModItems.CHAOS_MIST.get())), "ModItems.CHAOS_MIST is the sphere");
        h.assertTrue(ChaosMist.ID.equals(U.id()), "Its id is 'chaos_mist'");
        h.assertTrue(U.hasNoMeter(), "No meter: the Gray bar is its meter");
        h.assertTrue(U.answersKeyFromInventory(), "R reaches it from anywhere on you");
        h.assertTrue(U.keyOnly(), "A plain right-click does nothing: only R");
        h.assertTrue(U.ownPowers().size() == 1 && U.ownPowers().getFirst() == ChaosMist.BROKER, "One power on R");
        h.assertTrue(U.picker() != null, "Sneak + R has its own action (Vortex or Ledger)");
        h.assertTrue(U.chooserList() != null, "The chooser opens the Ledger, never the Vortex");
        h.assertTrue(!U.boons().isEmpty() && U.boons().getFirst() == ChaosMist.CORE, "ChaosMistCore is its first boon");
        h.assertTrue(U.tooltip() != null, "It has its tooltip");
        h.assertTrue(!U.isPassive(), "It answers R (not passive)");
        h.succeed();
    }

    /** Prince Of Abolition and Hand Of Order bosses drop it beside their own Uniqueness; the own list keeps all ten. */
    private static void drops(GameTestHelper h) {
        h.assertTrue(BeyonderMobRules.UNIQUENESSES.size() >= 10, "The own list still has every Pathway's Uniqueness");
        var black = BeyonderMobRules.UNIQUENESSES.get(PrinceOfAbolition.PATHWAY);
        h.assertTrue(black != null && black.get() == ModItems.BLACK_EMPEROR.get(), "Prince Of Abolition still drops the Black Emperor");
        var justiciar = BeyonderMobRules.UNIQUENESSES.get(HandOfOrder.PATHWAY);
        h.assertTrue(justiciar != null && justiciar.get() == ModItems.JUSTICIAR.get(), "Hand Of Order still drops the Justiciar");
        h.assertTrue(BeyonderMobRules.borrowedUniquenessesOf(PrinceOfAbolition.PATHWAY).contains(ModItems.CHAOS_MIST.get()),
                "Prince Of Abolition bosses may drop the Mist Sphere too");
        h.assertTrue(BeyonderMobRules.borrowedUniquenessesOf(HandOfOrder.PATHWAY).contains(ModItems.CHAOS_MIST.get()),
                "Hand Of Order bosses may drop the Mist Sphere too");
        h.assertTrue(BeyonderMobRules.borrowedUniquenessesOf("Conqueror").isEmpty(), "Other Pathways do not");
        h.assertTrue(BeyonderMobRules.borrowedDropChance(0) > 0 && BeyonderMobRules.borrowedDropChance(1) > 0,
                "Sequence 0 and 1 bosses roll for it");
        h.assertTrue(BeyonderMobRules.borrowedDropChance(2) == 0 && BeyonderMobRules.borrowedDropChance(-1) == 0,
                "Weaker Beyonders never drop it");
        h.assertTrue(BeyonderMobRules.borrowedDropChance(0) <= BeyonderMobRules.uniquenessDropChance(0),
                "Never likelier than the boss's own Uniqueness");
        h.succeed();
    }

    /** Either hand wakes it; the inventory leaves it dormant; without it, nothing. */
    private static void awake(GameTestHelper h) {
        ServerPlayer main = bearer(h, Hold.HAND, "cm-main");
        h.assertTrue(ChaosMist.awake(main) && ChaosMist.power(main) == 1f && ChaosMist.rate(main) == 1f,
                "Main hand: awake, full power and rate");
        h.assertTrue(ChaosMist.otherHand(main) == InteractionHand.OFF_HAND, "Main hand sphere: offers from the off hand");
        ServerPlayer off = bearer(h, Hold.OFF_HAND, "cm-off");
        h.assertTrue(ChaosMist.awake(off) && ChaosMist.hand(off) == InteractionHand.OFF_HAND, "Off hand: awake too");
        h.assertTrue(ChaosMist.otherHand(off) == InteractionHand.MAIN_HAND, "Off hand sphere: offers from the main hand");
        ServerPlayer bag = bearer(h, Hold.INVENTORY, "cm-bag");
        h.assertTrue(!ChaosMist.awake(bag) && ChaosMist.carries(bag) && ChaosMist.onPlayer(bag), "Inventory: carried, dormant");
        h.assertTrue(ChaosMist.power(bag) == .5f && ChaosMist.rate(bag) == .25f, "Dormant: half power, quarter rate");
        h.assertTrue(U.potency(bag) == .5f, "The Uniqueness's potency follows power");
        ServerPlayer none = bearer(h, Hold.NONE, "cm-none");
        h.assertTrue(ChaosMist.power(none) == 0f && ChaosMist.rate(none) == 0f && !ChaosMist.carries(none), "No sphere: nothing");
        main.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.EMERALD, 3));
        h.assertTrue(ChaosMist.offered(main).is(Items.EMERALD), "offered: the stack in the other hand");
        h.assertTrue(ChaosMist.offered(off).isEmpty(), "Nothing in the other hand: nothing offered");
        h.succeed();
    }

    // =========================
    // The Gray bar
    // =========================

    /** Held a gain goes in whole, carried a quarter, without the sphere nothing; it never passes the top. */
    private static void grayRate(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.HAND, "cm-g-held");
        h.assertTrue(Math.abs(GrayBar.add(held, 8) - 8) < EPS && Math.abs(GrayBar.get(held) - 8) < EPS, "Held: all 8");
        ServerPlayer bag = bearer(h, Hold.INVENTORY, "cm-g-bag");
        GrayBar.add(bag, 8);
        h.assertTrue(Math.abs(GrayBar.get(bag) - 2) < EPS, "Carried: a quarter (2)");
        ServerPlayer none = bearer(h, Hold.NONE, "cm-g-none");
        h.assertTrue(GrayBar.add(none, 8) == 0 && GrayBar.get(none) == 0, "Without the sphere: nothing");
        h.assertTrue(GrayBar.add(held, -5) == 0 && Math.abs(GrayBar.get(held) - 8) < EPS, "add never takes away");
        GrayBar.add(held, 500);
        h.assertTrue(GrayBar.get(held) == GrayBar.max() && GrayBar.full(held), "Clamped at the top, and full");
        GrayBar.addExact(none, 3);
        h.assertTrue(Math.abs(GrayBar.get(none) - 3) < EPS, "addExact ignores the rate");
        h.assertTrue(GrayBar.clamp(-4) == 0 && GrayBar.clamp(1e9) == GrayBar.max(), "clamp: 0 to the top");
        h.succeed();
    }

    /** spend takes what there is; trySpend all or nothing; set clamps. */
    private static void graySpend(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-g-spend");
        GrayBar.set(p, 20);
        h.assertTrue(Math.abs(GrayBar.spend(p, 15) - 15) < EPS && Math.abs(GrayBar.get(p) - 5) < EPS, "spend 15 of 20");
        h.assertTrue(Math.abs(GrayBar.spend(p, 15) - 5) < EPS && GrayBar.get(p) == 0, "spend more than there is: takes 5");
        GrayBar.set(p, 99);
        h.assertTrue(!GrayBar.trySpend(p, 100) && Math.abs(GrayBar.get(p) - 99) < EPS, "trySpend 100 of 99: nothing taken");
        GrayBar.set(p, 100);
        h.assertTrue(GrayBar.trySpend(p, 100) && GrayBar.get(p) == 0, "trySpend 100 of 100: all taken");
        GrayBar.set(p, -10);
        h.assertTrue(GrayBar.get(p) == 0, "set clamps below 0");
        h.assertTrue(Math.abs(GrayBar.fraction(p)) < EPS && !GrayBar.has(p, 1), "fraction and has read it");
        h.succeed();
    }

    /** Listeners hear every change, already clamped; onReach fires once when the top is reached. */
    private static void grayListeners(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-g-listen");
        List<double[]> seen = new ArrayList<>();
        AtomicInteger topped = new AtomicInteger();
        GrayBar.addListener((player, before, after) -> {
            if (player == p) seen.add(new double[]{before, after});
        });
        GrayBar.onReach(GrayBar.max(), player -> {
            if (player == p) topped.incrementAndGet();
        });
        GrayBar.add(p, 30);
        GrayBar.add(p, 200);
        GrayBar.add(p, 5);                                           // already full: no change, no call
        h.assertTrue(seen.size() == 2, "Two real changes heard, not three (got " + seen.size() + ")");
        h.assertTrue(seen.get(1)[0] == 30 && seen.get(1)[1] == GrayBar.max(), "The second change is 30 to the top");
        h.assertTrue(topped.get() == 1, "onReach(top) fired once");
        h.assertTrue(GrayBar.crossed(99, 100, 100) && !GrayBar.crossed(100, 100, 100), "crossed: only on the way up");
        h.succeed();
    }

    /** Idle 30 s: 1 Gray every 30 s; a gain resets the clock; an empty bar stays empty. */
    private static void grayIdleDrain(GameTestHelper h) {
        long idle = ChaosMistTuning.GRAY_IDLE_AFTER_SECONDS * 20L, every = ChaosMistTuning.GRAY_DRAIN_EVERY_SECONDS * 20L;
        h.assertTrue(GrayBar.drainDue(50, idle - 1, Long.MAX_VALUE) == 0, "Not idle long enough: no drain");
        h.assertTrue(GrayBar.drainDue(50, idle, Long.MAX_VALUE) == ChaosMistTuning.GRAY_DRAIN_AMOUNT, "Idle: drains");
        h.assertTrue(GrayBar.drainDue(50, idle * 5, every - 1) == 0, "Drained a moment ago: waits");
        h.assertTrue(GrayBar.drainDue(0, idle * 5, Long.MAX_VALUE) == 0, "Empty: nothing to drain");
        h.assertTrue(GrayBar.drainDue(.3, idle, Long.MAX_VALUE) == .3, "Never below 0");

        ServerPlayer p = bearer(h, Hold.HAND, "cm-g-idle");
        GrayBar.add(p, 10);
        GrayBar.idleCheck(p);
        h.assertTrue(Math.abs(GrayBar.get(p) - 10) < EPS, "Just gained: no drain");
        long now = p.level().getGameTime();
        SealedArtifactItem.state(p, ChaosMist.ID).putLong(GrayBar.LAST_GAIN, now - idle - 1);
        GrayBar.idleCheck(p);
        h.assertTrue(Math.abs(GrayBar.get(p) - (10 - ChaosMistTuning.GRAY_DRAIN_AMOUNT)) < EPS, "Idle: one drain step");
        GrayBar.idleCheck(p);
        h.assertTrue(Math.abs(GrayBar.get(p) - (10 - ChaosMistTuning.GRAY_DRAIN_AMOUNT)) < EPS, "And not again at once");
        GrayBar.add(p, 1);
        h.assertTrue(GrayBar.idleTicks(p) == 0, "A gain resets the idle clock");
        h.succeed();
    }

    /** The bar lives in the persisted data (kept through death and relog). */
    private static void graySaved(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-g-saved");
        GrayBar.set(p, 42);
        var persisted = p.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        var state = persisted.getCompoundOrEmpty("circle_of_inevitability_artifact_" + ChaosMist.ID);
        h.assertTrue(Math.abs(state.getDoubleOr(GrayBar.GRAY, 0d) - 42) < EPS, "Saved under the persisted tag");
        h.succeed();
    }

    // =========================
    // R
    // =========================

    /** Tap R: Under the Table on the mob ahead with the off-hand item; inside the Vortex, the blink instead. */
    private static void keysTap(GameTestHelper h) {
        keepHooks(h);
        ServerPlayer p = bearer(h, Hold.HAND, "cm-k-tap");
        faceSouth(p);
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        AtomicReference<LivingEntity> offeredTo = new AtomicReference<>();
        AtomicReference<ItemStack> offered = new AtomicReference<>(ItemStack.EMPTY);
        AtomicInteger blinks = new AtomicInteger();
        ChaosMistKeys.Hooks.underTheTable = (player, mob, stack) -> {
            offeredTo.set(mob);
            offered.set(stack);
            return true;
        };
        ChaosMistKeys.Hooks.blink = player -> blinks.incrementAndGet() > 0;
        ChaosMistKeys.Hooks.inVortex = player -> false;

        h.assertTrue(!ChaosMistKeys.tap(p) && offeredTo.get() == null, "Nothing in the other hand: no offer");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 2));
        h.assertTrue(ChaosMistKeys.tap(p), "With a diamond in the off hand: an offer");
        h.assertTrue(offeredTo.get() == zombie && offered.get().is(Items.DIAMOND), "Offered the diamond to the zombie ahead");

        ChaosMistKeys.Hooks.inVortex = player -> true;
        offeredTo.set(null);
        h.assertTrue(ChaosMistKeys.tap(p) && blinks.get() == 1 && offeredTo.get() == null, "Inside the Vortex: a blink, no offer");

        ChaosMistKeys.Hooks.inVortex = player -> false;
        p.setYRot(180);                                              // facing away: nothing to aim at
        p.setYHeadRot(180);
        h.assertTrue(!ChaosMistKeys.tap(p) && offeredTo.get() == null, "Looking at nothing: no offer");

        ServerPlayer none = bearer(h, Hold.NONE, "cm-k-none");
        faceSouth(none);
        none.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND));
        h.assertTrue(!ChaosMistKeys.tap(none), "Without the sphere R does nothing");
        h.succeed();
    }

    /** Double-tap R: brokering on the mob ahead; on nothing, brokerNothing. */
    private static void keysDoubleTap(GameTestHelper h) {
        keepHooks(h);
        ServerPlayer p = bearer(h, Hold.INVENTORY, "cm-k-double");
        faceSouth(p);
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        AtomicReference<LivingEntity> brokered = new AtomicReference<>();
        AtomicInteger nothing = new AtomicInteger();
        ChaosMistKeys.Hooks.broker = (player, mob) -> {
            brokered.set(mob);
            return true;
        };
        ChaosMistKeys.Hooks.brokerNothing = player -> nothing.incrementAndGet() < 0;
        h.assertTrue(ChaosMistKeys.doubleTap(p) && brokered.get() == zombie, "Dormant, a double tap still brokers the mob ahead");
        zombie.discard();
        h.assertTrue(!ChaosMistKeys.doubleTap(p) && nothing.get() == 1, "On nothing: brokerNothing is asked");
        h.succeed();
    }

    /** Sneak + R: the Vortex with an enemy near, the Ledger without; the chooser always opens the Ledger. */
    private static void keysSneak(GameTestHelper h) {
        keepHooks(h);
        ServerPlayer p = bearer(h, Hold.HAND, "cm-k-sneak");
        AtomicInteger vortex = new AtomicInteger(), ledger = new AtomicInteger();
        ChaosMistKeys.Hooks.vortex = player -> vortex.incrementAndGet() > 0;
        ChaosMistKeys.Hooks.openLedger = player -> ledger.incrementAndGet();

        ChaosMistKeys.sneakR(p, ItemStack.EMPTY);
        h.assertTrue(vortex.get() == 0 && ledger.get() == 1, "No enemy near: the Ledger");
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        h.assertTrue(ChaosMistKeys.enemyNear(p) && ChaosMistKeys.enemies(p, 24).contains(zombie), "The zombie is an enemy near");
        ChaosMistKeys.sneakR(p, ItemStack.EMPTY);
        h.assertTrue(vortex.get() == 1 && ledger.get() == 1, "An enemy near: the Vortex");
        ChaosMistKeys.fromChooser(p, ItemStack.EMPTY);
        h.assertTrue(vortex.get() == 1 && ledger.get() == 2, "From the chooser: the Ledger, even with an enemy near");

        ServerPlayer bare = bearer(h, Hold.NONE, "cm-k-bare");
        ChaosMistKeys.sneakR(bare, ItemStack.EMPTY);
        h.assertTrue(vortex.get() == 1 && ledger.get() == 2, "Without the sphere sneak + R does nothing");
        h.succeed();
    }

    // =========================
    // HUD and wiring
    // =========================

    /** The HUD's decisions: shown only with the sphere, dim when carried, fill, marks and flashes. */
    private static void hudModel(GameTestHelper h) {
        h.assertTrue(GrayHudModel.mode(true, true) == GrayHudModel.Mode.FULL, "Held: bright");
        h.assertTrue(GrayHudModel.mode(false, true) == GrayHudModel.Mode.DIM, "Carried: dim");
        h.assertTrue(GrayHudModel.mode(false, false) == GrayHudModel.Mode.HIDDEN, "Without: hidden");
        h.assertTrue(GrayHudModel.fill(0, 80) == 0 && GrayHudModel.fill(.1, 80) == 1, "Empty: no fill; a crumb: a sliver");
        h.assertTrue(GrayHudModel.fill(50, 80) == 40 && GrayHudModel.fill(500, 80) == 80, "Half: half; over: full");
        h.assertTrue(GrayHudModel.crossed(95, 100) == ChaosMistTuning.GRAY_MAX, "Reaching the top is a mark");
        h.assertTrue(GrayHudModel.crossed(10, 20) == 15, "Passing 15 is a mark");
        h.assertTrue(GrayHudModel.crossed(20, 10) == -1, "Going down is no mark");
        h.assertTrue(GrayHudModel.spent(100, 0) && !GrayHudModel.spent(10, 9), "A big drop is spent, a drain step is not");
        h.assertTrue("Vortex ready".equals(GrayHudModel.flashText(ChaosMistTuning.GRAY_MAX, false)), "The top says Vortex ready");
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hud");
        h.assertTrue(GrayHudModel.mode(p) == GrayHudModel.Mode.FULL && GrayHudModel.liftAboveWheel(p) == 0,
                "Held, no die: bright, at the bottom");
        h.succeed();
    }

    /** The wiring ran when the item loaded. */
    private static void joined(GameTestHelper h) {
        h.assertTrue(ChaosMistWiring.connected(), "ChaosMistWiring.connect() ran");
        h.assertTrue(ChaosMistKeys.Hooks.underTheTable != null && ChaosMistKeys.Hooks.vortex != null
                && ChaosMistKeys.Hooks.openLedger != null && ChaosMistKeys.Hooks.broker != null, "Every R hook is set");
        h.succeed();
    }
}
