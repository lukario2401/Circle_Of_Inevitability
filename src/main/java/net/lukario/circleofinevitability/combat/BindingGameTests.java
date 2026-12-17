package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.MarionetteGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Real-server checks for the shared hold (combat/Binding) and capped marionette groups (status/MarionetteGroup).
 * Named artifact_helpers_*, so -PartifactTests runs them.
 */
public final class BindingGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_binding_tighten", () -> BindingGameTests::tighten);
        FUNCTIONS.register("artifact_helpers_binding_complete", () -> BindingGameTests::complete);
        FUNCTIONS.register("artifact_helpers_binding_leash", () -> BindingGameTests::leash);
        FUNCTIONS.register("artifact_helpers_marionette_group", () -> BindingGameTests::group);
    }

    private BindingGameTests() {}

    /** What the test bindings reported: "tighten 2", "loosen 1", "slip LEASH", "complete". */
    private static final List<String> EVENTS = new CopyOnWriteArrayList<>();

    /** Clears one binding's events only: the tests run side by side and share EVENTS. */
    private static void forget(String name) {
        EVENTS.removeIf(event -> event.startsWith(name + " "));
    }

    private static Binding testBinding(String name, int quietTicks, double leash) {
        return Binding.of(name).maxStacks(3).quietTicks(quietTicks).leash(leash)
                .canBind((holder, target) -> target instanceof Mob && !target.hasCustomName())
                .onTighten((sl, holder, target, stacks) -> EVENTS.add(name + " tighten " + stacks))
                .onLoosen((sl, holder, target, stacks) -> EVENTS.add(name + " loosen " + stacks))
                .onSlip((sl, holder, target, why) -> EVENTS.add(name + " slip " + why))
                .onComplete((sl, holder, target) -> EVENTS.add(name + " complete"));
    }

    private static final Binding TIGHTEN = testBinding("test_tighten", 20 * 60, 32);
    private static final Binding COMPLETE = testBinding("test_complete", 10, 32);
    private static final Binding LEASH = testBinding("test_leash", 20 * 60, 4);

    private static Husk husk(GameTestHelper h, int x, int z) {
        return TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(x, 1, z));
    }

    /** Stacks build to the cap, one holder at a time, canBind refuses, someone else's hit loosens, letGo slips. */
    private static void tighten(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "bind-holder");
        ServerPlayer other = TestKit.player(h, "bind-other");
        Husk target = husk(h, 1, 1), named = husk(h, 2, 1), attacker = husk(h, 0, 1);
        named.setCustomName(net.minecraft.network.chat.Component.literal("Spared"));
        forget("test_tighten");

        h.assertTrue(TIGHTEN.tighten(p, target) == 1 && TIGHTEN.tighten(p, target) == 2, "Each hit adds a stack");
        TIGHTEN.tighten(p, target);
        h.assertTrue(TIGHTEN.tighten(p, target) == 3 && TIGHTEN.stacks(target) == 3, "Stacks stop at maxStacks");
        h.assertTrue(TIGHTEN.tighten(other, target) == 0 && TIGHTEN.holds(p, target) && !TIGHTEN.holds(other, target),
                "A target already held refuses another holder");
        h.assertTrue(TIGHTEN.tighten(p, named) == 0 && TIGHTEN.quietLeft(named) == -1, "canBind refuses");
        h.assertTrue(TIGHTEN.quietLeft(target) > 0, "The quiet clock is running");
        h.assertTrue(TIGHTEN.heldBy(p).equals(List.of(target)), "heldBy lists what the holder holds");

        target.hurtServer(sl, sl.damageSources().mobAttack(attacker), 1f);
        h.assertTrue(TIGHTEN.stacks(target) == 2 && EVENTS.contains("test_tighten loosen 2"), "Someone else's hit loosens a stack");
        target.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
        h.assertTrue(TIGHTEN.stacks(target) == 2, "The holder's own hit does not loosen");

        TIGHTEN.interrupt(target);
        TIGHTEN.interrupt(target);
        h.assertTrue(TIGHTEN.stacks(target) == 0 && EVENTS.contains("test_tighten slip INTERRUPTED"), "At 0 stacks the hold slips");

        TIGHTEN.tighten(p, target);
        TIGHTEN.letGoAll(p);
        h.assertTrue(TIGHTEN.holderOf(target) == null && EVENTS.contains("test_tighten slip LET_GO"), "letGoAll lets go");
        h.succeed();
    }

    /** Once nobody else hurts it for quietTicks, the hold takes effect once and is gone. */
    private static void complete(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "bind-complete");
        Husk target = husk(h, 1, 1);
        forget("test_complete");
        COMPLETE.tighten(p, target);
        h.runAfterDelay(20, () -> {
            h.assertTrue(EVENTS.stream().filter("test_complete complete"::equals).count() == 1, "It took effect once");
            h.assertTrue(COMPLETE.stacks(target) == 0 && COMPLETE.quietLeft(target) == -1, "A finished hold is gone");
            h.succeed();
        });
    }

    /** Further apart than the leash and it slips. */
    private static void leash(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "bind-leash");
        Husk target = husk(h, 1, 1);
        forget("test_leash");
        LEASH.tighten(p, target);
        p.setPos(p.position().add(10, 0, 0));
        h.runAfterDelay(3, () -> {
            h.assertTrue(LEASH.stacks(target) == 0 && EVENTS.contains("test_leash slip LEASH"), "Past the leash it slips");
            h.succeed();
        });
    }

    /** Take up to the cap (one more lets the oldest go), nearest first, nearest in range, releaseAll. */
    private static void group(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "group-owner", new Vec3(0, 1, 0));
        MarionetteGroup group = MarionetteGroup.of("test_group", 2);
        MarionetteGroup otherGroup = MarionetteGroup.of("test_other_group", 3);
        Husk far = husk(h, 2, 2), near = husk(h, 1, 0), third = husk(h, 0, 2), elsewhere = husk(h, 2, 0);
        h.addCleanup(ok -> { group.releaseAll(p); otherGroup.releaseAll(p); });

        h.assertTrue(group.take(far, p, 600) && group.take(near, p, 600), "Two are taken");
        h.assertTrue(group.full(p) && group.room(p) == 0 && group.count(p) == 2, "The group is full at its cap");
        h.assertTrue(group.of(p).getFirst() == near, "of lists nearest first");
        h.assertTrue(group.nearest(p, 16) == near && group.nearest(p, .1) == null, "nearest honours the range");
        h.assertTrue(otherGroup.take(elsewhere, p, 600) && !group.isMember(elsewhere) && otherGroup.isOf(elsewhere, p)
                && group.count(p) == 2, "Another group does not count toward this one");

        group.take(third, p, 600);
        h.assertTrue(group.count(p) == 2 && group.isOf(third, p) && !Marionette.isMarionette(far),
                "One more lets the oldest go");
        group.releaseAll(p);
        h.assertTrue(group.count(p) == 0 && otherGroup.count(p) == 1, "releaseAll lets only this group go");
        h.succeed();
    }
}
