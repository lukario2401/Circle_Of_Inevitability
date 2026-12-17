package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.KillMemory;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for part 8 of the Fool: Historical Projection, Historical Borrowing and Gray Fog (Sequence 3). The
 * wielder wears the Fool's mask at Odd. The shared helpers under them have their own tests
 * (combat/FleeingAndKillMemoryGameTests). Named fool_*, so -PfoolTests runs them.
 */
public final class FoolHistoryGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fool_history_gate", () -> FoolHistoryGameTests::gate);
        FUNCTIONS.register("fool_historical_projection", () -> FoolHistoryGameTests::projection);
        FUNCTIONS.register("fool_historical_borrowing", () -> FoolHistoryGameTests::borrowing);
        FUNCTIONS.register("fool_gray_fog", () -> FoolHistoryGameTests::grayFog);
    }

    private FoolHistoryGameTests() {}

    private static final Uniqueness MASK = Fool.UNIQUENESS;

    /** A player wearing the mask, at Odd (Sequence 6-3 awake). */
    private static ServerPlayer wearer(GameTestHelper h, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, MASK, UniquenessTestKit.Hold.WORN, name);
        MASK.setCorruption(p, StandardMeter.from(Fool.ODD));
        h.addCleanup(ok -> MASK.reset(p));
        return p;
    }

    /** The three are on the mask, sleep while it is Composed and wake at Odd. */
    private static void gate(GameTestHelper h) {
        h.assertTrue(UniquenessTestKit.boon(MASK, FoolHistoricalProjection.class) == FoolHistoricalProjection.BOON
                && UniquenessTestKit.boon(MASK, FoolHistoricalBorrowing.class) == FoolHistoricalBorrowing.BOON
                && UniquenessTestKit.boon(MASK, FoolGrayFog.class) == FoolGrayFog.BOON, "All three are wired on the mask");
        ServerPlayer p = UniquenessTestKit.bearer(h, MASK, UniquenessTestKit.Hold.WORN, "fool-history-gate");
        Wielder composed = UniquenessTestKit.wielder(p, MASK);
        h.assertTrue(!FoolHistoricalProjection.BOON.worksFor(composed) && !FoolHistoricalBorrowing.BOON.worksFor(composed)
                && !FoolGrayFog.BOON.worksFor(composed), "Composed: Sequence 3 sleeps");
        MASK.setCorruption(p, StandardMeter.from(Fool.ODD));
        Wielder odd = UniquenessTestKit.wielder(p, MASK);
        h.assertTrue(FoolHistoricalProjection.BOON.worksFor(odd) && FoolHistoricalBorrowing.BOON.worksFor(odd)
                && FoolGrayFog.BOON.worksFor(odd), "Odd: Sequence 3 works");
        MASK.reset(p);
        h.succeed();
    }

    /** A copy of a remembered kill steps out beside them and fights for its full time; with no kills nothing comes. */
    private static void projection(GameTestHelper h) {
        for (int x = 0; x < 3; x++)
            for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        ServerPlayer p = wearer(h, "fool-projection");
        p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
        KillMemory.forget(p);
        h.addCleanup(ok -> KillMemory.forget(p));
        h.assertTrue(FoolHistoricalProjection.project(p, null) == null, "No kills remembered: nothing comes");
        KillMemory.remember(p, TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 0)));
        Mob foe = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        Mob shade = FoolHistoricalProjection.project(p, foe);
        h.assertTrue(shade != null && Projection.is(shade) && shade.getType() == EntityTypes.ZOMBIE, "A zombie projection comes");
        h.addCleanup(ok -> shade.discard());
        h.assertTrue(Projection.of(p).contains(shade), "It is theirs");
        h.assertTrue(Projection.ticksLeft(shade) > FoolHistoricalProjection.LASTS_TICKS - 5, "It lasts its full time");
        h.succeed();
    }

    /** Under a quarter of their health they get back what they had; at half nothing; then it waits. */
    private static void borrowing(GameTestHelper h) {
        ServerPlayer p = wearer(h, "fool-borrowing");
        p.setHealth(p.getMaxHealth());
        History.forget(p);
        History.write(p);                                          // test players are not ticked by a connection:
        h.runAfterDelay(1, () -> History.write(p));                // write the record (even ticks only) by hand
        h.runAfterDelay(History.EVERY * 3, () -> {                 // the record has written them at full health
            Wielder w = UniquenessTestKit.wielder(p, MASK);
            w.state().remove(FoolHistoricalBorrowing.READY);
            p.setHealth(10f);
            h.assertTrue(!FoolHistoricalBorrowing.borrow(p, w.state()), "At half health it does nothing");
            p.setHealth(3f);
            FoolHistoricalBorrowing.BOON.second(w);
            h.assertTrue(p.getHealth() > p.getMaxHealth() - .5f, "Under a quarter they have the health they had back (" + p.getHealth() + ")");
            p.setHealth(3f);
            h.assertTrue(!FoolHistoricalBorrowing.borrow(p, w.state()), "Then it waits");
            h.assertTrue(w.cooldownLeft(FoolHistoricalBorrowing.READY) > FoolHistoricalBorrowing.COOLDOWN_TICKS - 20, "for its cooldown");
            h.succeed();
        });
    }

    /** The fog rolls out: what hunted them forgets them and leaves them be. */
    private static void grayFog(GameTestHelper h) {
        ServerPlayer p = wearer(h, "fool-gray-fog");
        p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, -2));
        zombie.setTarget(p);
        h.assertTrue(FoolGrayFog.release(p) == 1, "One hunter lost them");
        h.assertTrue(zombie.getTarget() == null && !LoseTrack.isTargeting(zombie, p), "The zombie no longer targets them");
        h.assertTrue(LoseTrack.ignoring(zombie, p), "and leaves them be for a while");
        h.succeed();
    }
}
