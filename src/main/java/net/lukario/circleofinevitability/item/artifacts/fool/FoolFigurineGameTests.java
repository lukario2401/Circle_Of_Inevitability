package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.RedPriest;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the Fool's Paper Figurine Substitute and Marionette Interchange. The boons are called
 * directly with a Wielder of another uniqueness (the Red Priest), so they do not wait on the Fool's item: what is
 * checked is what the save does, not its Sequence gate. Named artifact_fool_*, so -PartifactTests runs them.
 */
public final class FoolFigurineGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_fool_figurine_saves", () -> FoolFigurineGameTests::figurineSaves);
        FUNCTIONS.register("artifact_fool_figurine_runs_out", () -> FoolFigurineGameTests::figurineRunsOut);
        FUNCTIONS.register("artifact_fool_figurine_needs_paper", () -> FoolFigurineGameTests::figurineNeedsPaper);
        FUNCTIONS.register("artifact_fool_interchange_swaps", () -> FoolFigurineGameTests::interchangeSwaps);
        FUNCTIONS.register("artifact_fool_interchange_waits", () -> FoolFigurineGameTests::interchangeWaits);
    }
    private FoolFigurineGameTests() {}

    private static final Uniqueness U = RedPriest.UNIQUENESS;

    /** A test player with a stone floor under the whole test, its figurines full and its blow forgotten. */
    private static ServerPlayer player(GameTestHelper h, String name) {
        for (int x = 0; x < 3; x++)
            for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        ServerPlayer p = TestKit.player(h, name);
        DeathSaves.forget(p.getUUID());
        FoolFigurine.charges(UniquenessTestKit.wielder(p, U)).refill();
        return p;
    }

    private static int paper(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(Items.PAPER)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    /** A killing blow: one paper and one figurine spent, health back to before the blow. */
    private static void figurineSaves(GameTestHelper h) {
        ServerPlayer p = player(h, "fool-figurine");
        ServerLevel sl = h.getLevel();
        p.getInventory().add(new ItemStack(Items.PAPER, 4));
        Wielder w = UniquenessTestKit.wielder(p, U);
        DeathSaves.noteBlow(p, 12f, 40f);
        p.setHealth(0f);
        h.assertTrue(FoolFigurine.BOON.savesFromDeath(w, sl.damageSources().generic()), "The figurine takes the blow");
        h.assertTrue(TestKit.near(p.getHealth(), 12f), "Health is what it was before the blow");
        h.assertTrue(paper(p) == (FoolState.NEEDS_PAPER ? 3 : 4), "Paper burned only if the mask needs it");
        h.assertTrue(FoolFigurine.charges(w).left() == FoolFigurine.MAX_CHARGES - 1, "One figurine spent");
        h.assertTrue(DeathSaves.inGrace(p), "A short grace follows");
        h.assertTrue(!FoolFigurine.BOON.savesFromDeath(w, sl.damageSources().genericKill()), "/kill is not caught");
        h.succeed();
    }

    /** Three in a row, then none until one comes back. */
    private static void figurineRunsOut(GameTestHelper h) {
        ServerPlayer p = player(h, "fool-runs-out");
        ServerLevel sl = h.getLevel();
        p.getInventory().add(new ItemStack(Items.PAPER, 10));
        Wielder w = UniquenessTestKit.wielder(p, U);
        for (int i = 0; i < FoolFigurine.MAX_CHARGES; i++) {
            DeathSaves.endGrace(p);
            h.assertTrue(FoolFigurine.BOON.savesFromDeath(w, sl.damageSources().generic()), "Figurine " + (i + 1) + " saves");
        }
        h.assertTrue(!FoolFigurine.ready(w), "None ready after three");
        h.assertTrue(!FoolFigurine.BOON.savesFromDeath(w, sl.damageSources().generic()), "The fourth blow is not caught");
        h.assertTrue(paper(p) == (FoolState.NEEDS_PAPER ? 10 - FoolFigurine.MAX_CHARGES : 10), "Only the figurines that saved burned paper (none: no paper needed)");
        h.succeed();
    }

    /** No paper: a figurine only if the mask no longer needs paper (FoolState.NEEDS_PAPER, off since 2026-12-17). */
    private static void figurineNeedsPaper(GameTestHelper h) {
        ServerPlayer p = player(h, "fool-no-paper");
        Wielder w = UniquenessTestKit.wielder(p, U);
        h.assertTrue(FoolFigurine.ready(w) == !FoolState.NEEDS_PAPER, "Ready without paper exactly when none is needed");
        if (FoolState.NEEDS_PAPER) {
            h.assertTrue(!FoolFigurine.BOON.savesFromDeath(w, h.getLevel().damageSources().generic()), "No save without paper");
            h.assertTrue(FoolFigurine.charges(w).full(), "Nothing spent");
        }
        h.succeed();
    }

    /** No figurine ready: the wearer and their marionette trade places and it takes the blow. */
    private static void interchangeSwaps(GameTestHelper h) {
        ServerPlayer p = player(h, "fool-interchange");
        ServerLevel sl = h.getLevel();
        Mob puppet = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 100, 100);
        h.assertTrue(FoolMarionettes.GROUP.take(puppet, p, 20 * 60), "The zombie is the player's thread marionette");
        h.addCleanup(ok -> FoolMarionettes.GROUP.releaseAll(p));
        Wielder w = UniquenessTestKit.wielder(p, U);
        if (!FoolState.NEEDS_PAPER) FoolFigurine.charges(w).empty();      // no paper needed: spend the figurines first
        Vec3 was = p.position();
        Vec3 puppetWas = puppet.position();
        DeathSaves.noteBlow(p, 9f, 30f);
        p.setHealth(0f);
        h.assertTrue(FoolInterchange.BOON.savesFromDeath(w, sl.damageSources().generic()), "The marionette takes the blow");
        h.assertTrue(TestKit.near(p.getHealth(), 9f), "Health is what it was before the blow");
        h.assertTrue(p.position().distanceTo(puppetWas) < 1.5, "The player stands where the marionette was");
        h.assertTrue(puppet.position().distanceTo(was) < 1.5, "The marionette stands where the player was");
        h.assertTrue(puppet.getHealth() < 100f, "The marionette was hurt by the blow");
        h.succeed();
    }

    /** A figurine ready, or no marionette: Interchange lets the blow through. */
    private static void interchangeWaits(GameTestHelper h) {
        ServerPlayer p = player(h, "fool-ic-waits");
        ServerLevel sl = h.getLevel();
        Wielder w = UniquenessTestKit.wielder(p, U);
        h.assertTrue(!FoolInterchange.BOON.savesFromDeath(w, sl.damageSources().generic()), "No marionette: no swap");
        Mob puppet = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 100, 100);
        FoolMarionettes.GROUP.take(puppet, p, 20 * 60);                    // the Fool swaps with thread marionettes
        h.addCleanup(ok -> FoolMarionettes.GROUP.releaseAll(p));
        p.getInventory().add(new ItemStack(Items.PAPER, 1));
        h.assertTrue(!FoolInterchange.BOON.savesFromDeath(w, sl.damageSources().generic()), "A figurine is ready: its turn");
        h.assertTrue(TestKit.near(puppet.getHealth(), 100f), "The marionette was left alone");
        h.succeed();
    }
}
