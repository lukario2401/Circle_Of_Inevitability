package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the Wheel of Fortune's downsides and its rules across the parts (part 10): downside 1 (Hex
 * creeps in every roll and never stops), downside 4 (death turns half your Luck into Hex), downside 2's envy, the
 * dormant rules every part should agree on, Luck and Hex as separate bars, and the Misfortune curse filling its bar.
 * Run with -PonlyTests=wheel_of_fortune (every part's tests).
 */
public final class WheelOfFortuneDownsideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_downsides_attached", () -> WheelOfFortuneDownsideGameTests::downsidesAttached);
        FUNCTIONS.register("wheel_of_fortune_hex_creep_held", () -> WheelOfFortuneDownsideGameTests::hexCreepHeld);
        FUNCTIONS.register("wheel_of_fortune_hex_creep_dormant", () -> WheelOfFortuneDownsideGameTests::hexCreepDormant);
        FUNCTIONS.register("wheel_of_fortune_hex_creep_waits_for_roll", () -> WheelOfFortuneDownsideGameTests::hexCreepWaitsForRoll);
        FUNCTIONS.register("wheel_of_fortune_hex_creep_spares_creative", () -> WheelOfFortuneDownsideGameTests::hexCreepSparesCreative);
        FUNCTIONS.register("wheel_of_fortune_hex_creep_never_stops", () -> WheelOfFortuneDownsideGameTests::hexCreepNeverStops);
        FUNCTIONS.register("wheel_of_fortune_death_flip", () -> WheelOfFortuneDownsideGameTests::deathFlip);
        FUNCTIONS.register("wheel_of_fortune_death_flip_cap", () -> WheelOfFortuneDownsideGameTests::deathFlipCap);
        FUNCTIONS.register("wheel_of_fortune_death_flip_dormant", () -> WheelOfFortuneDownsideGameTests::deathFlipDormant);
        FUNCTIONS.register("wheel_of_fortune_death_flip_needs_die", () -> WheelOfFortuneDownsideGameTests::deathFlipNeedsDie);
        FUNCTIONS.register("wheel_of_fortune_death_flip_real_death", () -> WheelOfFortuneDownsideGameTests::deathFlipRealDeath);
        FUNCTIONS.register("wheel_of_fortune_dormant_rules", () -> WheelOfFortuneDownsideGameTests::dormantRules);
        FUNCTIONS.register("wheel_of_fortune_envy", () -> WheelOfFortuneDownsideGameTests::envy);
        FUNCTIONS.register("wheel_of_fortune_luck_hex_together", () -> WheelOfFortuneDownsideGameTests::barsSeparate);
        FUNCTIONS.register("wheel_of_fortune_curse_fills_misfortune", () -> WheelOfFortuneDownsideGameTests::curseFillsMisfortune);
    }
    private WheelOfFortuneDownsideGameTests() {}

    private static final Uniqueness U = WheelOfFortune.UNIQUENESS;

    /** A test player (a name of 16 characters at most) with the die as 'hold', every bar at 0. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        FortuneBars.clear(p);
        return p;
    }

    private static CantStopRollingDrawback creep() {
        return UniquenessTestKit.drawback(U, CantStopRollingDrawback.class);
    }

    /** What 'amount' of Hex really fills for p now (fill modifiers, if any part adds one). */
    private static double filled(ServerPlayer p, double amount) {
        return amount * FortuneBars.fillMultiplier(p, Bar.HEX, amount);
    }

    /** n seconds of downside 1 alone (its second hook), with one Wielder so its clock carries on. */
    private static void creepSeconds(ServerPlayer p, int n) {
        Wielder w = UniquenessTestKit.wielder(p, U);
        CantStopRollingDrawback d = creep();
        for (int i = 0; i < n; i++) d.second(w);
    }

    // =========================
    // Downside 1: can't stop rolling
    // =========================

    /** Both new downsides are on the die, with their tooltip lines. */
    private static void downsidesAttached(GameTestHelper h) {
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof CantStopRollingDrawback), "Downside 1 (Can't Stop Rolling) is on the die");
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof DeathFlipsItDrawback), "Downside 4 (Death Flips It) is on the die");
        for (UniquenessDrawback d : U.drawbacks())
            h.assertTrue(d.describe() != null && !d.describe().getString().isBlank(), "Every downside has a tooltip line");
        h.succeed();
    }

    /** Held: one roll's time adds HEX_CREEP Hex on top of whatever the roll gave. */
    private static void hexCreepHeld(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-creep-held");
        creepSeconds(p, WheelOfFortune.ROLL_SECONDS);
        double want = filled(p, WheelOfFortuneTuning.HEX_CREEP);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), want), "Held: " + want + " Hex crept in, got " + FortuneBars.get(p, Bar.HEX));
        h.assertTrue(FortuneBars.get(p, Bar.LUCK) == 0 && FortuneBars.get(p, Bar.FORTUNE) == 0, "The creep only touches Hex");
        h.succeed();
    }

    /** Dormant (inventory): a quarter of the creep, like every other bar (the dormant rule). */
    private static void hexCreepDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, "wof-creep-inv");
        creepSeconds(p, WheelOfFortune.ROLL_SECONDS);
        double want = filled(p, WheelOfFortuneTuning.HEX_CREEP * WheelOfFortune.DORMANT_RATE);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), want), "Dormant: " + want + " Hex crept in, got " + FortuneBars.get(p, Bar.HEX));
        h.succeed();
    }

    /** Nothing before a roll's time is up; the creep keeps the roll's rhythm. */
    private static void hexCreepWaitsForRoll(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-creep-wait");
        Wielder w = UniquenessTestKit.wielder(p, U);
        for (int i = 0; i < WheelOfFortune.ROLL_SECONDS - 1; i++) creep().second(w);
        h.assertTrue(FortuneBars.get(p, Bar.HEX) == 0, "No Hex before " + WheelOfFortune.ROLL_SECONDS + " seconds");
        creep().second(w);
        h.assertTrue(FortuneBars.get(p, Bar.HEX) > 0, "Hex on the " + WheelOfFortune.ROLL_SECONDS + "th second");
        for (int i = 0; i < WheelOfFortune.ROLL_SECONDS * 3; i++) creep().second(w);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), 4 * filled(p, WheelOfFortuneTuning.HEX_CREEP)), "Every roll, four rolls = four creeps");
        h.succeed();
    }

    /** Creative and spectator players are spared, like every downside. */
    private static void hexCreepSparesCreative(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("wof-creative").mode(GameType.CREATIVE).spawn();
        UniquenessTestKit.give(p, U, Hold.HAND, 0);
        FortuneBars.clear(p);
        creepSeconds(p, WheelOfFortune.ROLL_SECONDS * 2);
        h.assertTrue(FortuneBars.get(p, Bar.HEX) == 0, "No Hex creeps into a creative player");
        h.succeed();
    }

    /** The whole die (its rolls and every downside) for a roll's time: Hex is never below the creep. Rolls only add. */
    private static void hexCreepNeverStops(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-creep-all");
        for (int round = 0; round < 3; round++) UniquenessTestKit.seconds(p, U, WheelOfFortune.ROLL_SECONDS);
        double floor = 3 * filled(p, WheelOfFortuneTuning.HEX_CREEP);
        h.assertTrue(FortuneBars.get(p, Bar.HEX) >= floor - TestKit.EPS,
                "Three rolls held: at least " + floor + " Hex whatever the faces, got " + FortuneBars.get(p, Bar.HEX));
        h.succeed();
    }

    // =========================
    // Downside 4: death flips it
    // =========================

    /** Half the Luck leaves Luck and lands in Hex. */
    private static void deathFlip(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-flip");
        FortuneBars.set(p, Bar.LUCK, 120);
        FortuneBars.set(p, Bar.HEX, 30);
        double moved = DeathFlipsItDrawback.died(p);
        h.assertTrue(TestKit.near(moved, 60), "60 Luck moved, got " + moved);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 60), "Luck 120 -> 60, got " + FortuneBars.get(p, Bar.LUCK));
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), 90), "Hex 30 -> 90, got " + FortuneBars.get(p, Bar.HEX));
        h.assertTrue(DeathFlipsItDrawback.died(p) > 0, "A second death flips half of what is left");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 30), "Luck 60 -> 30");
        FortuneBars.set(p, Bar.LUCK, 0);
        h.assertTrue(DeathFlipsItDrawback.died(p) == 0, "No Luck, nothing to flip");
        h.succeed();
    }

    /** Hex stops at 200; what would spill over is lost, and Luck still halves. */
    private static void deathFlipCap(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-flip-cap");
        FortuneBars.set(p, Bar.LUCK, 200);
        FortuneBars.set(p, Bar.HEX, 180);
        DeathFlipsItDrawback.died(p);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 100), "Luck 200 -> 100");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.HEX), Bar.HEX.max), "Hex capped at " + Bar.HEX.max);
        h.succeed();
    }

    /** The die in the inventory flips just as hard: it is on you when you die. */
    private static void deathFlipDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, "wof-flip-inv");
        FortuneBars.set(p, Bar.LUCK, 80);
        DeathFlipsItDrawback.died(p);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 40) && TestKit.near(FortuneBars.get(p, Bar.HEX), 40),
                "Dormant: Luck 80 -> 40, Hex 0 -> 40");
        h.succeed();
    }

    /** Without the die (or in creative) a death leaves the bars alone. */
    private static void deathFlipNeedsDie(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "wof-flip-none");
        FortuneBars.set(p, Bar.LUCK, 100);
        h.assertTrue(DeathFlipsItDrawback.died(p) == 0 && FortuneBars.get(p, Bar.LUCK) == 100, "No die, no flip");
        ServerPlayer c = TestKit.player(h).name("wof-flip-crea").mode(GameType.CREATIVE).spawn();
        UniquenessTestKit.give(c, U, Hold.HAND, 0);
        FortuneBars.set(c, Bar.LUCK, 100);
        h.assertTrue(DeathFlipsItDrawback.died(c) == 0 && FortuneBars.get(c, Bar.LUCK) == 100, "Creative, no flip");
        h.succeed();
    }

    /** A real death runs it through the death event (lowest priority, after every ward). */
    private static void deathFlipRealDeath(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "wof-flip-die");
        FortuneBars.set(p, Bar.LUCK, 100);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(p.isDeadOrDying(), "The test player died");
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 50) && TestKit.near(FortuneBars.get(p, Bar.HEX), 50),
                "Death flipped half: Luck " + FortuneBars.get(p, Bar.LUCK) + ", Hex " + FortuneBars.get(p, Bar.HEX));
        h.succeed();
    }

    // =========================
    // Rules every part shares
    // =========================

    /** Held, carried, not on you: power and rate, and every part that reads them agrees. */
    private static void dormantRules(GameTestHelper h) {
        ServerPlayer main = bearer(h, Hold.HAND, "wof-rule-main");
        ServerPlayer off = bearer(h, Hold.OFF_HAND, "wof-rule-off");
        ServerPlayer inv = bearer(h, Hold.INVENTORY, "wof-rule-inv");
        ServerPlayer none = bearer(h, Hold.NONE, "wof-rule-none");

        h.assertTrue(WheelOfFortune.awake(main) && WheelOfFortune.awake(off), "Awake in either hand");
        h.assertTrue(!WheelOfFortune.awake(inv) && WheelOfFortune.carries(inv), "Dormant in the inventory");
        h.assertTrue(!WheelOfFortune.carries(none), "Not on you");

        h.assertTrue(WheelOfFortune.power(main) == 1 && WheelOfFortune.power(off) == 1, "Power 1 in either hand");
        h.assertTrue(WheelOfFortune.rate(main) == 1 && WheelOfFortune.rate(off) == 1, "Rate 1 in either hand");
        h.assertTrue(WheelOfFortune.power(inv) == .5f, "Dormant: effects at half strength");
        h.assertTrue(WheelOfFortune.rate(inv) == .25f, "Dormant: bars fill at a quarter");
        h.assertTrue(WheelOfFortune.power(none) == 0 && WheelOfFortune.rate(none) == 0, "Not on you: nothing");

        // Part 6 keeps its own dormant numbers: they must match the core's.
        h.assertTrue(FortuneDisasters.DORMANT_RATE == WheelOfFortune.DORMANT_RATE, "Disasters fill at the core's dormant rate");
        h.assertTrue(FortuneDisasters.DORMANT_STRENGTH == WheelOfFortune.DORMANT_POWER, "Disasters strike at the core's dormant power");
        h.assertTrue(FortuneDisasters.dormant(inv) && !FortuneDisasters.dormant(main) && !FortuneDisasters.dormant(none), "Part 6 agrees who is dormant");
        h.assertTrue(FortuneDisasters.rate(inv) == WheelOfFortune.DORMANT_RATE && FortuneDisasters.rate(main) == 1, "Part 6's rate agrees");

        // The tuning class holds the same numbers.
        h.assertTrue(WheelOfFortuneTuning.power(true) == WheelOfFortune.AWAKE_POWER && WheelOfFortuneTuning.power(false) == WheelOfFortune.DORMANT_POWER,
                "Tuning power = the core's");
        h.assertTrue(WheelOfFortuneTuning.rate(true) == WheelOfFortune.AWAKE_RATE && WheelOfFortuneTuning.rate(false) == WheelOfFortune.DORMANT_RATE,
                "Tuning rate = the core's");

        // Downside 1 follows the rate: full, quarter, nothing.
        h.assertTrue(CantStopRollingDrawback.creep(none) == 0, "No die, no creep");
        h.succeed();
    }

    /** Downside 2 (part 6): at 150 Luck or more Misfortune fills twice as fast. */
    private static void envy(GameTestHelper h) {
        h.assertTrue(FortuneDisasters.envy(0) == 1 && FortuneDisasters.envy(149.9) == 1, "Below 150 Luck: normal speed");
        h.assertTrue(FortuneDisasters.envy(150) == WheelOfFortuneTuning.ENVY_MULTIPLIER && FortuneDisasters.envy(200) == WheelOfFortuneTuning.ENVY_MULTIPLIER,
                "150 Luck or more: twice as fast");
        h.assertTrue(FortuneDisasters.hexFill(100) == 0 && FortuneDisasters.hexFill(50) == 0, "Hex 100 or less fills no Misfortune");
        h.assertTrue(FortuneDisasters.hexFill(150) > 0 && FortuneDisasters.hexFill(200) > FortuneDisasters.hexFill(150), "More Hex over 100, more Misfortune");
        h.succeed();
    }

    /** Luck and Hex are separate bars: both can be high at once (the default chosen), and the old signed view still works. */
    private static void barsSeparate(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "wof-bars");
        FortuneBars.set(p, Bar.LUCK, 150);
        FortuneBars.set(p, Bar.HEX, 150);
        h.assertTrue(FortuneBars.get(p, Bar.LUCK) == 150 && FortuneBars.get(p, Bar.HEX) == 150, "Both at 150: they do not cancel");
        h.assertTrue(TestKit.near(Luck.balance(p), 0), "Luck.balance = Luck - Hex = 0");
        FortuneBars.clear(p);
        Luck.add(p, 10);
        Luck.add(p, -4);
        h.assertTrue(TestKit.near(FortuneBars.get(p, Bar.LUCK), 10) && TestKit.near(FortuneBars.get(p, Bar.HEX), 4),
                "Luck.add(+) fills Luck, Luck.add(-) fills Hex");
        h.assertTrue(TestKit.near(Luck.balance(p), 6), "Luck.balance = 10 - 4");
        FortuneBars.set(p, Bar.LUCK, 500);
        h.assertTrue(FortuneBars.get(p, Bar.LUCK) == Bar.LUCK.max && Bar.LUCK.max == WheelOfFortuneTuning.LUCK_MAX, "Luck stops at 200");
        h.assertTrue(Bar.HEX.max == WheelOfFortuneTuning.HEX_MAX && Bar.FORTUNE.max == WheelOfFortuneTuning.FORTUNE_MAX
                && Bar.MISFORTUNE.max == WheelOfFortuneTuning.MISFORTUNE_MAX, "Bar maxima match the tuning class");
        h.succeed();
    }

    /** Every level of the Misfortune curse also fills the MISFORTUNE bar, die or no die. */
    private static void curseFillsMisfortune(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "wof-curse");
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        FortuneBars.clear(zombie);
        Misfortune.add(zombie, p, 2, Misfortune.MAX_LEVEL, 200);
        int levels = Misfortune.level(zombie);
        h.assertTrue(levels > 0, "The zombie is cursed");
        double want = levels * FortuneBars.MISFORTUNE_PER_LEVEL;
        h.assertTrue(TestKit.near(FortuneBars.get(zombie, Bar.MISFORTUNE), want, .5),
                levels + " curse levels = " + want + " Misfortune, got " + FortuneBars.get(zombie, Bar.MISFORTUNE));
        h.succeed();
    }
}
