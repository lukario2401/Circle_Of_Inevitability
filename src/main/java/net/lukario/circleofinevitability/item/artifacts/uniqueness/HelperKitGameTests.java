package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.RedPriest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the shared test kit (combat/TestKit, UniquenessTestKit) and the Wielder shortcuts (every,
 * ready, randomly, hurt, killOutright). Named artifact_helpers_*, so -PartifactTests runs them.
 */
public final class HelperKitGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_test_kit", () -> HelperKitGameTests::testKit);
        FUNCTIONS.register("artifact_helpers_every", () -> HelperKitGameTests::every);
        FUNCTIONS.register("artifact_helpers_ready", () -> HelperKitGameTests::ready);
        FUNCTIONS.register("artifact_helpers_randomly", () -> HelperKitGameTests::randomly);
        FUNCTIONS.register("artifact_helpers_hurt", () -> HelperKitGameTests::hurt);
    }
    private HelperKitGameTests() {}

    private static final Uniqueness U = RedPriest.UNIQUENESS;

    /** The test player, its builder options, a dummy and a block put back afterwards. */
    private static void testKit(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "kit-test");
        h.assertTrue(!p.isCreative() && !p.isSpectator(), "The usual test player is in survival");
        h.assertTrue(p.isNoGravity(), "The usual test player floats");
        h.assertTrue(p.position().distanceTo(h.absoluteVec(new Vec3(1.5, 1, .5))) < .01, "It stands at (1.5, 1, 0.5)");
        ServerPlayer q = TestKit.player(h).namePrefix("kit-").at(.5, 1, 1.5).gravity().mode(GameType.CREATIVE).spawn();
        h.assertTrue(!q.isNoGravity() && q.isCreative(), "The builder's options are kept");
        h.assertTrue(q.getGameProfile().name().startsWith("kit-") && q.getGameProfile().name().length() == 10,
                "namePrefix adds six characters");

        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 15);
        h.assertTrue(husk.isNoAi() && TestKit.near(husk.getMaxHealth(), 40) && TestKit.near(husk.getHealth(), 15),
                "A dummy has no AI and the health it was given");

        TestKit.setBlock(h, new BlockPos(2, 1, 2), Blocks.STONE.defaultBlockState());
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 1, 2))).is(Blocks.STONE), "setBlock sets the block");

        ServerPlayer bearer = UniquenessTestKit.bearer(h, U, UniquenessTestKit.Hold.HAND, "kit-bearer");
        h.assertTrue(!UniquenessTestKit.carried(bearer, U).isEmpty(), "A bearer carries the uniqueness");
        h.assertTrue(UniquenessTestKit.wielder(bearer, U).carried(), "Its Wielder sees it carried");
        h.succeed();
    }

    /** every(key, 3): false, false, true, and again. */
    private static void every(GameTestHelper h) {
        Wielder w = UniquenessTestKit.wielder(TestKit.player(h, "every-test"), U);
        String key = "helpers_test_every";
        boolean[] seen = new boolean[6];
        for (int i = 0; i < 6; i++) seen[i] = w.every(key, 3);
        h.assertTrue(!seen[0] && !seen[1] && seen[2] && !seen[3] && !seen[4] && seen[5], "every(3) answers on each third call");
        w.every(key, 3);
        w.resetEvery(key);
        h.assertTrue(!w.every(key, 3) && !w.every(key, 3) && w.every(key, 3), "resetEvery starts the count over");
        h.assertTrue(w.every("helpers_test_every_one", 1), "every(1) answers each call");
        h.succeed();
    }

    /** ready(key, ticks): true once, then false until the time passes. */
    private static void ready(GameTestHelper h) {
        Wielder w = UniquenessTestKit.wielder(TestKit.player(h, "ready-test"), U);
        String key = "helpers_test_ready";
        h.assertTrue(w.isReady(key) && w.cooldownLeft(key) == 0, "An unused cooldown is ready");
        h.assertTrue(w.ready(key, 100), "The first ready() goes off");
        h.assertTrue(!w.ready(key, 100) && !w.isReady(key), "It waits after that");
        h.assertTrue(w.cooldownLeft(key) > 90 && w.cooldownLeft(key) <= 100, "About 100 ticks are left");
        w.state().putLong(key, w.level().getGameTime());
        h.assertTrue(w.ready(key, 100), "Once the time has passed it goes off again");
        h.succeed();
    }

    /** randomly(key, min, max): the first call only draws a wait; it answers when the wait is over. */
    private static void randomly(GameTestHelper h) {
        Wielder w = UniquenessTestKit.wielder(TestKit.player(h, "random-test"), U);
        String key = "helpers_test_random";
        long now = w.level().getGameTime();
        h.assertTrue(!w.randomly(key, 5, 10), "The first call draws a wait and does not answer");
        long next = w.state().getLongOr(key, 0L);
        h.assertTrue(next >= now + 5 * 20 && next <= now + 10 * 20, "The wait is 5 to 10 seconds");
        h.assertTrue(!w.randomly(key, 5, 10), "It does not answer before the wait is over");
        w.state().putLong(key, now);
        h.assertTrue(w.randomly(key, 5, 10), "It answers when the wait is over");
        h.assertTrue(w.state().getLongOr(key, 0L) >= now + 5 * 20, "...and draws the next wait");
        w.resetRandomly(key);
        h.assertTrue(!w.randomly(key, 5, 10), "resetRandomly starts over with a new wait");
        h.succeed();
    }

    /** hurt(x) goes through the hurt cooldown; killOutright kills. */
    private static void hurt(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hurt-test");
        Wielder w = UniquenessTestKit.wielder(p, U);
        float before = p.getHealth();
        h.assertTrue(w.hurt(4), "hurt() lands");
        h.assertTrue(w.hurt(4), "A second hurt() at once lands too");
        h.assertTrue(TestKit.near(p.getHealth(), before - 8, .01), "Both took their 4 health");
        w.killOutright();
        h.assertTrue(!p.isAlive(), "killOutright kills");
        h.succeed();
    }
}
