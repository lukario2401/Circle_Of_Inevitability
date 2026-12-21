package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Real-server checks for the Mist Sphere's looks and sounds (part 9: ChaosMistLook, ChaosMistFx). The sphere keeps the
 * Gray it shows (in steps of 10), the Vortex and mist flags and its two colours on the stack, leaves the stack alone when
 * nothing changed and other items alone, and a holder's spheres follow their bar; every Chaos Mist sound is registered;
 * the Vortex's threads join every member and never twice; and no look throws, whatever it is handed. Named
 * chaos_mist_look_* (run with -PonlyTests=chaos_mist); each has a test_instance JSON named after it. The sphere's
 * geometry is checked without the game by tools/tests/ChaosMistSphereTest.
 */
public final class ChaosMistLookGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_look_paint", () -> ChaosMistLookGameTests::paint);
        FUNCTIONS.register("chaos_mist_look_colours", () -> ChaosMistLookGameTests::colours);
        FUNCTIONS.register("chaos_mist_look_follows_bar", () -> ChaosMistLookGameTests::followsBar);
        FUNCTIONS.register("chaos_mist_look_sounds", () -> ChaosMistLookGameTests::sounds);
        FUNCTIONS.register("chaos_mist_look_web_threads", () -> ChaosMistLookGameTests::webThreads);
        FUNCTIONS.register("chaos_mist_look_never_throws", () -> ChaosMistLookGameTests::neverThrows);
    }

    private ChaosMistLookGameTests() {}

    private static ItemStack sphere() {
        return new ItemStack(ChaosMist.UNIQUENESS.item());
    }

    /** The stack keeps what it shows, rounded and kept in range; painting the same again changes nothing. */
    private static void paint(GameTestHelper h) {
        ItemStack sphere = sphere();
        h.assertTrue(ChaosMistLook.isSphere(sphere) && !ChaosMistLook.isSphere(new ItemStack(Items.GLASS))
                && !ChaosMistLook.isSphere(ItemStack.EMPTY), "Only the sphere is the sphere");
        h.assertTrue(ChaosMistLook.gray(sphere) == 0 && !ChaosMistLook.vortex(sphere) && !ChaosMistLook.mist(sphere)
                && ChaosMistLook.shownFog(sphere) == ChaosMistLook.FOG_PLAIN, "A new sphere is calm and pale");

        ChaosMistLook.paint(sphere, 37, true, false);
        h.assertTrue(ChaosMistLook.gray(sphere) == 40, "It shows the bar rounded to steps of " + ChaosMistLook.STEP);
        h.assertTrue(ChaosMistLook.vortex(sphere) && !ChaosMistLook.mist(sphere), "...the Vortex flag");
        h.assertTrue(ChaosMistLook.shownFog(sphere) == ChaosMistLook.fogColour(40)
                && ChaosMistLook.shownGlow(sphere) == ChaosMistLook.glowColour(40), "...and its colours");
        var before = sphere.get(DataComponents.CUSTOM_MODEL_DATA);
        ChaosMistLook.paint(sphere, 41, true, false);
        h.assertTrue(sphere.get(DataComponents.CUSTOM_MODEL_DATA) == before, "What rounds the same leaves the stack alone");
        ChaosMistLook.paint(sphere, 41, false, true);
        h.assertTrue(!ChaosMistLook.vortex(sphere) && ChaosMistLook.mist(sphere), "A state change repaints it");

        ChaosMistLook.paint(sphere, 999, false, false);
        h.assertTrue(ChaosMistLook.gray(sphere) == ChaosMistLook.FULL, "Never past 100");
        ChaosMistLook.paint(sphere, Double.NaN, false, false);
        h.assertTrue(ChaosMistLook.gray(sphere) == 0, "A broken number shows as 0");

        ItemStack glass = new ItemStack(Items.GLASS);
        ChaosMistLook.paint(glass, 100, true, true);
        h.assertTrue(!glass.has(DataComponents.CUSTOM_MODEL_DATA), "Other items are not painted");
        h.succeed();
    }

    /** Pale white fog with an empty bar, pearl gray with a full one; the heart brightens. */
    private static void colours(GameTestHelper h) {
        int empty = ChaosMistLook.fogColour(0), full = ChaosMistLook.fogColour(100), half = ChaosMistLook.fogColour(50);
        h.assertTrue(empty == ChaosMistLook.FOG_PLAIN && full == ChaosMistLook.FOG_FULL, "The ends are the plain and full fog");
        h.assertTrue(sum(half) < sum(empty) && sum(half) > sum(full), "Half a bar is halfway");
        h.assertTrue(sum(ChaosMistLook.glowColour(100)) >= sum(ChaosMistLook.glowColour(0)), "A full bar's heart is no dimmer");
        h.assertTrue(blue(full) >= red(full), "Pearl gray stays cool, never warm");
        h.succeed();
    }

    /** A holder's spheres, held or carried, show their bar once painted. */
    private static void followsBar(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, ChaosMist.UNIQUENESS, Hold.HAND, "look_bar");
        GrayBar.set(p, 63);
        ChaosMistLook.paintAll(p);
        h.assertTrue(ChaosMistLook.gray(p.getMainHandItem()) == 60, "The held sphere shows 60 Gray");
        GrayBar.set(p, 100);
        ChaosMistLook.paintAll(p);
        h.assertTrue(ChaosMistLook.gray(p.getMainHandItem()) == 100, "...and then 100");
        h.assertTrue(ChaosMistLook.shownFog(p.getMainHandItem()) == ChaosMistLook.FOG_FULL, "...in pearl gray");
        h.succeed();
    }

    /** Every Chaos Mist sound is registered under its name, and the deals' kinds each have a look. */
    private static void sounds(GameTestHelper h) {
        List<String> names = List.of("offer", "deal", "refused", "kept", "breach", "swindled", "ledger", "favour",
                "gray_full", "bounce", "barrier", "pacify", "accuse", "blame", "backfire", "mist_form", "mist_reform",
                "uncertain", "arrow_bend", "fizzle", "vortex_weave", "vortex_blink", "vortex_share", "vortex_end",
                "broker_mark", "broker");
        h.assertTrue(ModSounds.CHAOS_MIST.size() == names.size(), "26 sounds, no more, no less");
        for (String name : names) h.assertTrue(ChaosMistFx.soundEvent(name) != null, "Sound chaos_mist." + name + " is registered");
        h.assertTrue(ChaosMistFx.soundEvent("no_such_sound") == null, "An unknown name plays nothing");
        h.assertTrue(ChaosMistFx.Deal.of(Contract.Kind.TRUCE) == ChaosMistFx.Deal.TRUCE
                && ChaosMistFx.Deal.of(Contract.Kind.HIRE) == ChaosMistFx.Deal.HIRE
                && ChaosMistFx.Deal.of(Contract.Kind.BRIBE) == ChaosMistFx.Deal.BRIBE
                && ChaosMistFx.Deal.of(null) == ChaosMistFx.Deal.TRUCE, "Every kind of deal has its seal");
        h.succeed();
    }

    /** The Vortex's threads: each member to its nearest fellows, every one joined, no thread twice. */
    private static void webThreads(GameTestHelper h) {
        h.assertTrue(ChaosMistFx.webEdgesOf(List.of()).isEmpty(), "No members, no threads");
        h.assertTrue(ChaosMistFx.webEdgesOf(List.of(Vec3.ZERO)).isEmpty(), "One member, no threads");
        h.assertTrue(ChaosMistFx.webEdgesOf(List.of(Vec3.ZERO, new Vec3(3, 0, 0))).size() == 1, "Two members, one thread");
        List<Vec3> points = List.of(new Vec3(0, 0, 0), new Vec3(1, 0, 0), new Vec3(10, 0, 0), new Vec3(11, 0, 1),
                new Vec3(5, 0, 8), new Vec3(-4, 0, 3));
        List<int[]> edges = ChaosMistFx.webEdgesOf(points);
        Set<String> seen = new HashSet<>();
        int[] degree = new int[points.size()];
        for (int[] e : edges) {
            h.assertTrue(e[0] < e[1], "A thread joins two different members");
            h.assertTrue(seen.add(e[0] + "-" + e[1]), "No thread twice");
            degree[e[0]]++;
            degree[e[1]]++;
        }
        for (int d : degree) h.assertTrue(d >= 1, "Every member is tied in");
        h.assertTrue(edges.size() <= points.size() * ChaosMistFx.WEB_NEIGHBOURS, "Each ties at most to its nearest few");
        h.succeed();
    }

    /** Every look takes nulls and real creatures alike without throwing. */
    private static void neverThrows(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, ChaosMist.UNIQUENESS, Hold.HAND, "look_safe");
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        ChaosMistFx.offer(null, null, null);
        ChaosMistFx.deal(null, null, null);
        ChaosMistFx.breach(null, null);
        ChaosMistFx.accused(null, 3);
        ChaosMistFx.brokered(null, null, null, 0);
        ChaosMistFx.shared(null, null);
        ChaosMistFx.blink(null, null, null);
        ChaosMistFx.offer(p, zombie, sphere());
        for (ChaosMistFx.Deal deal : ChaosMistFx.Deal.values()) ChaosMistFx.deal(p, zombie, deal);
        ChaosMistFx.refused(p, zombie);
        ChaosMistFx.kept(p, zombie);
        ChaosMistFx.breach(p, zombie);
        ChaosMistFx.swindled(p, zombie);
        ChaosMistFx.ledger(p);
        ChaosMistFx.favour(p, zombie);
        ChaosMistFx.bounce(p, zombie);
        ChaosMistFx.barrier(p, zombie);
        ChaosMistFx.pacified(zombie);
        ChaosMistFx.accused(zombie, 1);
        ChaosMistFx.accused(zombie, 9);
        ChaosMistFx.blameShifted(p, zombie);
        ChaosMistFx.backfire(zombie);
        ChaosMistFx.uncertain(p);
        ChaosMistFx.arrowBent(zombie);
        ChaosMistFx.fizzle(p, zombie);
        ChaosMistFx.blink(p, p.position(), p.position().add(2, 0, 0));
        ChaosMistFx.shared(zombie, List.of(zombie, p));
        ChaosMistFx.brokerMarked(p, zombie);
        ChaosMistFx.brokered(p, zombie, p, 20);
        ChaosMistFx.grayFull(p);
        h.succeed();
    }

    private static int red(int rgb) {
        return rgb >> 16 & 255;
    }

    private static int green(int rgb) {
        return rgb >> 8 & 255;
    }

    private static int blue(int rgb) {
        return rgb & 255;
    }

    private static int sum(int rgb) {
        return red(rgb) + green(rgb) + blue(rgb);
    }
}
