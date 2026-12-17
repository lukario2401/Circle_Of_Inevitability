package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The shared DoorFx, Later.repeat / times / each and SpellFx wobble and jitter helpers, on a real server. */
public final class HelperFxGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_later_repeat", () -> HelperFxGameTests::repeatRunsItsBeats);
        FUNCTIONS.register("artifact_helpers_later_repeat_stops", () -> HelperFxGameTests::repeatStopsWhenTold);
        FUNCTIONS.register("artifact_helpers_later_times_each", () -> HelperFxGameTests::timesAndEach);
        FUNCTIONS.register("artifact_helpers_doorfx", () -> HelperFxGameTests::doorKeys);
        FUNCTIONS.register("artifact_helpers_wobble_jitter", () -> HelperFxGameTests::wobbleAndJitter);
    }

    private HelperFxGameTests() {}

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.01f;
    }

    /** A beat every 3 ticks for 10 ticks: ticks 0, 3, 6 and 9 (the first at once), then the end, once. */
    private static void repeatRunsItsBeats(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        long start = sl.getGameTime();
        List<Integer> ticks = new ArrayList<>();
        List<Long> at = new ArrayList<>();
        int[] ends = {0};
        Later.repeat(sl, 3, 10, tick -> {
            ticks.add(tick);
            at.add(sl.getGameTime() - start);
            return true;
        }, () -> ends[0]++);
        h.assertTrue(ticks.equals(List.of(0)), "The first beat runs at once");
        h.runAfterDelay(20, () -> {
            h.assertTrue(ticks.equals(List.of(0, 3, 6, 9)), "Beats come at ticks 0, 3, 6 and 9, got " + ticks);
            h.assertTrue(at.equals(List.of(0L, 3L, 6L, 9L)), "Each beat runs on its own game tick, got " + at);
            h.assertTrue(ends[0] == 1, "The end runs once, ran " + ends[0]);
            h.succeed();
        });
    }

    /** A beat that answers false stops the repeat, and the end still runs once; an empty repeat only ends. */
    private static void repeatStopsWhenTold(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        List<Integer> ticks = new ArrayList<>();
        int[] ends = {0, 0, 0};
        Later.repeat(sl, 2, 40, tick -> {
            ticks.add(tick);
            return tick < 4;
        }, () -> ends[0]++);
        Later.repeat(sl, 2, 0, tick -> { ends[1] += 100; return true; }, () -> ends[1]++);
        h.assertTrue(ends[1] == 1, "A repeat of 0 ticks runs no beat and ends at once");
        Later.repeat(sl, 0, 3, tick -> { ends[2]++; return true; });       // 'every' below 1 counts as 1
        h.runAfterDelay(20, () -> {
            h.assertTrue(ticks.equals(List.of(0, 2, 4)), "It stops after the beat that says false, got " + ticks);
            h.assertTrue(ends[0] == 1, "The end runs once after a stop, ran " + ends[0]);
            h.assertTrue(ends[2] == 3, "Every 0 ticks beats once a tick, beat " + ends[2]);
            h.succeed();
        });
    }

    /** times: 3 steps from tick 2, 5 apart. each: three items from tick 1, 4 apart, in order. */
    private static void timesAndEach(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        long start = sl.getGameTime();
        List<String> seen = new ArrayList<>();
        Later.times(sl, 2, 5, 3, i -> seen.add("t" + i + "@" + (sl.getGameTime() - start)));
        Later.each(sl, List.of("a", "b", "c"), 1, 4, s -> seen.add(s + "@" + (sl.getGameTime() - start)));
        Later.times(sl, 0, 5, 0, i -> seen.add("never"));
        Later.times(sl, 0, 5, 1, i -> seen.add("now"));
        h.assertTrue(seen.equals(List.of("now")), "A step due at tick 0 runs at once, got " + seen);
        h.runAfterDelay(20, () -> {
            List<String> want = List.of("now", "a@1", "t0@2", "b@5", "t1@7", "c@9", "t2@12");
            h.assertTrue(seen.equals(want), "Steps run on their ticks in order: want " + want + ", got " + seen);
            h.succeed();
        });
    }

    /** A door built the way the Door abilities build theirs has the keys, timing and colors they had by hand. */
    private static void doorKeys(GameTestHelper h) {
        DoorFx door = DoorFx.door(DoorFx.GOLD, 2f).lifetime(30).fade(2, 6).tag("helpers_test_door")
                .grows(0.3f, 4).opens(8, -110f).shuts(20, 26);
        ModelFx frame = door.frame(), leaf = door.leaf();
        h.assertTrue(frame.lifetimeTicks() == 30 && leaf.lifetimeTicks() == 30, "Both parts last 30 ticks");
        h.assertTrue(frame.fadeInTicks() == 2 && frame.fadeOutTicks() == 6 && leaf.fadeInTicks() == 2 && leaf.fadeOutTicks() == 6,
                "Both parts fade in over 2 and out over 6");
        h.assertTrue("helpers_test_door".equals(frame.tagName()) && "helpers_test_door".equals(leaf.tagName()), "Both parts carry the tag");
        h.assertTrue(near(frame.scaleX(), 2f) && near(leaf.scaleX(), 2f), "Both parts are size 2");
        h.assertTrue(frame.tintColor() == DoorFx.GOLD && leaf.tintColor() == DoorFx.LEAF_WHITE, "Gold frame, white leaf");
        h.assertTrue(frame.keys().size() == 2 && leaf.keys().size() == 5,
                "2 keys on the frame and 5 on the leaf, got " + frame.keys().size() + " and " + leaf.keys().size());
        h.assertTrue(near(leaf.poseAt(0).scale(), 0.3f) && near(leaf.poseAt(0).alpha(), 0f), "It starts small and unseen");
        h.assertTrue(near(frame.poseAt(4).scale(), 1f) && near(leaf.poseAt(4).alpha(), 1f) && near(leaf.poseAt(4).yaw(), 0f),
                "Full size and solid by tick 4, the leaf still shut");
        h.assertTrue(near(leaf.poseAt(8).yaw(), -110f) && near(leaf.poseAt(20).yaw(), -110f), "Open by tick 8 and held to tick 20");
        h.assertTrue(near(leaf.poseAt(26).yaw(), 0f) && near(frame.poseAt(26).yaw(), 0f), "Shut again by tick 26; the frame never swings");
        h.assertTrue(near(door.swing(), -110f), "It remembers how far it swung");

        DoorFx open = DoorFx.door(DoorFx.GOLD, 1f).tag(null).growsOpen(0.2f, 4);
        h.assertTrue(open.leaf().tagName().isEmpty(), "A null tag leaves it unnamed");
        h.assertTrue(near(open.leaf().poseAt(4).yaw(), DoorFx.SWING), "growsOpen arrives already open");
        h.assertTrue(DoorFx.door(DoorFx.GOLD, 1f).grows(0.3f, 4).shuts(10, 12).leaf().keys().size() == 4,
                "shuts adds two keys of its own");
        h.succeed();
    }

    /** wobble stays within 5% (or the spread given); jitter within 'size' on each axis. */
    private static void wobbleAndJitter(GameTestHelper h) {
        float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
        for (int i = 0; i < 5000; i++) {
            float p = SpellFx.wobble(1.2f);
            h.assertTrue(p >= 1.2f * 0.95f - 1e-4f && p <= 1.2f * 1.05f + 1e-4f, "wobble(1.2) stays within 5%, got " + p);
            float q = SpellFx.wobble(2f, 0.08f);
            h.assertTrue(q >= 2f * 0.92f - 1e-4f && q <= 2f * 1.08f + 1e-4f, "wobble(2, 0.08) stays within 8%, got " + q);
            low = Math.min(low, p);
            high = Math.max(high, p);
            Vec3 j = SpellFx.jitter(0.5);
            h.assertTrue(Math.abs(j.x) <= 0.5 && Math.abs(j.y) <= 0.5 && Math.abs(j.z) <= 0.5, "jitter(0.5) stays within half a block");
        }
        h.assertTrue(high - low > 0.1f, "wobble really varies, spread " + (high - low));
        h.assertTrue(SpellFx.jitter(0).equals(Vec3.ZERO), "jitter(0) is no jitter");
        h.succeed();
    }
}
