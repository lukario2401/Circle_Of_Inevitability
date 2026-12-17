package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for Spirit Body Threads (FoolMarionettes): who can be taken, how hard the threads slow, taking a
 * marionette and the cap of MAX, and the accessor part 5 reads. Named artifact_fool_*, so -PartifactTests runs them.
 * They need no Fool mask: the rules are static and the boon is a thin layer over them.
 */
public final class FoolMarionettesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_fool_threads_rules", () -> FoolMarionettesGameTests::rules);
        FUNCTIONS.register("artifact_fool_threads_slow", () -> FoolMarionettesGameTests::slow);
        FUNCTIONS.register("artifact_fool_threads_claim", () -> FoolMarionettesGameTests::claim);
        FUNCTIONS.register("artifact_fool_threads_spread", () -> FoolMarionettesGameTests::spread);
    }

    private FoolMarionettesGameTests() {}

    private static Husk husk(GameTestHelper h, int x, int z) {
        return TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(x, 1, z));
    }

    /** Mobs can be taken; players, someone's marionette and great beings cannot; nobody is working without the mask. */
    private static void rules(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "fool-rules");
        ServerPlayer other = TestKit.player(h, "fool-rules-2");
        Husk free = husk(h, 1, 1), taken = husk(h, 2, 1), great = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(0, 1, 2), 400, 400);
        h.addCleanup(ok -> Marionette.release(taken));
        Marionette.control(taken, other, 600);

        h.assertTrue(FoolMarionettes.canTake(p, free), "An ordinary mob can be taken");
        h.assertTrue(!FoolMarionettes.canTake(p, other), "A player has no threads to take");
        h.assertTrue(!FoolMarionettes.canTake(p, taken), "Someone's marionette cannot be taken");
        h.assertTrue(!FoolMarionettes.canTake(p, great), "A great being (boss health) cannot be taken");
        h.assertTrue(!FoolMarionettes.canTake(free, taken), "Only a player holds threads");
        h.assertTrue(!FoolMarionettes.working(p), "Without the Fool the threads do not work");
        h.assertTrue(FoolMarionettes.THREAD_HOLD.tighten(p, free) == 0, "Without the Fool a hit tightens nothing");
        h.succeed();
    }

    /** Each stack slows more; from TAUT_FROM the mob is weakened too. */
    private static void slow(GameTestHelper h) {
        Husk loose = husk(h, 1, 1), taut = husk(h, 2, 1);
        FoolMarionettes.slow(loose, 2);
        FoolMarionettes.slow(taut, FoolMarionettes.MAX_TENSION);
        MobEffectInstance looseSlow = loose.getEffect(MobEffects.SLOWNESS), tautSlow = taut.getEffect(MobEffects.SLOWNESS);
        h.assertTrue(looseSlow != null && looseSlow.getAmplifier() == 1, "Two stacks: Slowness II");
        h.assertTrue(loose.getEffect(MobEffects.WEAKNESS) == null, "Below TAUT_FROM: no Weakness");
        h.assertTrue(tautSlow != null && tautSlow.getAmplifier() == FoolMarionettes.MAX_TENSION - 1, "Full stacks: the strongest Slowness");
        MobEffectInstance weak = taut.getEffect(MobEffects.WEAKNESS);
        h.assertTrue(weak != null && weak.getAmplifier() == FoolMarionettes.MAX_TENSION - FoolMarionettes.TAUT_FROM, "Taut: Weakness too");
        h.succeed();
    }

    /** A claimed mob is the player's marionette, moves freely, is kept; at MAX no more are taken; of() is nearest first. */
    private static void claim(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "fool-claim", new Vec3(0, 1, 0));
        Husk a = husk(h, 2, 2), b = husk(h, 1, 0), c = husk(h, 0, 2), d = husk(h, 2, 0);
        h.addCleanup(ok -> FoolMarionettes.GROUP.releaseAll(p));
        FoolMarionettes.slow(a, 4);

        h.assertTrue(FoolMarionettes.claim(sl, p, a), "The first is taken");
        h.assertTrue(FoolMarionettes.isMarionetteOf(a, p) && a.getEffect(MobEffects.SLOWNESS) == null
                && a.getEffect(MobEffects.WEAKNESS) == null && a.isPersistenceRequired(), "It is theirs, free to move and kept");
        h.assertTrue(FoolMarionettes.claim(sl, p, b) && FoolMarionettes.claim(sl, p, c), "Up to MAX are taken");
        h.assertTrue(!FoolMarionettes.claim(sl, p, d) && !Marionette.isMarionette(d), "Past MAX none is taken (none let go either)");
        List<net.minecraft.world.entity.Mob> held = FoolMarionettes.of(p);
        h.assertTrue(held.size() == FoolMarionettes.MAX && held.getFirst() == b, "of() lists all MAX, nearest first");
        h.assertTrue(FoolMarionettes.nearest(p, 16) == b && FoolMarionettes.nearest(p, .1) == null, "nearest honours the range");
        h.assertTrue(!FoolMarionettes.canTake(p, a), "A marionette cannot be threaded again");
        h.succeed();
    }

    /** A marionette's hits build the threads up; at SPREAD_AT the mob is taken; past MAX none is. */
    private static void spread(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.bearer(h, Fool.UNIQUENESS,
                net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold.WORN, "fool-spread");
        p.setPos(h.absoluteVec(new Vec3(0, 1, 0)));
        Husk a = husk(h, 2, 2), b = husk(h, 1, 0), c = husk(h, 0, 2), d = husk(h, 2, 0);
        h.addCleanup(ok -> {
            FoolMarionettes.GROUP.releaseAll(p);
            FoolMarionettes.THREAD_HOLD.letGoAll(p);
            Fool.UNIQUENESS.reset(p);
        });
        h.assertTrue(FoolMarionettes.working(p), "The mask is worn: the threads work");
        h.assertTrue(FoolMarionettes.claim(sl, p, a), "The first is taken by hand");
        for (int i = 1; i < FoolMarionettes.SPREAD_AT; i++)
            h.assertTrue(!FoolMarionettes.spreads(sl, p, a, b) && !Marionette.isMarionette(b), "Hit " + i + " only tightens");
        h.assertTrue(FoolMarionettes.THREAD_HOLD.stacks(b) == FoolMarionettes.SPREAD_AT - 1, "The stacks built up");
        h.assertTrue(FoolMarionettes.spreads(sl, p, a, b) && FoolMarionettes.isMarionetteOf(b, p), "Hit " + FoolMarionettes.SPREAD_AT + " takes it");
        hitUntilTaken(sl, p, b, c);
        h.assertTrue(FoolMarionettes.isMarionetteOf(c, p), "And that one's hits take the next");
        for (int i = 0; i < FoolMarionettes.SPREAD_AT + 1; i++) FoolMarionettes.spreads(sl, p, a, d);
        h.assertTrue(!Marionette.isMarionette(d), "Past MAX none is taken");
        h.succeed();
    }

    private static void hitUntilTaken(ServerLevel sl, ServerPlayer p, Husk from, Husk to) {
        for (int i = 0; i < FoolMarionettes.SPREAD_AT; i++) FoolMarionettes.spreads(sl, p, from, to);
    }
}
