package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the shared helpers Fleeing, KillMemory and Projection (the Fool's own uses of them:
 * item/artifacts/fool/FoolHistoryGameTests). Named artifact_helpers_*, so -PartifactTests runs them.
 */
public final class FleeingAndKillMemoryGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_fleeing_maths", () -> FleeingAndKillMemoryGameTests::fleeingMaths);
        FUNCTIONS.register("artifact_helpers_fleeing_run", () -> FleeingAndKillMemoryGameTests::fleeingRun);
        FUNCTIONS.register("artifact_helpers_kill_memory", () -> FleeingAndKillMemoryGameTests::killMemory);
        FUNCTIONS.register("artifact_helpers_projection", () -> FleeingAndKillMemoryGameTests::projection);
    }

    private FleeingAndKillMemoryGameTests() {}

    /** away() and alignment(): straight away counts in full, sideways nothing, toward it negative. */
    private static void fleeingMaths(GameTestHelper h) {
        Vec3 threat = new Vec3(0, 0, 0), from = new Vec3(0, 0, 2);
        h.assertTrue(TestKit.near(Fleeing.away(from, new Vec3(0, 0, 6), threat), 4), "Four blocks straight away count 4");
        h.assertTrue(TestKit.near(Fleeing.away(from, new Vec3(3, 0, 2), threat), 0), "Sideways counts nothing");
        h.assertTrue(Fleeing.away(from, new Vec3(0, 0, 1), threat) < 0, "Toward it counts below 0");
        h.assertTrue(TestKit.near(Fleeing.away(from, new Vec3(0, 5, 6), threat), 4), "Height does not count");
        h.assertTrue(TestKit.near(Fleeing.alignment(from, new Vec3(0, 0, 6), threat), 1), "Straight away is aligned 1");
        h.assertTrue(TestKit.near(Fleeing.alignment(from, new Vec3(3, 0, 2), threat), 0), "Sideways is aligned 0");
        h.assertTrue(TestKit.near(Fleeing.alignment(from, from, threat), 0), "Standing still is aligned 0");
        h.succeed();
    }

    /** A player hunted and hit, who then gets 4 blocks further away within the window, flees; one who stays does not. */
    private static void fleeingRun(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "flee-runner", new Vec3(1.5, 1, 1.5));
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, -1));
        zombie.setTarget(p);
        p.setLastHurtByMob(zombie);
        Fleeing.forget(p);
        Fleeing.sample(p);
        h.assertTrue(Fleeing.hunters(p, 24).contains(zombie), "The zombie hunts them");
        h.assertTrue(Fleeing.inFight(p, Fleeing.FIGHT_MEMORY), "Just hit: in a fight");
        h.assertTrue(!Fleeing.fleeing(p), "Nothing is known about a run yet");
        h.runAfterDelay(Fleeing.WINDOW_TICKS - 2, () -> {
            p.setLastHurtByMob(zombie);                            // still being chased
            h.assertTrue(!Fleeing.fleeing(p), "Standing still is no run");
            Vec3 far = p.position().add(0, 0, 4);                  // straight away from the zombie (it is at -z)
            p.teleportTo(far.x, far.y, far.z);
            h.assertTrue(Fleeing.fleeing(p), "Four blocks away from the zombie is a run");
            h.assertTrue(Fleeing.runDirection(p).z > .9, "They ran +z");
            zombie.setTarget(null);
            h.assertTrue(!Fleeing.fleeing(p), "Nobody hunting them: nothing to run from");
            h.succeed();
        });
    }

    /** Kills are kept newest first, the same kind once, never a player or a projection, and a player's own kill is written down by itself. */
    private static void killMemory(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "kill-memory");
        KillMemory.forget(p);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 1));
        Mob skeleton = TestKit.dummy(h, EntityTypes.SKELETON, new BlockPos(2, 1, 1));
        skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Items.BOW));
        Mob pig = TestKit.dummy(h, EntityTypes.PIG, new BlockPos(1, 1, 2));

        h.assertTrue(KillMemory.remember(p, zombie) && KillMemory.remember(p, skeleton), "Mobs are written down");
        h.assertTrue(!KillMemory.remember(p, p), "A player never is");
        KillMemory.remember(p, zombie);
        List<KillMemory.Kill> kills = KillMemory.recent(p);
        h.assertTrue(kills.size() == 2, "The same kind is kept once (" + kills.size() + ")");
        h.assertTrue(kills.get(0).type() == EntityTypes.ZOMBIE, "Killed again, it moves to the front");
        h.assertTrue(kills.get(1).mainHand().is(Items.BOW), "What it held is kept");

        h.assertTrue(KillMemory.fights(kills.get(0)), "A zombie is worth calling back");
        KillMemory.remember(p, pig);
        h.assertTrue(!KillMemory.fights(KillMemory.recent(p).get(0)), "A pig is not");
        for (int i = 0; i < 20; i++) {
            KillMemory.Kill picked = KillMemory.pick(p, sl.getRandom(), KillMemory::fights);
            h.assertTrue(picked != null && picked.type() != EntityTypes.PIG, "pick with fights never picks the pig");
        }

        KillMemory.forget(p);
        h.assertTrue(KillMemory.recent(p).isEmpty() && KillMemory.pick(p, sl.getRandom()) == null, "forget wipes them");
        Mob victim = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 0));
        victim.hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
        h.assertTrue(!victim.isAlive(), "The husk died");
        h.assertTrue(!KillMemory.recent(p).isEmpty() && KillMemory.recent(p).get(0).type() == EntityTypes.HUSK,
                "Their own kill was written down by itself");
        KillMemory.forget(p);
        h.succeed();
    }

    /** A projection is a summon of its master, holds its weapon, is never remembered as a kill and is gone when its time is up. */
    private static void projection(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "projection-master");
        Vec3 feet = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        Mob shade = Projection.summon(sl, p, EntityTypes.SKELETON, feet, 0f, 30);
        h.assertTrue(shade != null, "A skeleton projection comes");
        h.addCleanup(ok -> shade.discard());
        h.assertTrue(Projection.is(shade) && Marionette.isSummoned(shade) && Marionette.isMarionetteOf(shade, p),
                "It is a projection and its master's summon");
        h.assertTrue(shade.getMainHandItem().is(Items.BOW), "A skeleton gets a bow when nothing better is known");
        h.assertTrue(shade.isSilent(), "It is silent");
        h.assertTrue(Projection.of(p).contains(shade), "of() finds it");
        h.assertTrue(Projection.ticksLeft(shade) > 0 && Projection.ticksLeft(shade) <= 30, "It knows its time");
        h.assertTrue(!KillMemory.kept(shade), "A projection is never a kill to remember");
        h.assertTrue(Projection.summon(sl, p, EntityTypes.ARROW, feet, 0f, 30) == null, "Something that is no mob gives null");
        h.runAfterDelay(40, () -> {
            h.assertTrue(!shade.isAlive(), "Its time is up: it is gone");
            h.assertTrue(Projection.of(p).isEmpty(), "of() is empty again");
            h.succeed();
        });
    }
}
