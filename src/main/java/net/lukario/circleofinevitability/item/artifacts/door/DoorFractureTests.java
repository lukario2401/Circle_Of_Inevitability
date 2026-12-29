package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Game test bodies for the Threshold Wall (DoorFracture). Registered as door_unsealed_fracture_* lines in
 * DoorUnsealedGameTests' static block, with test_instance JSONs of the same names.
 *
 * The player counts as wearing the leggings through DoorFracture.TEST_PANTS, so no real key has to change form.
 * The player faces south (+Z): a wall stands DoorFracture.RANGE blocks toward +Z.
 */
final class DoorFractureTests {
    private DoorFractureTests() {}

    /** A test player facing +Z, wearing the leggings (or not), with the fracture forgotten when the test ends. */
    private static ServerPlayer player(GameTestHelper h, boolean pants) {
        ServerPlayer p = DoorUnsealedGameTests.player(h);
        p.setYRot(0f);
        p.setXRot(0f);
        if (pants) DoorFracture.TEST_PANTS.add(p.getUUID());
        h.addCleanup(ok -> DoorFracture.reset(p));
        return p;
    }

    /** A husk with no mind of its own, 'dx' / 'dz' blocks from the player, 100 health, removed when the test ends. */
    private static Mob husk(GameTestHelper h, ServerPlayer p, double dx, double dz) {
        Mob mob = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 100, 100);
        mob.setNoGravity(true);
        mob.setPos(p.getX() + dx, p.getY(), p.getZ() + dz);
        return mob;
    }

    private static Vec3 middle(Mob mob) {
        return mob.position().add(0, mob.getBbHeight() * 0.5, 0);
    }

    /** Looking ahead raises a wall of three panes in front; looking down, a ring of panes that closes all round. */
    static void shapes(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        DoorFracture.Fracture wall = DoorFracture.raise(p, DoorFracture.Shape.WALL);
        h.assertTrue(wall.panes.size() == 3, "A wall has three panes");
        Vec3 eye = p.getEyePosition();
        h.assertTrue(wall.crossing(eye, eye.add(0, 0, 6), 0) != null, "The wall stands ahead");
        h.assertTrue(wall.crossing(eye, eye.add(0, 0, -6), 0) == null, "Nothing stands behind");
        DoorFracture.Fracture ring = DoorFracture.raise(p, DoorFracture.Shape.RING);
        h.assertTrue(ring.panes.size() == DoorFracture.RING_PANES, "A ring has " + DoorFracture.RING_PANES + " panes");
        h.assertTrue(DoorFracture.of(p) == ring, "Raising again replaces the old one");
        Vec3 chest = p.position().add(0, 1, 0);
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            Vec3 out = chest.add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
            h.assertTrue(ring.crossing(chest, out, 0) != null, "The ring has no gap (direction " + i + " of 32)");
        }
        h.succeed();
    }

    /** A blow across the wall from an enemy does not land; the bearer's own blows go through; from behind, it is no help. */
    static void blocksHits(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob beyond = husk(h, p, 0, 5), behind = husk(h, p, 0, -2);
        DoorFracture.raise(p, DoorFracture.Shape.WALL);
        Vec3 chest = p.position().add(0, 1, 0);
        h.assertTrue(DoorFracture.blocks(h.getLevel(), beyond.getEyePosition(), chest, beyond), "An enemy's blow across it is stopped");
        h.assertTrue(!DoorFracture.blocks(h.getLevel(), p.getEyePosition(), middle(beyond), p), "The bearer's own blow goes through");
        h.assertTrue(!DoorFracture.blocks(h.getLevel(), behind.getEyePosition(), chest, behind), "A blow from behind is not crossed");

        float before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(beyond), 4f);
        h.assertTrue(p.getHealth() == before, "The real hit from beyond did not land");
        h.assertTrue(DoorFracture.strain(p) >= 4f, "It took the strain of the hit");
        h.succeed();
    }

    /** An enemy's arrow flying at the wall ends there; the bearer's own arrow flies out through it. */
    static void stopsProjectiles(GameTestHelper h) {
        TestKit.room(h);                                                         // or the arrows stick in the test's own cage
        ServerPlayer p = player(h, true);
        Mob archer = husk(h, p, 0, 8);
        DoorFracture.raise(p, DoorFracture.Shape.WALL);
        var theirs = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
        theirs.setNoGravity(true);
        theirs.setOwner(archer);
        theirs.setPos(p.getX(), p.getY() + 1, p.getZ() + DoorFracture.RANGE + 0.6);
        theirs.setDeltaMovement(0, 0, -1);
        h.addCleanup(ok -> theirs.discard());
        var mine = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
        mine.setNoGravity(true);
        mine.setOwner(p);
        mine.setPos(p.getX() + 0.5, p.getY() + 1, p.getZ() + DoorFracture.RANGE - 0.6);
        mine.setDeltaMovement(0, 0, 1);
        h.addCleanup(ok -> mine.discard());
        h.runAfterDelay(3, () -> {
            h.assertTrue(!theirs.isAlive(), "The husk's arrow ended at the wall");
            h.assertTrue(mine.isAlive() && mine.getZ() > p.getZ() + DoorFracture.RANGE, "The bearer's arrow went through");
            h.assertTrue(DoorFracture.strain(p) >= DoorFracture.PROJECTILE_STRAIN, "The stopped arrow strained it");
            h.succeed();
        });
    }

    /** A body that walks through the wall is put back on its own side. */
    static void holdsBodies(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob walker = husk(h, p, 0, DoorFracture.RANGE - 0.4);
        DoorFracture.raise(p, DoorFracture.Shape.WALL);
        walker.xo = walker.getX();
        walker.yo = walker.getY();
        walker.zo = p.getZ() + DoorFracture.RANGE + 0.6;                       // it came from beyond, this tick
        DoorFracture.tickNow(p);
        h.assertTrue(walker.getZ() > p.getZ() + DoorFracture.RANGE, "Put back beyond the wall");
        h.assertTrue(DoorFracture.strain(p) >= DoorFracture.BODY_STRAIN, "Holding it strained the wall");
        h.succeed();
    }

    /** Too much strain shatters it early, and the key rests afterwards. */
    static void shatters(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob brute = husk(h, p, 0, 4);
        DoorFracture.raise(p, DoorFracture.Shape.WALL);
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(brute), DoorFracture.WALL_STRENGTH + 5f);
        h.assertTrue(!DoorFracture.isOpen(p), "It shattered");
        h.assertTrue((DoorFracture.restLeft(p) > 0) == DoorRests.ON, "The key rests after it (when waits are on)");
        h.succeed();
    }

    /** Cast once it opens; cast again it seals and the strain springs back beyond it; then it rests. */
    static void castSealRest(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob beyond = husk(h, p, 0, DoorFracture.RANGE + 1.5);
        h.assertTrue(DoorFracture.cast(p) && DoorFracture.isOpen(p), "The cast opens it");
        h.assertTrue(DoorFracture.of(p).shape == DoorFracture.Shape.WALL, "Looking ahead: a wall");
        DoorFracture.of(p).strain = 40f;
        h.assertTrue(DoorFracture.cast(p) && !DoorFracture.isOpen(p), "Cast again, it seals");
        h.assertTrue(beyond.getHealth() < 100, "The strain sprang back at the husk beyond it");
        h.assertTrue((DoorFracture.restLeft(p) > 0) == DoorRests.ON, "Then it rests (when waits are on)");
        if (DoorRests.ON) h.assertTrue(!DoorFracture.cast(p) && !DoorFracture.isOpen(p), "Resting, it does not crack");
        else h.assertTrue(DoorFracture.cast(p) && DoorFracture.isOpen(p) && DoorFracture.cast(p) && !DoorFracture.isOpen(p),
                "No wait: it cracks again at once (and seals again)");
        DoorFracture.rested(p);
        p.setXRot(80f);
        h.assertTrue(DoorFracture.cast(p) && DoorFracture.of(p).shape == DoorFracture.Shape.RING, "Looking down: a ring");
        h.succeed();
    }

    /** Without the leggings it does not crack; if the bearer walks off, it closes. */
    static void refusesAndLeash(GameTestHelper h) {
        ServerPlayer p = player(h, false);
        h.assertTrue(!DoorFracture.cast(p) && !DoorFracture.isOpen(p), "No leggings: nothing opens");
        DoorFracture.TEST_PANTS.add(p.getUUID());
        h.assertTrue(DoorFracture.cast(p), "In the leggings it opens");
        p.setPos(p.getX() + DoorFracture.LEASH + 6, p.getY(), p.getZ());
        DoorFracture.tickNow(p);
        h.assertTrue(!DoorFracture.isOpen(p), "Left behind, it closes");
        h.succeed();
    }
}
