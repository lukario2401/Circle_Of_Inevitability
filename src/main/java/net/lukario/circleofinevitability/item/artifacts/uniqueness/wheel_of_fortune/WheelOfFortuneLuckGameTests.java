package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.LuckOdds;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for Luck and Hex in a fight (Wheel of Fortune part 4): the pure odds, lucky strikes and glancing
 * hits, shrugging off and landing harder, kills and big hits filling the bars (and the dormant quarter rate), and the
 * small fortunes costing no Luck. Run with -PonlyTests=wheel_of_fortune.
 */
public final class WheelOfFortuneLuckGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_luck_odds", () -> WheelOfFortuneLuckGameTests::odds);
        FUNCTIONS.register("wheel_of_fortune_luck_strikes", () -> WheelOfFortuneLuckGameTests::strikes);
        FUNCTIONS.register("wheel_of_fortune_luck_taken", () -> WheelOfFortuneLuckGameTests::taken);
        FUNCTIONS.register("wheel_of_fortune_luck_kill_fills", () -> WheelOfFortuneLuckGameTests::killFills);
        FUNCTIONS.register("wheel_of_fortune_luck_big_hit_fills", () -> WheelOfFortuneLuckGameTests::bigHitFills);
        FUNCTIONS.register("wheel_of_fortune_luck_fortunes_free", () -> WheelOfFortuneLuckGameTests::fortunesFree);
    }
    private WheelOfFortuneLuckGameTests() {}

    private static final Uniqueness U = WheelOfFortune.UNIQUENESS;
    private static final int HITS = 80;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        bars(p, 0, 0);
        return p;
    }

    private static void bars(ServerPlayer p, double luck, double hex) {
        FortuneBars.set(p, FortuneBars.Bar.LUCK, luck);
        FortuneBars.set(p, FortuneBars.Bar.HEX, hex);
        FortuneBars.set(p, FortuneBars.Bar.FORTUNE, 0);
        FortuneBars.set(p, FortuneBars.Bar.MISFORTUNE, 0);
    }

    /** The pure rules: nothing at empty bars, the full chance at full bars, strength scales, free fortunes from 100. */
    private static void odds(GameTestHelper h) {
        h.assertTrue(LuckOdds.luckyStrikeChance(0, 1) == 0 && LuckOdds.glanceChance(0, 1) == 0, "Empty bars roll nothing");
        h.assertTrue(TestKit.near(LuckOdds.luckyStrikeChance(200, 1), WheelOfFortuneTuning.LUCKY_HIT_CHANCE), "Full Luck: the full lucky strike chance");
        h.assertTrue(TestKit.near(LuckOdds.luckyStrikeChance(100, 1), WheelOfFortuneTuning.LUCKY_HIT_CHANCE / 2), "Half Luck: half the chance");
        h.assertTrue(TestKit.near(LuckOdds.luckyStrikeChance(200, .5), WheelOfFortuneTuning.LUCKY_HIT_CHANCE / 2), "Dormant: half the chance");
        h.assertTrue(LuckOdds.luckyStrikeMultiplier() > 1 && LuckOdds.glanceMultiplier() < 1 && LuckOdds.glanceMultiplier() > 0,
                "Lucky strikes hit harder, glancing hits softer");
        h.assertTrue(LuckOdds.shrugMultiplier() < 1 && LuckOdds.harderMultiplier() > 1, "Luck shrugs off, Hex lands harder");
        h.assertTrue(LuckOdds.critHeal(99, 1) == 0 && LuckOdds.critHeal(100, 1) > 0, "Crit heals start at Luck 100");
        h.assertTrue(LuckOdds.bonusLootChance(99, 1) == 0 && LuckOdds.fortuneTickChance(150, 1) > 0, "Small fortunes only from 100");
        h.assertTrue(LuckOdds.xpMultiplier(200, 0, 1) > 1 && LuckOdds.xpMultiplier(0, 200, 1) < 1
                && TestKit.near(LuckOdds.xpMultiplier(200, 200, 1), 1), "Luck raises experience, Hex lowers it, both cancel");
        h.assertTrue(LuckOdds.bigHitHex(3, 20) == 0 && LuckOdds.bigHitHex(10, 20) > 0 && LuckOdds.bigHitHex(9, 1000) > 0,
                "Only big hits add Hex (a quarter of your health, or 8 HP)");
        h.assertTrue(LuckOdds.killLuck(true) > LuckOdds.killLuck(false), "Beyonder kills give more Luck");
        h.assertTrue(TestKit.near(LuckOdds.wideDegrees(200), WheelOfFortuneTuning.ARROW_WIDE_DEGREES), "Full Hex: the widest drift");

        Vec3 dir = new Vec3(1, 0, 0), target = new Vec3(10, 3, 0);
        Vec3 homed = WheelOfFortuneLuck.homed(dir, Vec3.ZERO, target, .5);
        h.assertTrue(homed.dot(target.normalize()) > dir.dot(target.normalize()) && TestKit.near(homed.length(), 1),
                "A homed shot turns toward the foe and stays a unit vector");
        RandomSource random = RandomSource.create(7);
        Vec3 wide = WheelOfFortuneLuck.thrownWide(dir, 10, random);
        double degrees = Math.toDegrees(Math.acos(Math.clamp(wide.dot(dir), -1, 1)));
        h.assertTrue(Math.abs(degrees - 10) < .01, "A wide shot is thrown off by exactly the degrees asked");
        h.succeed();
    }

    /** Average damage over many blows: what one ordinary blow of 'damage' takes off the dummy. */
    private static double average(ServerLevel sl, ServerPlayer p, Zombie dummy, float damage) {
        double total = 0;
        for (int i = 0; i < HITS; i++) {
            dummy.setHealth(dummy.getMaxHealth());
            dummy.invulnerableTime = 0;
            dummy.hurtServer(sl, sl.damageSources().playerAttack(p), damage);
            total += dummy.getMaxHealth() - dummy.getHealth();
        }
        return total / HITS;
    }

    /** Full Luck lands harder blows on average, full Hex weaker ones, compared with no bars. */
    private static void strikes(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h, Hold.HAND, "wof-luck-strikes");
        Zombie dummy = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1), 1000, 1000);
        double base = average(sl, p, dummy, 6);
        bars(p, 200, 0);
        double lucky = average(sl, p, dummy, 6);
        bars(p, 0, 200);
        double hexed = average(sl, p, dummy, 6);
        h.assertTrue(base > 0, "The blows land at all");
        h.assertTrue(lucky > base * 1.08, "Full Luck: more damage on average (" + lucky + " vs " + base + ")");
        h.assertTrue(hexed < base * .92, "Full Hex: less damage on average (" + hexed + " vs " + base + ")");
        h.succeed();
    }

    private static double averageTaken(ServerLevel sl, ServerPlayer p, float damage) {
        double total = 0;
        for (int i = 0; i < HITS; i++) {
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            p.hurtServer(sl, sl.damageSources().generic(), damage);
            total += p.getMaxHealth() - p.getHealth();
        }
        p.setHealth(p.getMaxHealth());
        return total / HITS;
    }

    /** Full Luck shrugs off part of the hits taken, full Hex makes them land harder (small hits, so no Hex is added). */
    private static void taken(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h, Hold.HAND, "wof-luck-taken");
        double base = averageTaken(sl, p, 4);
        bars(p, 200, 0);
        double lucky = averageTaken(sl, p, 4);
        bars(p, 0, 200);
        double hexed = averageTaken(sl, p, 4);
        h.assertTrue(base > 0, "The hits land at all");
        h.assertTrue(lucky < base * .92, "Full Luck: hits land softer on average (" + lucky + " vs " + base + ")");
        h.assertTrue(hexed > base * 1.08, "Full Hex: hits land harder on average (" + hexed + " vs " + base + ")");
        h.succeed();
    }

    /** A kill adds Luck to a die holder, a quarter as much while the die is only carried, none without a die. */
    private static void killFills(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer awake = bearer(h, Hold.HAND, "wof-luck-kill-hand");
        ServerPlayer dormant = bearer(h, Hold.INVENTORY, "wof-luck-kill-bag");
        ServerPlayer none = bearer(h, Hold.NONE, "wof-luck-kill-none");
        double expected = LuckOdds.killLuck(false);
        for (ServerPlayer p : new ServerPlayer[]{awake, dormant, none}) {
            Zombie victim = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1), 20, 20);
            victim.hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
            h.assertTrue(!victim.isAlive(), "The zombie died");
        }
        double a = WheelOfFortuneLuck.luck(awake), d = WheelOfFortuneLuck.luck(dormant), n = WheelOfFortuneLuck.luck(none);
        h.assertTrue(TestKit.near(a, expected * WheelOfFortune.rate(awake), .01), "Die in hand: a kill's Luck (" + a + ")");
        h.assertTrue(TestKit.near(d, expected * WheelOfFortune.rate(dormant), .01) && d < a, "Die carried: a quarter (" + d + ")");
        h.assertTrue(n == 0, "No die: kills add nothing (" + n + ")");
        h.succeed();
    }

    /** A big hit taken adds Hex to a die holder; a small one does not. */
    private static void bigHitFills(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h, Hold.HAND, "wof-luck-big-hit");
        p.hurtServer(sl, sl.damageSources().generic(), 2f);
        h.assertTrue(WheelOfFortuneLuck.hex(p) == 0, "A small hit adds no Hex");
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().generic(), 10f);
        double hex = WheelOfFortuneLuck.hex(p);
        h.assertTrue(TestKit.near(hex, WheelOfFortuneTuning.HEX_PER_BIG_HIT * WheelOfFortune.rate(p), .01),
                "Half your health in one hit adds Hex (" + hex + ")");
        p.setHealth(p.getMaxHealth());
        h.succeed();
    }

    /** From Luck 100 up the small fortunes cost no Luck, and a fortune tick hands something out. */
    private static void fortunesFree(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h, Hold.HAND, "wof-luck-fortunes");
        bars(p, 150, 0);
        int xp = p.totalExperience;
        for (int i = 0; i < 8; i++) WheelOfFortuneLuck.smallFortune(sl, p);
        h.assertTrue(TestKit.near(WheelOfFortuneLuck.luck(p), 150), "Luck stays at 150 after the small fortunes");
        h.assertTrue(!p.getActiveEffects().isEmpty() || p.totalExperience > xp, "Something good happened");
        h.succeed();
    }
}
