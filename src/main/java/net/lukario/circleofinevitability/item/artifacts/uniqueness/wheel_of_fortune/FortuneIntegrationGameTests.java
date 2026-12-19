package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.MagnifiedFates;
import net.lukario.circleofinevitability.fate.Fate;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.fate.LuckUse;
import net.lukario.circleofinevitability.fate.WheelTier;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for part 3: every older ability fills and reads the right one of the four bars. Run with
 * -PonlyTests=wheel_of_fortune. The pure numbers (FateOdds past 100, LuckMath) are in tools/tests/WheelOfFortuneOddsTest.
 */
public final class FortuneIntegrationGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_luck_verbs", () -> FortuneIntegrationGameTests::luckVerbs);
        FUNCTIONS.register("wheel_of_fortune_old_luck_api", () -> FortuneIntegrationGameTests::oldLuckApi);
        FUNCTIONS.register("wheel_of_fortune_fate_wheel_bars", () -> FortuneIntegrationGameTests::fateWheelBars);
        FUNCTIONS.register("wheel_of_fortune_mishap_odds", () -> FortuneIntegrationGameTests::mishapOdds);
        FUNCTIONS.register("wheel_of_fortune_magnified_fate", () -> FortuneIntegrationGameTests::magnifiedFate);
        FUNCTIONS.register("wheel_of_fortune_purify", () -> FortuneIntegrationGameTests::purify);
    }
    private FortuneIntegrationGameTests() {}

    private static void equal(GameTestHelper h, double actual, double expected, String label) {
        h.assertTrue(Math.abs(actual - expected) < 1e-6, label + ": " + actual + " != " + expected);
    }

    private static LivingEntity pig(GameTestHelper h) {
        LivingEntity pig = h.spawnWithNoFreeWill(EntityTypes.PIG, 1, 1, 1);
        FortuneBars.clear(pig);
        return pig;
    }

    private static void bars(LivingEntity e, double luck, double hex) {
        FortuneBars.set(e, Bar.LUCK, luck);
        FortuneBars.set(e, Bar.HEX, hex);
    }

    /** bless / curse / spend / spendSmall / cleanse / pay / spendRoll each touch the bar they say. */
    private static void luckVerbs(GameTestHelper h) {
        LivingEntity e = pig(h);
        LuckUse.bless(e, 30); LuckUse.curse(e, 20);
        equal(h, LuckUse.luck(e), 30, "bless fills Luck");
        equal(h, LuckUse.hex(e), 20, "curse fills Hex, Luck untouched");
        equal(h, LuckUse.spend(e, 50), 30, "spend takes only what there is");
        equal(h, LuckUse.luck(e), 0, "Luck spent");
        equal(h, LuckUse.cleanse(e, 5), 5, "cleanse washes Hex off");
        equal(h, LuckUse.hex(e), 15, "Hex after cleanse");
        bars(e, 4, 0);
        LuckUse.pay(e, 10);
        equal(h, LuckUse.luck(e), 0, "pay uses Luck first");
        equal(h, LuckUse.hex(e), 6, "and the rest becomes Hex");
        bars(e, 120, 0);
        equal(h, LuckUse.spendSmall(e, 1), 0, "a small fortune is free at Luck 100+");
        equal(h, LuckUse.luck(e), 120, "Luck stays full");
        bars(e, 50, 0);
        equal(h, LuckUse.spendSmall(e, 1), 1, "below 100 it costs");
        bars(e, 10, 10);
        LuckUse.spendRoll(e, 6);
        equal(h, LuckUse.luck(e), 7, "Netherite spends 3 Luck");
        LuckUse.spendRoll(e, 0);
        equal(h, LuckUse.hex(e), 7, "Wood spends 3 Hex");
        LuckUse.spendRoll(e, 3);
        equal(h, LuckUse.luck(e) + LuckUse.hex(e), 14, "Gold spends nothing");
        h.succeed();
    }

    /** status/Luck still reads Luck - Hex, and its signed add fills the side its sign points to. */
    private static void oldLuckApi(GameTestHelper h) {
        LivingEntity e = pig(h);
        Luck.add(e, 25); Luck.add(e, -10);
        equal(h, LuckUse.luck(e), 25, "+ fills Luck");
        equal(h, LuckUse.hex(e), 10, "- fills Hex (they no longer cancel)");
        equal(h, Luck.balance(e), 15, "balance = Luck - Hex");
        Luck.bestow(e, e, -40);
        equal(h, LuckUse.hex(e), 50, "a self-curse fills Hex");
        h.succeed();
    }

    /** The Snake's Wheel reads Luck - Hex: past 100 net it always leaves Gold, on the side the net points to. */
    private static void fateWheelBars(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5)); p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, Fate.PATHWAY); SoulCore.setSequence(p, 9); SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        for (int i = 0; i < 20; i++) {
            bars(p, 160, 20);                                    // net 140
            Fate.spin(p);
            h.assertTrue(Fate.peek(p).ordinal() > WheelTier.GOLD.ordinal(), "net +140 always lands lucky, got " + Fate.peek(p));
            h.assertTrue(LuckUse.luck(p) < 160 && LuckUse.hex(p) == 20, "a lucky roll spends Luck, not Hex");
            bars(p, 20, 160);                                    // net -140
            Fate.spin(p);
            h.assertTrue(Fate.peek(p).ordinal() < WheelTier.GOLD.ordinal(), "net -140 always lands unlucky, got " + Fate.peek(p));
            h.assertTrue(LuckUse.hex(p) < 160 && LuckUse.luck(p) == 20, "an unlucky roll spends Hex, not Luck");
        }
        bars(p, 80, 80);
        Fate.spin(p);
        h.assertTrue(Fate.peek(p) == WheelTier.GOLD, "Luck and Hex equal: the Wheel stays Gold");
        h.succeed();
    }

    /** Hex makes Misfortune's mishaps likelier, Luck rarer. */
    private static void mishapOdds(GameTestHelper h) {
        LivingEntity e = pig(h);
        equal(h, LuckUse.mishapOdds(e), 1, "no bars: unchanged");
        bars(e, 0, 200);
        equal(h, LuckUse.mishapOdds(e), 2, "full Hex doubles mishaps");
        bars(e, 200, 0);
        equal(h, LuckUse.mishapOdds(e), .5, "full Luck halves them");
        equal(h, LuckUse.goodOdds(e), 1.5, "and helps its own lucky rolls");
        h.succeed();
    }

    /** A magnified fate that lands leaves Hex on its target. */
    private static void magnifiedFate(GameTestHelper h) {
        LivingEntity e = pig(h);
        String what = MagnifiedFates.befall(e, e, h.getLevel());
        h.assertTrue(what != null && !what.equals(MagnifiedFates.SHRUGGED), "no Luck: it cannot be shrugged off");
        equal(h, LuckUse.hex(e), MagnifiedFates.HEX_LEFT, "it leaves Hex behind");
        h.succeed();
    }

    /** A full cleanse washes Misfortune, the Misfortune bar and Hex off, and leaves Luck and Fortune alone. */
    private static void purify(GameTestHelper h) {
        LivingEntity e = pig(h);
        bars(e, 40, 70);
        FortuneBars.set(e, Bar.FORTUNE, 30);
        Misfortune.add(e, (LivingEntity) null, 3, 10, 400);
        h.assertTrue(Misfortune.level(e) == 3 && LuckUse.misfortune(e) > 0, "the curse filled the Misfortune bar");
        LuckUse.purify(e);
        h.assertTrue(Misfortune.level(e) == 0, "Misfortune gone");
        equal(h, LuckUse.misfortune(e), 0, "Misfortune bar emptied");
        equal(h, LuckUse.hex(e), 0, "Hex washed off");
        equal(h, LuckUse.luck(e), 40, "Luck kept");
        equal(h, LuckUse.fortune(e), 30, "Fortune kept");
        h.succeed();
    }
}
