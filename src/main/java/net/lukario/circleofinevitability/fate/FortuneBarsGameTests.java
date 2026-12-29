package net.lukario.circleofinevitability.fate;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Real-server checks for the shared fate bars (Wheel of Fortune part 2): clamping, Luck and Hex kept apart, the old
 * signed Luck view, moving the old saved number, transfers, listeners, fill modifiers, the Misfortune link and death.
 * Run with -PonlyTests=wheel_of_fortune (every part) or -PonlyTests=wheel_of_fortune_bars_*.
 */
public final class FortuneBarsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_bars_clamp", () -> FortuneBarsGameTests::clamp);
        FUNCTIONS.register("wheel_of_fortune_bars_separate", () -> FortuneBarsGameTests::separate);
        FUNCTIONS.register("wheel_of_fortune_bars_luck_view", () -> FortuneBarsGameTests::luckView);
        FUNCTIONS.register("wheel_of_fortune_bars_migrate", () -> FortuneBarsGameTests::migrate);
        FUNCTIONS.register("wheel_of_fortune_bars_transfer", () -> FortuneBarsGameTests::transfer);
        FUNCTIONS.register("wheel_of_fortune_bars_listener", () -> FortuneBarsGameTests::listener);
        FUNCTIONS.register("wheel_of_fortune_bars_fill_modifier", () -> FortuneBarsGameTests::fillModifier);
        FUNCTIONS.register("wheel_of_fortune_bars_misfortune_link", () -> FortuneBarsGameTests::misfortuneLink);
        FUNCTIONS.register("wheel_of_fortune_bars_rules", () -> FortuneBarsGameTests::rules);
        FUNCTIONS.register("wheel_of_fortune_bars_clone", () -> FortuneBarsGameTests::cloneKeeps);
    }
    private FortuneBarsGameTests() {}

    /** Only these test creatures are touched by the hooks registered here (hooks are global and stay). */
    private static final Set<UUID> WATCHED = Collections.synchronizedSet(new HashSet<>());
    private static final Set<UUID> DOUBLED = Collections.synchronizedSet(new HashSet<>());
    private static final Set<UUID> REACHED = Collections.synchronizedSet(new HashSet<>());
    private static boolean hooked;

    private static void hook() {
        if (hooked) return;
        hooked = true;
        FortuneBars.onReach(Bar.FORTUNE, 100, e -> {
            if (!WATCHED.contains(e.getUUID())) return;
            REACHED.add(e.getUUID());
            FortuneBars.set(e, Bar.FORTUNE, 0);
        });
        FortuneBars.addFillModifier((e, bar, amount) -> DOUBLED.contains(e.getUUID()) && bar == Bar.LUCK ? 2 : 1);
    }

    private static Zombie mob(GameTestHelper h, int x) {
        Zombie mob = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(x, 1, 1));
        FortuneBars.clear(mob);
        return mob;
    }

    private static boolean near(double a, double b) {
        return TestKit.near(a, b);
    }

    /** Each bar stays inside its range; spend never goes below 0 and returns what it took. */
    private static void clamp(GameTestHelper h) {
        LivingEntity e = mob(h, 1);
        // Fortune and Misfortune are kept below 100 here: reaching 100 sets off other parts' encounters and disasters.
        h.assertTrue(near(FortuneBars.add(e, Bar.FORTUNE, 95), 95), "Fortune fills to 95");
        h.assertTrue(near(FortuneBars.add(e, Bar.MISFORTUNE, 50), 50), "Misfortune fills to 50");      // (before the Luck: much Luck doubles it)
        h.assertTrue(near(FortuneBars.add(e, Bar.LUCK, 350), 300) && near(FortuneBars.get(e, Bar.LUCK), 300), "Luck stops at 300");
        h.assertTrue(near(FortuneBars.add(e, Bar.HEX, 999), 300), "Hex stops at 300");
        h.assertTrue(near(FortuneBars.spend(e, Bar.LUCK, 50), 50) && near(FortuneBars.get(e, Bar.LUCK), 250), "Spend takes 50");
        h.assertTrue(near(FortuneBars.spend(e, Bar.LUCK, 400), 250) && near(FortuneBars.get(e, Bar.LUCK), 0), "Spend never below 0");
        h.assertTrue(!FortuneBars.trySpend(e, Bar.LUCK, 1), "trySpend refuses what it doesn't have");
        h.assertTrue(FortuneBars.trySpend(e, Bar.FORTUNE, 30) && near(FortuneBars.get(e, Bar.FORTUNE), 65), "trySpend takes it all");
        FortuneBars.set(e, Bar.HEX, -5);
        h.assertTrue(near(FortuneBars.get(e, Bar.HEX), 0), "Set clamps below 0");
        h.assertTrue(near(FortuneBars.fraction(e, Bar.MISFORTUNE), .5), "Fraction is 0..1 of the max");
        FortuneBars.clear(e);
        for (Bar bar : Bar.values()) h.assertTrue(near(FortuneBars.get(e, bar), 0), "Clear empties " + bar);
        h.succeed();
    }

    /** Luck and Hex are separate: both high at once; net is their difference. */
    private static void separate(GameTestHelper h) {
        LivingEntity e = mob(h, 1);
        FortuneBars.add(e, Bar.LUCK, 80);
        FortuneBars.add(e, Bar.HEX, 60);
        h.assertTrue(near(FortuneBars.get(e, Bar.LUCK), 80) && near(FortuneBars.get(e, Bar.HEX), 60), "Both stay high");
        h.assertTrue(near(FortuneBars.net(e), 20) && near(Luck.balance(e), 20), "Net = Luck - Hex = 20");
        FortuneBars.Snapshot s = FortuneBars.snapshot(e);
        FortuneBars.clear(e);
        FortuneBars.restore(e, s);
        h.assertTrue(near(FortuneBars.get(e, Bar.LUCK), 80) && near(FortuneBars.get(e, Bar.HEX), 60), "A snapshot puts both back");
        h.succeed();
    }

    /** The old signed Luck still works on top of the bars. */
    private static void luckView(GameTestHelper h) {
        LivingEntity e = mob(h, 1);
        Luck.add(e, 30);
        h.assertTrue(near(FortuneBars.get(e, Bar.LUCK), 30), "Luck.add(+30) fills LUCK");
        Luck.add(e, -10);
        h.assertTrue(near(FortuneBars.get(e, Bar.HEX), 10) && near(FortuneBars.get(e, Bar.LUCK), 30), "Luck.add(-10) fills HEX, LUCK stays");
        h.assertTrue(near(Luck.balance(e), 20), "balance = 20");
        Luck.set(e, -20);
        h.assertTrue(near(FortuneBars.get(e, Bar.LUCK), 0) && near(FortuneBars.get(e, Bar.HEX), 20), "set(-20) spends LUCK first: Luck 0, Hex 20");
        h.assertTrue(near(Luck.spend(e, -5), -5) && near(FortuneBars.get(e, Bar.HEX), 15), "spend(-5) uses up 5 Hex");
        Luck.set(e, 0);
        h.assertTrue(near(Luck.balance(e), 0) && near(FortuneBars.get(e, Bar.HEX), 0), "set(0) clears the Hex");
        Luck.set(e, 500);
        h.assertTrue(near(Luck.balance(e), 300) && near(LuckBalance.LIMIT, 300), "The net is bounded at 300");
        Luck.spendRoll(e, 6);
        h.assertTrue(near(FortuneBars.get(e, Bar.LUCK), 297), "A tier 6 roll spends 3 Luck");
        FortuneBars.set(e, Bar.HEX, 10);
        Luck.spendRoll(e, 0);
        h.assertTrue(near(FortuneBars.get(e, Bar.HEX), 7) && near(FortuneBars.get(e, Bar.LUCK), 297), "A tier 0 roll spends 3 Hex, Luck untouched");
        Luck.spendRoll(e, 3);
        h.assertTrue(near(FortuneBars.get(e, Bar.HEX), 7), "Gold spends nothing");
        h.succeed();
    }

    /** The old saved signed number moves into the bars on first read. */
    private static void migrate(GameTestHelper h) {
        LivingEntity a = mob(h, 1);
        a.getPersistentData().remove(FortuneBars.TAG);
        a.getPersistentData().putDouble(FortuneBars.OLD_BALANCE, 40);
        h.assertTrue(near(FortuneBars.get(a, Bar.LUCK), 40) && near(FortuneBars.get(a, Bar.HEX), 0), "+40 becomes 40 Luck");
        h.assertTrue(!a.getPersistentData().contains(FortuneBars.OLD_BALANCE), "The old key is removed");
        LivingEntity b = mob(h, 2);
        b.getPersistentData().remove(FortuneBars.TAG);
        b.getPersistentData().putDouble(FortuneBars.OLD_BALANCE, -70);
        h.assertTrue(near(Luck.balance(b), -70) && near(FortuneBars.get(b, Bar.HEX), 70), "-70 becomes 70 Hex");
        h.succeed();
    }

    /** Transfers move only what the giver has, never overfill, and the giver loses exactly what arrived. */
    private static void transfer(GameTestHelper h) {
        LivingEntity a = mob(h, 1), b = mob(h, 2);
        FortuneBars.set(a, Bar.LUCK, 50);
        FortuneBars.set(b, Bar.LUCK, 290);
        h.assertTrue(near(FortuneBars.transferable(a, b, Bar.LUCK, 30), 10), "Only 10 room left");
        h.assertTrue(near(FortuneBars.transfer(a, b, Bar.LUCK, 30), 10), "10 arrives");
        h.assertTrue(near(FortuneBars.get(a, Bar.LUCK), 40) && near(FortuneBars.get(b, Bar.LUCK), 300), "Giver loses 10");
        FortuneBars.set(a, Bar.HEX, 20);
        h.assertTrue(near(Luck.transfer(a, b, -50), -20), "Luck.transfer(-50) moves only the 20 Hex it has");
        h.assertTrue(near(FortuneBars.get(a, Bar.HEX), 0) && near(FortuneBars.get(b, Bar.HEX), 20), "Hex moved");
        h.assertTrue(near(FortuneBars.transfer(a, a, Bar.LUCK, 10), 0), "Nothing to oneself");
        h.assertTrue(near(FortuneBars.transfer(a, b, Bar.FORTUNE, 10), 0), "Nothing from an empty bar");
        h.succeed();
    }

    /** A listener sees Fortune reach 100 once and can empty it again. */
    private static void listener(GameTestHelper h) {
        hook();
        LivingEntity e = mob(h, 1);
        WATCHED.add(e.getUUID());
        try {
            FortuneBars.add(e, Bar.FORTUNE, 60);
            h.assertTrue(!REACHED.contains(e.getUUID()), "Not yet at 60");
            FortuneBars.add(e, Bar.FORTUNE, 60);
            h.assertTrue(REACHED.contains(e.getUUID()), "Reaching 100 fires onReach");
            h.assertTrue(near(FortuneBars.get(e, Bar.FORTUNE), 0), "The listener emptied it");
            h.assertTrue(FortuneBars.crossed(99, 100, 100) && !FortuneBars.crossed(100, 120, 100) && FortuneBars.fellBelow(100, 0, 100),
                    "crossed / fellBelow");
        } finally {
            WATCHED.remove(e.getUUID());
            REACHED.remove(e.getUUID());
        }
        h.succeed();
    }

    /** Fill modifiers scale add() only: not spend, set, addExact or transfers. */
    private static void fillModifier(GameTestHelper h) {
        hook();
        LivingEntity e = mob(h, 1), other = mob(h, 2);
        DOUBLED.add(e.getUUID());
        try {
            h.assertTrue(near(FortuneBars.add(e, Bar.LUCK, 10), 20), "Doubled: +10 fills 20");
            h.assertTrue(near(FortuneBars.add(e, Bar.HEX, 10), 10), "Other bars untouched");
            h.assertTrue(near(FortuneBars.addExact(e, Bar.LUCK, 10), 10), "addExact skips modifiers");
            h.assertTrue(near(FortuneBars.add(e, Bar.LUCK, -5), -5), "Taking away is never scaled");
            FortuneBars.set(other, Bar.LUCK, 10);
            h.assertTrue(near(FortuneBars.transfer(other, e, Bar.LUCK, 10), 10) && near(FortuneBars.get(e, Bar.LUCK), 35),
                    "A transfer arrives unscaled");
        } finally {
            DOUBLED.remove(e.getUUID());
        }
        h.succeed();
    }

    /** Every Misfortune level laid also fills the MISFORTUNE bar by 10. */
    private static void misfortuneLink(GameTestHelper h) {
        LivingEntity e = mob(h, 1);
        Misfortune.clear(e);
        int level = Misfortune.add(e, (Player) null, 3, 10, 200);
        h.assertTrue(level == 3, "3 levels laid (got " + level + ")");
        h.assertTrue(near(FortuneBars.get(e, Bar.MISFORTUNE), 3 * FortuneBars.MISFORTUNE_PER_LEVEL), "Bar at 30");
        Misfortune.add(e, (Player) null, 2, 4, 200);
        h.assertTrue(near(FortuneBars.get(e, Bar.MISFORTUNE), 4 * FortuneBars.MISFORTUNE_PER_LEVEL), "Only the level gained (capped at 4) counts: 40");
        Misfortune.clear(e);
        h.succeed();
    }

    /** The pure rules, no world needed. */
    private static void rules(GameTestHelper h) {
        double[] r = FortuneBars.netTo(30, 0, -20);
        h.assertTrue(near(r[0], 0) && near(r[1], 20), "Luck 30 to net -20 = Luck 0 Hex 20");
        r = FortuneBars.netTo(50, 50, 0);
        h.assertTrue(near(r[0], 50) && near(r[1], 50), "Already 0: nothing changes");
        r = FortuneBars.netTo(10, 40, 25);
        h.assertTrue(near(r[0], 25) && near(r[1], 0), "Hex spent first, then Luck filled");
        r = FortuneBars.netTo(0, 0, -999);
        h.assertTrue(near(r[0], 0) && near(r[1], 300), "Bounded at -300");
        h.assertTrue(near(FortuneBars.received(50, 0, 200, 80, 1), 50), "Only what the giver has");
        h.assertTrue(near(FortuneBars.received(100, 0, 200, 80, .5), 40), "Resistance halves it");
        h.assertTrue(near(FortuneBars.received(100, 95, 100, 80, 1), 5), "Never overfills");
        h.assertTrue(near(FortuneBars.received(0, 0, 100, 80, 1), 0), "Nothing from nothing");
        h.assertTrue(near(FortuneBars.clamp(Bar.FORTUNE, 130), 100) && near(FortuneBars.clamp(Bar.MISFORTUNE, 140), 100)
                && near(FortuneBars.clamp(Bar.HEX, -3), 0), "clamp");
        h.succeed();
    }

    /** A player keeps their bars through death (copied on Clone, after death listeners). */
    private static void cloneKeeps(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "wof-bars");
        ServerPlayer clone = TestKit.player(h, "wof-bars-2");
        FortuneBars.clear(p);
        FortuneBars.clear(clone);
        FortuneBars.set(p, Bar.LUCK, 120);
        FortuneBars.set(p, Bar.HEX, 15);
        FortuneBars.set(p, Bar.FORTUNE, 40);
        FortuneBars.set(p, Bar.MISFORTUNE, 5);
        FortuneBars.onFortuneBarsClone(new net.minecraftforge.event.entity.player.PlayerEvent.Clone(clone, p, true));
        h.assertTrue(near(FortuneBars.get(clone, Bar.LUCK), 120) && near(FortuneBars.get(clone, Bar.HEX), 15)
                && near(FortuneBars.get(clone, Bar.FORTUNE), 40) && near(FortuneBars.get(clone, Bar.MISFORTUNE), 5), "All four kept");
        FortuneBars.sync(clone);   // must not throw on a test player
        h.succeed();
    }
}
