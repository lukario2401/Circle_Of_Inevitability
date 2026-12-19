package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneTuning.*;

/**
 * Real-server checks for the die's R wheel (part 9, WheelOfFortuneWheel): R and sneak + R reach it, Give away moves a
 * bar and charges the gambler's debt (downside 3), Cash in spends Fortune or drops Misfortune, Cast rolls and waits, and
 * aiming finds the creature in front. Run with -PonlyTests=wheel_of_fortune (every part's tests).
 */
public final class WheelOfFortuneWheelGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_wheel_joined", () -> WheelOfFortuneWheelGameTests::joined);
        FUNCTIONS.register("wheel_of_fortune_wheel_give", () -> WheelOfFortuneWheelGameTests::give);
        FUNCTIONS.register("wheel_of_fortune_wheel_give_hex", () -> WheelOfFortuneWheelGameTests::giveHex);
        FUNCTIONS.register("wheel_of_fortune_wheel_give_limits", () -> WheelOfFortuneWheelGameTests::giveLimits);
        FUNCTIONS.register("wheel_of_fortune_wheel_cash_fortune", () -> WheelOfFortuneWheelGameTests::cashFortune);
        FUNCTIONS.register("wheel_of_fortune_wheel_cash_misfortune", () -> WheelOfFortuneWheelGameTests::cashMisfortune);
        FUNCTIONS.register("wheel_of_fortune_wheel_exchange", () -> WheelOfFortuneWheelGameTests::exchange);
        FUNCTIONS.register("wheel_of_fortune_frenzy", () -> WheelOfFortuneWheelGameTests::frenzy);
        FUNCTIONS.register("wheel_of_fortune_wheel_strength", () -> WheelOfFortuneWheelGameTests::strength);
        FUNCTIONS.register("wheel_of_fortune_wheel_cast", () -> WheelOfFortuneWheelGameTests::cast);
        FUNCTIONS.register("wheel_of_fortune_wheel_aim", () -> WheelOfFortuneWheelGameTests::aim);
        FUNCTIONS.register("wheel_of_fortune_wheel_needs_die", () -> WheelOfFortuneWheelGameTests::needsDie);
    }
    private WheelOfFortuneWheelGameTests() {}

    private static final Uniqueness U = WheelOfFortune.UNIQUENESS;

    /** A test player (16 characters at most) with the die as 'hold', every bar at 0, Cast ready. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        FortuneBars.clear(p);
        Cooldowns.reset(p, WheelOfFortuneWheel.CAST_KEY);
        p.setYRot(0);                                            // facing +z, toward the zombie at (1, 1, 2)
        p.setXRot(0);
        return p;
    }

    /** A zombie with no AI two blocks in front of the test player, every bar at 0. */
    private static Zombie zombie(GameTestHelper h) {
        Zombie z = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        FortuneBars.clear(z);
        return z;
    }

    /** R goes to the wheel, sneak + R too (the picker), and R opening it costs nothing. */
    private static void joined(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-join");
        h.assertTrue(WheelOfFortuneWiring.connected(), "The parts are joined");
        h.assertTrue(U.picker() != null, "Sneak + R opens the wheel too (the chooser's own list)");
        h.assertTrue(WheelOfFortune.Hooks.pressR.test(p, p.level()), "R opens the wheel (pressR is part 9's)");
        h.assertTrue(FortuneBars.get(p, Bar.HEX) == 0 && FortuneBars.get(p, Bar.LUCK) == 0, "Opening it spends nothing");
        h.assertTrue(WheelOfFortuneWheel.castLeft(p) == 0, "Opening it starts no Cast wait");
        h.succeed();
    }

    /** Give away 30 Luck: the zombie gets it, you lose it, and you take 10% of it as Hex (downside 3). */
    private static void give(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-give");
        Zombie z = zombie(h);
        FortuneBars.set(p, Bar.LUCK, 100);
        boolean went = WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.GIVE, WheelOfFortuneWheel.LUCK, 30, z.getId());
        double got = FortuneBars.get(z, Bar.LUCK);
        h.assertTrue(went && got > 0, "The zombie got Luck, got " + got);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 100 - got), "You lose exactly what arrived");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), got * DEBT_SHARE), "Gambler's debt: 10% of it as Hex, got "
                + FortuneBars.get(p, Bar.HEX));
        h.succeed();
    }

    /** Giving Hex away also costs the debt: 40 Hex given leaves you 4 Hex. */
    private static void giveHex(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-hex");
        Zombie z = zombie(h);
        FortuneBars.set(p, Bar.HEX, 40);
        double given = WheelOfFortuneWheel.give(p, z, Bar.HEX, 40);
        h.assertTrue(given > 0, "Hex went over");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), 40 - given + given * DEBT_SHARE), "40 - given + 10% debt");
        h.assertTrue(TestKit.near(FortuneBars.get(z, Bar.HEX), given), "The zombie has it");
        h.succeed();
    }

    /** No more than you have, nothing from an empty bar, nothing to nobody. */
    private static void giveLimits(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-lim");
        Zombie z = zombie(h);
        FortuneBars.set(p, Bar.FORTUNE, 12);
        double given = WheelOfFortuneWheel.give(p, z, Bar.FORTUNE, 50);
        h.assertTrue(given <= 12 + TestKit.EPS && given > 0, "At most what you have, gave " + given);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.FORTUNE), 12 - given), "Your Fortune went down by it");
        h.assertTrue(WheelOfFortuneWheel.give(p, z, Bar.MISFORTUNE, 10) == 0, "Nothing from an empty bar");
        FortuneBars.set(p, Bar.LUCK, 50);
        double hex = FortuneBars.get(p, Bar.HEX);
        h.assertTrue(WheelOfFortuneWheel.give(p, null, Bar.LUCK, 10) == 0, "Nothing to nobody");
        h.assertTrue(FortuneBars.get(p, Bar.LUCK) == 50 && FortuneBars.get(p, Bar.HEX) == hex, "And nothing spent for it");
        h.assertTrue(!WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.GIVE, 7, 10, z.getId()), "No bar 7");
        h.assertTrue(!WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.GIVE, 0, 10, -1), "No target id: refused");
        h.succeed();
    }

    /** Cash in Fortune: refused under the minimum (nothing spent); at 60 the Fortune goes into an encounter. */
    private static void cashFortune(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-cash");
        FortuneBars.set(p, Bar.FORTUNE, CASH_IN_MIN_FORTUNE - 1);
        h.assertTrue(!WheelOfFortuneWheel.cashFortune(p, 100), "Under the minimum: refused");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.FORTUNE), CASH_IN_MIN_FORTUNE - 1), "...and nothing spent");
        FortuneBars.set(p, Bar.FORTUNE, 60);
        boolean went = WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.CASH_FORTUNE, WheelOfFortuneWheel.FORTUNE, 60, -1);
        h.assertTrue(went, "60 Fortune bought an encounter");
        h.assertTrue(FortuneBars.get(p, Bar.FORTUNE) < 1, "The 60 Fortune is spent, left " + FortuneBars.get(p, Bar.FORTUNE));
        h.succeed();
    }

    /** Cash in Luck / Hex: EXCHANGE_RATE of it for 1 Fortune / Misfortune, never past the room left. */
    private static void exchange(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-exch");
        FortuneBars.set(p, Bar.LUCK, 100);
        FortuneBars.set(p, Bar.FORTUNE, 0);
        h.assertTrue(WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.EXCHANGE, WheelOfFortuneWheel.LUCK, 40, -1), "Luck cashed in");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 60) && TestKit.near(FortuneBars.get(p, Bar.FORTUNE), 40 / EXCHANGE_RATE),
                "40 Luck became " + 40 / EXCHANGE_RATE + " Fortune");
        FortuneBars.set(p, Bar.HEX, 300);
        FortuneBars.set(p, Bar.MISFORTUNE, 90);
        double gained = WheelOfFortuneWheel.exchange(p, Bar.HEX, 300);
        h.assertTrue(TestKit.near(gained, 10) && TestKit.near(FortuneBars.get(p, Bar.HEX), 300 - 10 * EXCHANGE_RATE),
                "Only the room left in Misfortune is bought; got " + gained);
        FortuneBars.set(p, Bar.LUCK, 0);
        h.assertTrue(WheelOfFortuneWheel.exchange(p, Bar.LUCK, 10) == 0, "No Luck: nothing");
        h.succeed();
    }

    /** Frenzy: the die's stack keeps it, the rolls come FRENZY_SPEED times as often, Cast has no wait. */
    private static void frenzy(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-frenzy");
        h.assertTrue(!WheelOfFortuneFrenzy.on(p), "Off at first");
        WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.FRENZY, 0, 0, -1);
        h.assertTrue(WheelOfFortuneFrenzy.on(p) && WheelOfFortuneFrenzy.on(p.getMainHandItem()), "On, kept on the die");
        h.assertTrue(WheelOfFortuneTuning.rollEverySeconds(true) == 2 && WheelOfFortuneTuning.rollEverySeconds(false) == 10, "Every 2 s, not 10");
        h.assertTrue(WheelOfFortuneWheel.cast(p) > 0 && WheelOfFortuneWheel.cast(p) > 0 && WheelOfFortuneWheel.castLeft(p) == 0, "Cast twice, no wait");
        WheelOfFortuneFrenzy.toggle(p);
        h.assertTrue(!WheelOfFortuneFrenzy.on(p), "Off again");
        h.assertTrue(WheelOfFortuneWheel.cast(p) > 0 && WheelOfFortuneWheel.castLeft(p) > 0, "Calm: Cast waits again");
        h.succeed();
    }

    /** Cash in Misfortune: needs a target and the minimum; then your Misfortune is gone onto it. */
    private static void cashMisfortune(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-drop");
        Zombie z = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 200, 200);   // lives through it
        FortuneBars.clear(z);
        FortuneBars.set(p, Bar.MISFORTUNE, 50);
        h.assertTrue(!WheelOfFortuneWheel.cashMisfortune(p, null, 50), "No target: refused");
        h.assertTrue(!WheelOfFortuneWheel.cashMisfortune(p, z, DROP_MIN_MISFORTUNE - 1), "Under the minimum: refused");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.MISFORTUNE), 50), "...and nothing spent");
        h.assertTrue(WheelOfFortuneWheel.cashMisfortune(p, z, 50), "50 Misfortune falls on the zombie");
        h.assertTrue(FortuneBars.get(p, Bar.MISFORTUNE) < 1, "Your Misfortune is spent");
        h.succeed();
    }

    /** How strong Cash in is: the minimum gives CASH_IN_STRENGTH, 100 gives the top, dormant halves both. */
    private static void strength(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.HAND, "wof-wheel-str1");
        ServerPlayer carried = bearer(h, Hold.INVENTORY, "wof-wheel-str2");
        h.assertTrue(WheelOfFortuneWheel.fortuneStrength(held, CASH_IN_MIN_FORTUNE - 1) == 0, "Under the minimum: 0");
        h.assertTrue(TestKit.near(WheelOfFortuneWheel.fortuneStrength(held, CASH_IN_MIN_FORTUNE), CASH_IN_STRENGTH), "At the minimum");
        h.assertTrue(TestKit.near(WheelOfFortuneWheel.fortuneStrength(held, ENCOUNTER_AT), CASH_IN_TOP_STRENGTH), "At 10 (one old full bar)");
        h.assertTrue(WheelOfFortuneWheel.fortuneStrength(held, ENCOUNTER_AT) < 1, "...smaller than a full encounter");
        h.assertTrue(WheelOfFortuneWheel.fortuneStrength(held, 40) > CASH_IN_TOP_STRENGTH, "Past 10 it keeps growing");
        h.assertTrue(TestKit.near(WheelOfFortuneWheel.misfortuneStrength(held, 5), .5 * DROP_STRENGTH), "5 Misfortune: half an old full disaster");
        h.assertTrue(WheelOfFortuneWheel.misfortuneStrength(held, 50) > DROP_STRENGTH, "50 Misfortune: far past it");
        h.assertTrue(TestKit.near(WheelOfFortuneWheel.fortuneStrength(carried, ENCOUNTER_AT), CASH_IN_TOP_STRENGTH * .5), "Dormant: half");
        h.assertTrue(TestKit.near(WheelOfFortuneWheel.misfortuneStrength(carried, 5), .25 * DROP_STRENGTH), "Dormant: half again");
        h.succeed();
    }

    /** Cast rolls a face, then waits CAST_COOLDOWN_SECONDS; a second Cast is refused until then. */
    private static void cast(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-cast");
        int face = WheelOfFortuneWheel.cast(p);
        h.assertTrue(face >= 1 && face <= 6, "Cast rolled a face, got " + face);
        int left = WheelOfFortuneWheel.castLeft(p);
        h.assertTrue(left > 0 && left <= CAST_COOLDOWN_SECONDS * 20, "Cast waits " + CAST_COOLDOWN_SECONDS + " s, left " + left);
        h.assertTrue(WheelOfFortuneWheel.cast(p) == 0, "A second Cast waits");
        Cooldowns.reset(p, WheelOfFortuneWheel.CAST_KEY);
        h.assertTrue(WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.CAST, 0, 0, -1), "Ready again: Cast from the screen");
        h.succeed();
    }

    /** The zombie in front is the one aimed at; turned away, nobody is. */
    private static void aim(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-wheel-aim");
        Zombie z = zombie(h);
        h.assertTrue(WheelOfFortuneWheel.aim(p) == z, "Looking at the zombie aims at it");
        h.assertTrue(WheelOfFortuneWheel.target(p, z.getId()) == z, "Its id finds it again");
        p.setYRot(180);
        h.assertTrue(WheelOfFortuneWheel.aim(p) == null, "Turned away: nobody");
        h.assertTrue(WheelOfFortuneWheel.target(p, p.getId()) == null, "Never yourself");
        h.succeed();
    }

    /** Without the die the screen's choices do nothing. */
    private static void needsDie(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "wof-wheel-none");
        Zombie z = zombie(h);
        FortuneBars.set(p, Bar.LUCK, 50);
        h.assertTrue(!WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.GIVE, WheelOfFortuneWheel.LUCK, 10, z.getId()),
                "No die: no Give away");
        h.assertTrue(!WheelOfFortuneWheel.act(p, WheelOfFortuneWheel.Action.CAST, 0, 0, -1), "No die: no Cast");
        h.assertTrue(FortuneBars.get(p, Bar.LUCK) == 50 && FortuneBars.get(z, Bar.LUCK) == 0, "Nothing moved");
        h.succeed();
    }
}
