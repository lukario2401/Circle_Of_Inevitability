package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Real-server checks for the Mist Sphere's downside 4 (the Hungry Mist, part 10): mist form and the Vortex eat hunger
 * fast, an entry price then a price a second, blinks, the dormant half, an empty stomach paid in health (never below the
 * floor), creative spared. Mist form and the Vortex are faked through ChaosMistHunger.Hooks for one player, so these
 * run before parts 5 and 6 are joined. Run with -PonlyTests=chaos_mist*.
 */
public final class ChaosMistDownsideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_hunger_attached", () -> ChaosMistDownsideGameTests::attached);
        FUNCTIONS.register("chaos_mist_hunger_mist_entry", () -> ChaosMistDownsideGameTests::mistEntry);
        FUNCTIONS.register("chaos_mist_hunger_mist_ends", () -> ChaosMistDownsideGameTests::mistEnds);
        FUNCTIONS.register("chaos_mist_hunger_vortex", () -> ChaosMistDownsideGameTests::vortex);
        FUNCTIONS.register("chaos_mist_hunger_vortex_blink", () -> ChaosMistDownsideGameTests::vortexBlink);
        FUNCTIONS.register("chaos_mist_hunger_both", () -> ChaosMistDownsideGameTests::both);
        FUNCTIONS.register("chaos_mist_hunger_dormant", () -> ChaosMistDownsideGameTests::dormant);
        FUNCTIONS.register("chaos_mist_hunger_saturation_first", () -> ChaosMistDownsideGameTests::saturationFirst);
        FUNCTIONS.register("chaos_mist_hunger_starving", () -> ChaosMistDownsideGameTests::starving);
        FUNCTIONS.register("chaos_mist_hunger_starving_floor", () -> ChaosMistDownsideGameTests::starvingFloor);
        FUNCTIONS.register("chaos_mist_hunger_starved_damage_rule", () -> ChaosMistDownsideGameTests::starvedDamageRule);
        FUNCTIONS.register("chaos_mist_hunger_spares_creative", () -> ChaosMistDownsideGameTests::sparesCreative);
        FUNCTIONS.register("chaos_mist_hunger_needs_sphere", () -> ChaosMistDownsideGameTests::needsSphere);
        FUNCTIONS.register("chaos_mist_hunger_idle_free", () -> ChaosMistDownsideGameTests::idleFree);
        FUNCTIONS.register("chaos_mist_hunger_real_tick", () -> ChaosMistDownsideGameTests::realTick);
        FUNCTIONS.register("chaos_mist_hunger_real_white_mist", () -> ChaosMistDownsideGameTests::realWhiteMist);
    }
    private ChaosMistDownsideGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;

    /** A test player (16 characters at most) with the sphere as 'hold', full food, no saturation, full health. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(0);
        p.setHealth(p.getMaxHealth());
        return p;
    }

    private static boolean peaceful(GameTestHelper h) {
        return h.getLevel().getDifficulty() == Difficulty.PEACEFUL;
    }

    /** The food bar after 'points' were taken from 'start' with no saturation (whole points now, the fraction later). */
    private static int foodAfter(GameTestHelper h, int start, double points) {
        if (peaceful(h)) return start;
        return Math.max(0, start - (int) Math.floor(points + 1.0E-6));
    }

    private static HungryMistDrawback hunger() {
        return UniquenessTestKit.drawback(U, HungryMistDrawback.class);
    }

    /** Runs 'body' with mist form (mist) and / or the Vortex (vortex) faked on for 'p' alone, then puts the hooks back. */
    private static void faked(ServerPlayer p, boolean mist, boolean vortex, Runnable body) {
        Predicate<ServerPlayer> oldMist = ChaosMistHunger.Hooks.inMist, oldVortex = ChaosMistHunger.Hooks.inVortex;
        try {
            if (mist) ChaosMistHunger.Hooks.inMist = q -> q == p || oldMist.test(q);
            if (vortex) ChaosMistHunger.Hooks.inVortex = q -> q == p || oldVortex.test(q);
            body.run();
        } finally {
            ChaosMistHunger.Hooks.inMist = oldMist;
            ChaosMistHunger.Hooks.inVortex = oldVortex;
        }
    }

    private static void seconds(Wielder w, int n) {
        for (int i = 0; i < n; i++) hunger().second(w);
    }

    // =========================
    // Tests
    // =========================

    /** Downside 4 is on the sphere, with a tooltip line. */
    private static void attached(GameTestHelper h) {
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof DealsBindDrawback), "Downside 1 (Deals Bind You Too) is listed");
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof SwindlersDrawback), "Downside 2 (Swindlers) is listed");
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof CritFizzle), "Downside 3 (crit fizzle) is on the sphere");
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof HungryMistDrawback), "Downside 4 (Hungry Mist) is on the sphere");
        for (UniquenessDrawback d : U.drawbacks())
            h.assertTrue(d.describe() != null && !d.describe().getString().isBlank(), "Every downside has a tooltip line");
        h.succeed();
    }

    /** The first second of mist form costs the entry plus a second's worth; the next only the second's worth. */
    private static void mistEntry(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-mist");
        Wielder w = UniquenessTestKit.wielder(p, U);
        faked(p, true, false, () -> {
            seconds(w, 1);
            double first = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND;
            int want = foodAfter(h, 20, first);
            h.assertTrue(p.getFoodData().getFoodLevel() == want, "First second of mist: " + first + " points -> " + want + ", got " + p.getFoodData().getFoodLevel());
            seconds(w, 1);
            int next = foodAfter(h, want, ChaosMistTuning.MIST_FOOD_PER_SECOND);
            h.assertTrue(p.getFoodData().getFoodLevel() == next, "Second second: only " + ChaosMistTuning.MIST_FOOD_PER_SECOND + " more -> " + next + ", got " + p.getFoodData().getFoodLevel());
        });
        h.succeed();
    }

    /** Out of mist it stops; turning to mist again charges the entry again. */
    private static void mistEnds(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-ends");
        Wielder w = UniquenessTestKit.wielder(p, U);
        faked(p, true, false, () -> seconds(w, 1));
        int after = p.getFoodData().getFoodLevel();
        seconds(w, 5);
        h.assertTrue(p.getFoodData().getFoodLevel() == after, "Out of mist nothing more is taken");
        faked(p, true, false, () -> seconds(w, 1));
        double again = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND;
        h.assertTrue(p.getFoodData().getFoodLevel() == foodAfter(h, after, again), "A new mist form pays its entry again");
        h.succeed();
    }

    /** The Vortex: its entry plus its price a second, then the price a second for as long as it lasts. */
    private static void vortex(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-vortex");
        Wielder w = UniquenessTestKit.wielder(p, U);
        faked(p, false, true, () -> {
            seconds(w, 1);
            double first = ChaosMistTuning.VORTEX_ENTRY_FOOD + ChaosMistTuning.VORTEX_FOOD_PER_SECOND;
            h.assertTrue(p.getFoodData().getFoodLevel() == foodAfter(h, 20, first), "Woven: " + first + " points, got food " + p.getFoodData().getFoodLevel());
            // the per-second fractions go in as exhaustion; only whole points show at once, so check the sum asked instead
            double asked = 0;
            for (int i = 0; i < 9; i++) asked += ChaosMistHunger.second(w);
            h.assertTrue(TestKit.near(asked, 9 * ChaosMistTuning.VORTEX_FOOD_PER_SECOND), "Nine more seconds ask 9 x " + ChaosMistTuning.VORTEX_FOOD_PER_SECOND + ", got " + asked);
        });
        h.succeed();
    }

    /** Each blink inside the Vortex costs VORTEX_BLINK_FOOD. */
    private static void vortexBlink(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-blink");
        double asked = ChaosMistHunger.blinked(p) + ChaosMistHunger.blinked(p);
        h.assertTrue(TestKit.near(asked, 2 * ChaosMistTuning.VORTEX_BLINK_FOOD), "Two blinks ask " + 2 * ChaosMistTuning.VORTEX_BLINK_FOOD + ", got " + asked);
        int whole = peaceful(h) ? 0 : 2 * (int) Math.floor(ChaosMistTuning.VORTEX_BLINK_FOOD + 1.0E-6);   // a fraction lands later, as exhaustion
        h.assertTrue(p.getFoodData().getFoodLevel() == 20 - whole, "And the food bar shows its whole points, got " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    /** Mist inside your own Vortex pays both. */
    private static void both(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-both");
        Wielder w = UniquenessTestKit.wielder(p, U);
        double[] asked = new double[1];
        faked(p, true, true, () -> asked[0] = ChaosMistHunger.second(w));
        double want = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND
                + ChaosMistTuning.VORTEX_ENTRY_FOOD + ChaosMistTuning.VORTEX_FOOD_PER_SECOND;
        h.assertTrue(TestKit.near(asked[0], want), "Mist in the Vortex: " + want + " points, got " + asked[0]);
        h.succeed();
    }

    /** Dormant (inventory): everything at the sphere's carried power (half). */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, "cm-hunger-dorm");
        Wielder w = UniquenessTestKit.wielder(p, U);
        double[] asked = new double[1];
        faked(p, true, false, () -> asked[0] = ChaosMistHunger.second(w));
        double want = (ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND) * ChaosMistTuning.CARRIED_POWER;
        h.assertTrue(TestKit.near(asked[0], want), "Carried: " + want + " points, got " + asked[0]);
        h.assertTrue(TestKit.near(w.strength(), ChaosMistTuning.CARRIED_POWER), "The downsides' strength is the carried power, got " + w.strength());
        h.succeed();
    }

    /** Saturation is eaten before the food bar. */
    private static void saturationFirst(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-sat");
        p.getFoodData().setSaturation(10);
        Wielder w = UniquenessTestKit.wielder(p, U);
        faked(p, true, false, () -> seconds(w, 1));
        double first = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND;
        h.assertTrue(p.getFoodData().getFoodLevel() == 20, "Food untouched while saturation lasts");
        h.assertTrue(TestKit.near(p.getFoodData().getSaturationLevel(), 10 - first, .01), "Saturation 10 - " + first + ", got " + p.getFoodData().getSaturationLevel());
        h.succeed();
    }

    /** Starving: what the mist could not take comes out of health. */
    private static void starving(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-starve");
        p.getFoodData().setFoodLevel(0);
        Wielder w = UniquenessTestKit.wielder(p, U);
        float before = p.getHealth();
        faked(p, true, false, () -> seconds(w, 1));
        if (!peaceful(h)) {
            double points = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND;
            float want = ChaosMistHunger.starvedDamage(before, points);
            h.assertTrue(want > 0 && p.getHealth() < before, "Starving, mist form took health, health " + p.getHealth());
            h.assertTrue(p.getHealth() >= before - want - .01f, "At most " + want + " health, health " + p.getHealth());
        } else {
            h.assertTrue(p.getHealth() == before, "Peaceful never starves anyone");
        }
        h.succeed();
    }

    /** It never takes them below the floor (it does not kill by itself). */
    private static void starvingFloor(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-floor");
        p.getFoodData().setFoodLevel(0);
        p.setHealth((float) ChaosMistTuning.STARVED_HEALTH_FLOOR + .5f);
        Wielder w = UniquenessTestKit.wielder(p, U);
        faked(p, true, true, () -> seconds(w, 10));
        h.assertTrue(p.isAlive(), "Alive after ten starving seconds of mist in the Vortex");
        h.assertTrue(p.getHealth() >= ChaosMistTuning.STARVED_HEALTH_FLOOR - .01f, "Never below " + ChaosMistTuning.STARVED_HEALTH_FLOOR + ", health " + p.getHealth());
        h.succeed();
    }

    /** The pure rule: points x STARVED_HEALTH_PER_POINT, never past the floor, never negative. */
    private static void starvedDamageRule(GameTestHelper h) {
        double per = ChaosMistTuning.STARVED_HEALTH_PER_POINT, floor = ChaosMistTuning.STARVED_HEALTH_FLOOR;
        h.assertTrue(TestKit.near(ChaosMistHunger.starvedDamage(20, 3), Math.min(3 * per, 20 - floor)), "3 points at full health");
        h.assertTrue(TestKit.near(ChaosMistHunger.starvedDamage((float) floor + 1, 50), 1), "Only down to the floor");
        h.assertTrue(ChaosMistHunger.starvedDamage((float) floor, 5) == 0, "At the floor: nothing");
        h.assertTrue(ChaosMistHunger.starvedDamage(1, 5) == 0, "Below the floor: nothing");
        h.assertTrue(ChaosMistHunger.starvedDamage(20, -1) == 0, "Nothing missing: nothing");
        h.succeed();
    }

    /** Creative players pay nothing, like every downside. */
    private static void sparesCreative(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("cm-hunger-crea").mode(GameType.CREATIVE).spawn();
        UniquenessTestKit.give(p, U, Hold.HAND, 0);
        p.getFoodData().setFoodLevel(20);
        Wielder w = UniquenessTestKit.wielder(p, U);
        faked(p, true, true, () -> seconds(w, 5));
        h.assertTrue(ChaosMistHunger.blinked(p) == 0, "A creative blink is free");
        h.assertTrue(p.getFoodData().getFoodLevel() == 20, "A creative player's hunger did not move");
        h.succeed();
    }

    /** Without the sphere on them nothing is eaten (a blink with no sphere, say). */
    private static void needsSphere(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cm-hunger-none");
        p.getFoodData().setFoodLevel(20);
        h.assertTrue(ChaosMistHunger.blinked(p) == 0, "No sphere: a blink costs nothing");
        h.assertTrue(p.getFoodData().getFoodLevel() == 20, "And the food bar did not move");
        h.succeed();
    }

    /** Held but neither mist nor Vortex: the sphere costs no hunger at all. */
    private static void idleFree(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-idle");
        Wielder w = UniquenessTestKit.wielder(p, U);
        double asked = 0;
        for (int i = 0; i < 30; i++) asked += ChaosMistHunger.second(w);
        h.assertTrue(asked == 0 && p.getFoodData().getFoodLevel() == 20, "Thirty idle seconds cost nothing");
        h.succeed();
    }

    /** Through the sphere's own carrying second (every boon and downside), not the downside alone. */
    private static void realTick(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-tick");
        faked(p, true, false, () -> UniquenessTestKit.seconds(p, U, 1));
        double first = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND;
        h.assertTrue(p.getFoodData().getFoodLevel() <= foodAfter(h, 20, first), "The sphere's own second charged mist form, food " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    /** The real White Mist form (part 5's WhiteMist.turn) is what the Hungry Mist reads; once it ends, the drain stops. */
    private static void realWhiteMist(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "cm-hunger-white");
        h.addCleanup(ok -> MistForm.end(p, WhiteMist.SOURCE));
        h.assertTrue(!ChaosMistHunger.Drain.MIST_FORM.on(p), "Not mist before the turn");
        h.assertTrue(WhiteMist.turn(p), "Turned to white mist");
        h.assertTrue(ChaosMistHunger.Drain.MIST_FORM.on(p), "The Hungry Mist sees the White Mist form");
        Wielder w = UniquenessTestKit.wielder(p, U);
        double asked = ChaosMistHunger.second(w);
        double first = ChaosMistTuning.MIST_ENTRY_FOOD + ChaosMistTuning.MIST_FOOD_PER_SECOND;
        h.assertTrue(TestKit.near(asked, first), "First second of white mist: " + first + " points, got " + asked);
        MistForm.end(p, WhiteMist.SOURCE);
        h.assertTrue(!ChaosMistHunger.Drain.MIST_FORM.on(p), "Reformed: no longer mist");
        h.assertTrue(ChaosMistHunger.second(w) == 0, "Nothing more once it ends");
        h.succeed();
    }
}
