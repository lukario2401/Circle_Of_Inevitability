package net.lukario.circleofinevitability.item.spirit;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.effects.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The max spirituality potions: the bigger bar, what happens when it runs out, and digestion staying the same. */
public final class SpiritBoostGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("spirit_boost_max", () -> SpiritBoostGameTests::max);
        FUNCTIONS.register("spirit_boost_runs_out", () -> SpiritBoostGameTests::runsOut);
        FUNCTIONS.register("spirit_boost_digestion", () -> SpiritBoostGameTests::digestion);
    }
    private SpiritBoostGameTests() {}

    private static final float OWN = Beyonder.maxSpirituality(9);

    private static void drink(ServerPlayer p, int tier) {
        ItemStack potion = new ItemStack(SpiritBoost.MAX_POTIONS.get(tier - 1).get());
        potion.getItem().finishUsingItem(potion, p.level(), p);
    }

    private static void near(GameTestHelper h, float is, float expected, String what) {
        h.assertTrue(Math.abs(is - expected) < 0.01f, what + ": " + is + " instead of " + expected);
    }

    private static void max(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spirit-boost-max");
        near(h, Beyonder.maxSpirituality(p), OWN, "No potion");
        float[] expected = {1.25f, 1.5f, 2f, 2.5f, 3f};
        for (int tier = 1; tier <= 5; tier++) {
            drink(p, tier);
            near(h, Beyonder.maxSpirituality(p), OWN * expected[tier - 1], "Tier " + tier);
        }
        drink(p, 1);
        near(h, Beyonder.maxSpirituality(p), OWN * 3f, "A weaker potion does not replace a stronger one");
        SoulCore.setSpiritualityQuietly(p, OWN * 10f);
        near(h, SoulCore.getSpirituality(p), OWN * 3f, "The whole bigger bar can be filled");
        near(h, SpiritBoost.multiplier(p), 1f, "Recovery is not touched");
        h.succeed();
    }

    private static void runsOut(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spirit-boost-ends");
        drink(p, 5);
        SoulCore.setSpiritualityQuietly(p, OWN * 3f);
        float digestion = SoulCore.getDigestion(p);
        p.removeEffect(ModEffects.SPIRITUAL_VESSEL.getHolder().orElseThrow());
        near(h, SoulCore.getSpirituality(p), OWN, "What no longer fits is gone");
        SoulCore.setSpirituality(p, SoulCore.getSpirituality(p) + 1f);       // a recovery tick
        near(h, SoulCore.getDigestion(p), digestion, "The loss is not spirituality spent");
        drink(p, 5);
        near(h, SoulCore.getSpirituality(p), OWN, "The next potion does not bring it back");
        h.succeed();
    }

    private static void digestion(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spirit-boost-digest");
        SoulCore.setSpiritualityQuietly(p, OWN);
        SoulCore.setDigestion(p, 0f);
        SoulCore.setSpirituality(p, OWN - 10f);
        float plain = SoulCore.getDigestion(p);
        h.assertTrue(plain > 0f, "Spending digests");
        drink(p, 5);
        SoulCore.setDigestion(p, 0f);
        SoulCore.setSpirituality(p, OWN - 20f);
        near(h, SoulCore.getDigestion(p) * 1000f, plain * 1000f, "The same price digests as much with the potion");
        h.succeed();
    }
}
