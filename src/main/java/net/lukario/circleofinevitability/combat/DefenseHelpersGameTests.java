package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the defence helpers the Fool's Danger Intuition and Damage Transfer added: combat/Threats,
 * combat/Dodge and combat/BigHits. Named artifact_helpers_*, so -PartifactTests runs them.
 */
public final class DefenseHelpersGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_threats_shot", () -> DefenseHelpersGameTests::threatsShot);
        FUNCTIONS.register("artifact_helpers_threats_mobs", () -> DefenseHelpersGameTests::threatsMobs);
        FUNCTIONS.register("artifact_helpers_dodge", () -> DefenseHelpersGameTests::dodge);
        FUNCTIONS.register("artifact_helpers_big_hits", () -> DefenseHelpersGameTests::bigHits);
    }

    private DefenseHelpersGameTests() {}

    /** A stone floor under test coordinates x and z from -3 to 5 (y 0), put back afterwards: room to leap. */
    static void floor(GameTestHelper h) {
        for (int x = -3; x <= 5; x++)
            for (int z = -3; z <= 5; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
    }

    /** A player facing south (+z), the way the tests below build things in front of them. */
    static ServerPlayer facingSouth(GameTestHelper h, String name, double x, double z) {
        ServerPlayer p = TestKit.player(h, name, new Vec3(x, 1, z));
        p.setYRot(0f);
        p.setYHeadRot(0f);
        p.setXRot(0f);
        return p;
    }

    /** A shot coming straight at them is seen, with the ticks until it lands; one flying away is not. */
    private static void threatsShot(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = facingSouth(h, "threats-shot", 1.5, .5);
        Vec3 body = p.getBoundingBox().getCenter();

        var coming = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
        coming.setNoGravity(true);
        coming.setPos(body.add(0, 0, 6));
        coming.setDeltaMovement(0, 0, -1.5);
        h.addCleanup(ok -> coming.discard());

        Threats.Threat first = Threats.first(p, sl, 24, 20);
        h.assertTrue(first != null && first.kind() == Threats.Kind.SHOT && first.source() == coming,
                "A shot flying straight at them is the first threat");
        h.assertTrue(first.ticks() == 4, "It lands in 4 ticks (6 blocks at 1.5 a tick), not " + first.ticks());
        h.assertTrue(Threats.side(p, first.from()).getString().equals("in front of you"), "It comes from in front of them");

        coming.setDeltaMovement(0, 0, 1.5);
        h.assertTrue(Threats.incoming(p, sl, 24, 20).stream().noneMatch(t -> t.source() == coming), "The same shot flying away is no threat");

        h.assertTrue(Threats.shotTicks(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(5, 3, 0), 20) == -1, "A path 3 blocks off misses");
        h.assertTrue(Threats.shotTicks(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(30, 0, 0), 20) == -1, "A shot 30 ticks away is too late");
        h.assertTrue(Threats.shotTicks(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(10, .5, 0), 20) == 10, "A near pass 10 ticks away counts");
        h.succeed();
    }

    /** A burning creeper and a foe closing from behind are threats; the same foe in plain view is not. */
    private static void threatsMobs(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = facingSouth(h, "threats-mobs", 1.5, .5);

        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, -2));          // behind them (north)
        husk.setTarget(p);
        List<Threats.Threat> all = Threats.incoming(p, sl, 24, 20);
        h.assertTrue(all.stream().anyMatch(t -> t.kind() == Threats.Kind.CLOSING && t.source() == husk),
                "A foe that targets them from behind is closing in");
        h.assertTrue(Threats.side(p, husk.position()).getString().equals("behind you"), "It is behind them");

        husk.setPos(h.absoluteVec(new Vec3(1.5, 1, 3.5)));                             // in front of them now
        h.assertTrue(Threats.incoming(p, sl, 24, 20).stream().noneMatch(t -> t.source() == husk),
                "The same foe in plain view is no surprise");
        husk.setTarget(null);

        Creeper creeper = TestKit.dummy(h, EntityTypes.CREEPER, new BlockPos(3, 1, 2));
        h.assertTrue(Threats.incoming(p, sl, 24, 20).stream().noneMatch(t -> t.source() == creeper), "A quiet creeper is no threat");
        creeper.setSwellDir(1);
        h.assertTrue(Threats.incoming(p, sl, 24, 20).stream().anyMatch(t -> t.kind() == Threats.Kind.FUSE && t.source() == creeper),
                "A creeper whose fuse burns is");
        creeper.setSwellDir(-1);
        h.succeed();
    }

    /** A leap lands away from the foe; walled in, nothing moves; a dodged shot is remembered; /kill is never catchable. */
    private static void dodge(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        TestKit.room(h);
        floor(h);
        ServerPlayer p = facingSouth(h, "dodge-open", 1.5, .5);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 3));
        Vec3 away = Dodge.awayFrom(p, husk.position());
        h.assertTrue(away.z < -.9, "Away from a foe to the south is north");
        p.setDeltaMovement(Vec3.ZERO);
        h.assertTrue(Dodge.leap(p, sl, away, 3.0, .45), "With open floor behind them they leap");
        h.assertTrue(p.getDeltaMovement().z < 0 && p.getDeltaMovement().y > 0, "The leap goes back and up: " + p.getDeltaMovement());

        // walled in on every side: no leap, no movement
        TestKit.setBlock(h, new BlockPos(9, 0, 9), Blocks.STONE.defaultBlockState());
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (dx != 0 || dz != 0)
                    for (int y = 1; y <= 2; y++) TestKit.setBlock(h, new BlockPos(9 + dx, y, 9 + dz), Blocks.STONE.defaultBlockState());
        ServerPlayer boxed = facingSouth(h, "dodge-boxed", 9.5, 9.5);
        boxed.setDeltaMovement(Vec3.ZERO);
        h.assertTrue(!Dodge.leap(boxed, sl, new Vec3(0, 0, -1), 3.0, .45), "Walled in, they cannot leap");
        h.assertTrue(boxed.getDeltaMovement().lengthSqr() < 1.0E-8, "and nothing moved");

        var shot = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
        h.addCleanup(ok -> shot.discard());
        h.assertTrue(!Dodge.dodged(p, shot), "A new shot was not dodged yet");
        Dodge.remember(p, shot);
        h.assertTrue(Dodge.dodged(p, shot) && !Dodge.dodged(boxed, shot), "Once remembered, it counts as dodged by them alone");

        h.assertTrue(Dodge.catchable(sl.damageSources().mobAttack(husk)), "A blow from a mob can be dodged");
        h.assertTrue(!Dodge.catchable(sl.damageSources().genericKill()), "/kill cannot");
        h.assertTrue(!Dodge.catchable(sl.damageSources().generic()), "nor a hit with nobody behind it");
        h.succeed();
    }

    /** Big means at least the floor and at least the share of maximum health. */
    private static void bigHits(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "big-hits");
        h.assertTrue(!BigHits.is(p, 4f, 5f, .25f), "4 is under the floor of 5");
        h.assertTrue(BigHits.is(p, 5f, 5f, .25f) && BigHits.is(p, 6f, 5f, .25f), "5 and 6 are big for 20 health");
        var max = p.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(40);
        h.assertTrue(!BigHits.is(p, 6f, 5f, .25f), "6 is not big for 40 health (under a quarter)");
        h.assertTrue(BigHits.is(p, 10f, 5f, .25f), "10 is");
        h.succeed();
    }
}
