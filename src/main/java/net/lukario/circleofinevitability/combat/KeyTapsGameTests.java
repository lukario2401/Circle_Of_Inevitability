package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraftforge.registries.DeferredRegister;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Real-server checks for two shared helpers the Hanged Man's glove brought: KeyTaps (single and double taps of one key)
 * and Marionette.guard (a marionette that stays by its master and only fights what threatens them). Named
 * artifact_helpers_*, so -PartifactTests runs them; each has a test_instance JSON named after it.
 */
public final class KeyTapsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_key_taps_single", () -> KeyTapsGameTests::single);
        FUNCTIONS.register("artifact_helpers_key_taps_double", () -> KeyTapsGameTests::twice);
        FUNCTIONS.register("artifact_helpers_marionette_guard", () -> KeyTapsGameTests::guard);
    }

    private KeyTapsGameTests() {}

    /** One tap: nothing at once, the single action once the window has passed, never the double one. */
    private static void single(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "taps-single");
        AtomicInteger singles = new AtomicInteger(), doubles = new AtomicInteger();
        boolean second = KeyTaps.tap(p, "test_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
        h.assertTrue(!second, "A first tap is not a double tap");
        h.assertTrue(singles.get() == 0, "The single action waits for the window");
        h.assertTrue(KeyTaps.waiting(p, "test_key") && !KeyTaps.waiting(p, "other_key"), "The tap waits, for its own key only");
        h.runAfterDelay(KeyTaps.WINDOW + 3, () -> {
            h.assertTrue(singles.get() == 1, "The single action ran once the window passed");
            h.assertTrue(doubles.get() == 0, "The double action never ran");
            h.assertTrue(!KeyTaps.waiting(p, "test_key"), "Nothing waits any more");

            AtomicInteger now = new AtomicInteger();
            KeyTaps.tapNow(p, "now_key", KeyTaps.WINDOW, now::incrementAndGet, doubles::incrementAndGet);
            h.assertTrue(now.get() == 1, "tapNow runs its single action at once");
            KeyTaps.tap(p, "cancel_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
            KeyTaps.cancel(p);
            h.runAfterDelay(KeyTaps.WINDOW + 3, () -> {
                h.assertTrue(singles.get() == 1, "A cancelled tap never runs its single action");
                h.succeed();
            });
        });
    }

    /** Two quick taps: the double action at once, the single never; a third tap starts over; two keys never pair. */
    private static void twice(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "taps-double");
        AtomicInteger singles = new AtomicInteger(), doubles = new AtomicInteger();
        KeyTaps.tap(p, "test_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
        boolean second = KeyTaps.tap(p, "test_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
        h.assertTrue(second && doubles.get() == 1, "The second tap ran the double action at once");
        boolean third = KeyTaps.tap(p, "test_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
        h.assertTrue(!third, "A third tap is a first tap again");
        KeyTaps.cancel(p);

        KeyTaps.tap(p, "a_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
        boolean other = KeyTaps.tap(p, "b_key", KeyTaps.WINDOW, singles::incrementAndGet, doubles::incrementAndGet);
        h.assertTrue(!other, "Taps of two different keys never pair");
        h.runAfterDelay(KeyTaps.WINDOW + 3, () -> {
            h.assertTrue(doubles.get() == 1, "Only the one pair ran the double action");
            h.assertTrue(singles.get() == 1, "Only the last lone tap (b_key) ran its single action");
            h.succeed();
        });
    }

    /**
     * A marionette set to guard ignores the nearest monster that a free one goes after, turns on whatever hit its
     * master, and guard(mob, 0) sets it free again.
     */
    private static void guard(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "guard-master");
        Zombie guard = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2));
        h.assertTrue(Marionette.summon(guard, p, 400), "The zombie is summoned for the player");
        h.assertTrue(!Marionette.isGuarding(guard) && Marionette.guardRadius(guard) == 0, "A new marionette fights freely");
        h.assertTrue(Marionette.guard(guard, 4), "It is told to guard");
        h.assertTrue(Marionette.isGuarding(guard) && TestKit.near(Marionette.guardRadius(guard), 4), "It guards within 4 blocks");
        h.assertTrue(!Marionette.guard(husk, 4), "Something that is no marionette cannot be told to guard");

        h.runAfterDelay(25, () -> {
            h.assertTrue(guard.getTarget() != husk, "A guard leaves a monster alone that threatens nobody");
            p.setLastHurtByMob(husk);
            h.runAfterDelay(25, () -> {
                h.assertTrue(guard.getTarget() == husk, "A guard goes after whatever hit its master");
                Marionette.guard(guard, 0);
                h.assertTrue(!Marionette.isGuarding(guard), "guard(mob, 0) sets it free");
                h.succeed();
            });
        });
    }
}
