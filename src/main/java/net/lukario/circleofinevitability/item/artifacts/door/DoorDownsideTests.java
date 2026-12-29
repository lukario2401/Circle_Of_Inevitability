package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Real-server checks for Lost Coordinates (DoorLostCoordinates) and Someone Is Watching (DoorWatcher). Registered in
 * DoorGameTests (door_lost_* and door_watch_*), run with -PdoorTests.
 */
final class DoorDownsideTests {
    private DoorDownsideTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        h.addCleanup(ok -> {
            DoorWatcher.dismiss(p, true);
            CompoundTag state = DoorUniqueness.UNIQUENESS.state(p);
            DoorWatcher.gain(state, -DoorWatcher.MAX);
            state.remove(DoorWatcher.SCRAMBLED);
            state.remove(DoorWatcher.COOLDOWN);
        });
        return p;
    }

    private static Wielder carry(ServerPlayer p) {
        p.getInventory().add(DoorGameTests.key());
        Wielder w = DoorUniqueness.UNIQUENESS.wielder((ServerLevel) p.level(), p,
                SealedArtifacts.carried(p, DoorUniqueness.UNIQUENESS.id()));
        DoorWatcher.remember(w);
        return w;
    }

    private static void set(GameTestHelper h, int x, int y, int z, BlockState state) {
        h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), state, 3);
    }

    /** A stone floor 'r' blocks round (x, z) at y 0, with air above it. */
    private static void floor(GameTestHelper h, int cx, int cz, int r) {
        for (int x = cx - r; x <= cx + r; x++)
            for (int z = cz - r; z <= cz + r; z++) {
                set(h, x, 0, z, Blocks.STONE.defaultBlockState());
                for (int y = 1; y <= 4; y++) set(h, x, y, z, Blocks.AIR.defaultBlockState());
            }
    }

    // =========================
    // Lost Coordinates
    // =========================

    /** What hurts to stand in is never a landing; plain ground and air are. */
    static void harmful(GameTestHelper h) {
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.LAVA.defaultBlockState()), "lava");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.FIRE.defaultBlockState()), "fire");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.SOUL_FIRE.defaultBlockState()), "soul fire");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.MAGMA_BLOCK.defaultBlockState()), "magma");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.CACTUS.defaultBlockState()), "cactus");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.POWDER_SNOW.defaultBlockState()), "powder snow");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.SWEET_BERRY_BUSH.defaultBlockState()), "berry bush");
        h.assertTrue(DoorLostCoordinates.harmful(Blocks.COBWEB.defaultBlockState()), "cobweb");
        h.assertTrue(!DoorLostCoordinates.harmful(Blocks.AIR.defaultBlockState()), "air is fine");
        h.assertTrue(!DoorLostCoordinates.harmful(Blocks.STONE.defaultBlockState()), "stone is fine");
        h.assertTrue(!DoorLostCoordinates.harmful(Blocks.WATER.defaultBlockState()), "water is fine to land beside");
        h.succeed();
    }

    /**
     * Forced misses round a target hemmed in by lava, fire, walls and a pit always land somewhere safe: room for a body,
     * solid ground underfoot, nothing harmful there and no lava beside it, and at least a block and a half off target.
     */
    static void landsSafe(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        int c = 12;
        floor(h, c, c, 12);
        RandomSource layout = RandomSource.create(7);
        for (int x = c - 12; x <= c + 12; x++)
            for (int z = c - 12; z <= c + 12; z++) {
                if (Math.abs(x - c) <= 1 && Math.abs(z - c) <= 1) continue;          // the target stays clear
                int roll = layout.nextInt(10);
                if (roll == 0) set(h, x, 1, z, Blocks.LAVA.defaultBlockState());
                else if (roll == 1) set(h, x, 1, z, Blocks.FIRE.defaultBlockState());
                else if (roll == 2) { set(h, x, 1, z, Blocks.STONE.defaultBlockState()); set(h, x, 2, z, Blocks.STONE.defaultBlockState()); }
                else if (roll == 3) set(h, x, 0, z, Blocks.AIR.defaultBlockState());   // a hole in the floor
                else if (roll == 4) set(h, x, 1, z, Blocks.CACTUS.defaultBlockState());
            }
        Vec3 target = h.absoluteVec(new Vec3(c + .5, 1, c + .5));
        int missed = 0;
        for (int seed = 0; seed < 60; seed++) {
            DoorLostCoordinates.Miss miss = DoorLostCoordinates.roll(p, sl, target, 40, 1f, true, RandomSource.create(seed));
            if (!miss.missed()) {
                h.assertTrue(miss.at().equals(target), "No miss: the door opens on target");
                continue;
            }
            missed++;
            Vec3 at = miss.at();
            BlockPos feet = BlockPos.containing(at);
            h.assertTrue(at.distanceTo(target) >= 1.5, "A miss lands off target: " + at);
            h.assertTrue(DoorLostCoordinates.safe(p, sl, feet, at, true), "A miss lands safe: " + at);
            h.assertTrue(!DoorLostCoordinates.harmful(sl.getBlockState(feet)) && !DoorLostCoordinates.harmful(sl.getBlockState(feet.above())),
                    "Nothing harmful where they stand: " + feet);
            h.assertTrue(sl.getBlockState(feet.below()).isFaceSturdy(sl, feet.below(), net.minecraft.core.Direction.UP),
                    "Solid ground under a miss aimed at the ground: " + feet);
            h.assertTrue(sl.noCollision(p, p.getType().getDimensions().makeBoundingBox(at)), "Room for a body: " + at);
        }
        h.assertTrue(missed > 30, "Most forced doors find somewhere to miss to, got " + missed);
        h.succeed();
    }

    /** Sealed in stone, there is nowhere safe near: no spot is found, and a forced miss stays on target. */
    static void nowhereToGo(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        int c = 6;
        for (int x = c - 6; x <= c + 6; x++)
            for (int y = 0; y <= 9; y++)
                for (int z = c - 6; z <= c + 6; z++) set(h, x, y, z, Blocks.STONE.defaultBlockState());
        Vec3 wanted = h.absoluteVec(new Vec3(c + .5, 5, c + .5));
        h.assertTrue(DoorLostCoordinates.safeSpotNear(p, sl, wanted, DoorLostCoordinates.SEARCH, false) == null,
                "Solid stone all round: nowhere to land");
        // the only room is the target itself (a door opening into a sealed pocket)
        set(h, c, 5, c, Blocks.AIR.defaultBlockState());
        set(h, c, 6, c, Blocks.AIR.defaultBlockState());
        int stayed = 0;
        for (int seed = 0; seed < 20; seed++) {
            DoorLostCoordinates.Miss miss = DoorLostCoordinates.roll(p, sl, wanted, 4, 1f, true, RandomSource.create(seed));
            // only a door gone far astray (ASTRAY_OFFSET) can reach past the stone; a near miss has nowhere to go
            h.assertTrue(!miss.missed() || miss.astray(), "A near miss with nowhere safe to go is no miss");
            if (!miss.missed()) {
                h.assertTrue(miss.at().equals(wanted), "and the door opens on target");
                stayed++;
            }
        }
        h.assertTrue(stayed > 0, "Most forced doors stay on target here");
        h.succeed();
    }

    /**
     * Without the Door, in creative, or when nothing makes it miss, skew hands back the target untouched. The chance to
     * miss grows with distance and with the Watcher's attention, and never passes MISS_CAP.
     */
    static void skewRules(GameTestHelper h) {
        ServerPlayer p = player(h);
        floor(h, 2, 2, 3);
        Vec3 target = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        h.assertTrue(DoorLostCoordinates.skew(p, target) == target, "Not carried: on target");
        Wielder w = carry(p);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(DoorLostCoordinates.skew(p, target) == target, "Creative: on target");
        p.setGameMode(GameType.SURVIVAL);
        float near = DoorLostCoordinates.missChance(p, 2), far = DoorLostCoordinates.missChance(p, 400);
        h.assertTrue(near >= DoorLostCoordinates.MISS_CHANCE && far > near, "Farther doors miss more: " + near + " < " + far);
        DoorWatcher.gain(w.state(), DoorWatcher.MAX);
        float watched = DoorLostCoordinates.missChance(p, 400);
        h.assertTrue(watched > far && watched <= DoorLostCoordinates.MISS_CAP, "Watched doors miss more, up to the cap: " + watched);
        h.assertTrue(DoorLostCoordinates.missChance(p, 1e6) <= DoorLostCoordinates.MISS_CAP, "Never past the cap");
        h.succeed();
    }

    /** A door the Watcher scrambled always misses (when there is room), and uses up one scrambled door. */
    static void scrambled(GameTestHelper h) {
        ServerPlayer p = player(h);
        floor(h, 8, 8, 8);
        Wielder w = carry(p);
        w.state().putInt(DoorWatcher.SCRAMBLED, 1);
        Vec3 target = h.absoluteVec(new Vec3(8.5, 1, 8.5));
        Vec3 out = DoorLostCoordinates.skew(p, target);
        h.assertTrue(!out.equals(target), "A scrambled door misses: " + out);
        h.assertTrue(!DoorWatcher.takeScrambled(p), "That used the scrambled door up");
        h.assertTrue(DoorWatcher.attention(p) > 0, "Every door draws its attention");
        h.succeed();
    }

    // =========================
    // Someone Is Watching
    // =========================

    /** Attention sorts into its stages, stays within 0..MAX, and doors under the sky draw more than doors under a roof. */
    static void attention(GameTestHelper h) {
        h.assertTrue(DoorWatcher.stage(0) == 0 && DoorWatcher.stage(DoorWatcher.STAGE_AT[1]) == DoorWatcher.NOTICED, "Unnoticed, then Noticed");
        h.assertTrue(DoorWatcher.stage(DoorWatcher.STAGE_AT[2] - .01f) == DoorWatcher.NOTICED, "Just under Watched");
        h.assertTrue(DoorWatcher.stage(DoorWatcher.STAGE_AT[3]) == DoorWatcher.SEEN && DoorWatcher.stage(DoorWatcher.MAX) == DoorWatcher.BEHELD, "Seen, Beheld");
        CompoundTag state = new CompoundTag();
        DoorWatcher.gain(state, 500);
        h.assertTrue(DoorWatcher.attention(state) == DoorWatcher.MAX, "Capped at MAX");
        DoorWatcher.gain(state, -500);
        h.assertTrue(DoorWatcher.attention(state) == 0, "Never below 0");

        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        floor(h, 1, 1, 2);
        Wielder w = carry(p);
        float sky = DoorWatcher.sky(sl, p);
        h.assertTrue(sky == 1f || sky == DoorWatcher.NIGHT || sky == DoorWatcher.COVERED, "sky is one of its three values: " + sky);
        DoorWatcher.doorOpened(p, sl, p.position(), 160);
        float after = DoorWatcher.attention(p);
        float expected = (DoorWatcher.DOOR + DoorWatcher.DOOR_DISTANCE_CAP) * sky;
        h.assertTrue(Math.abs(after - expected) < .01f, "A long door draws DOOR + the distance cap: " + after + " vs " + expected);
        p.setGameMode(GameType.CREATIVE);
        DoorWatcher.doorOpened(p, sl, p.position(), 160);
        h.assertTrue(DoorWatcher.attention(p) == after, "Creative: nobody is watching");
        h.succeed();
    }

    /**
     * Its Watcher opens its door in the air near the bearer, claimed by them; struck hard enough it is driven back
     * through: the attention drops to BANISHED_ATTENTION, it will not come back for a while, and its door closes.
     */
    static void manifestAndBanish(GameTestHelper h) {
        TestKit.ticking(h, 24);                                                  // its door opens up to 16 blocks away
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        floor(h, 1, 1, 2);
        Wielder w = carry(p);
        DoorWatcher.gain(w.state(), DoorWatcher.STAGE_AT[DoorWatcher.SEEN] + 5);
        h.assertTrue(DoorWatcher.manifest(w, false), "Its door opens near them");
        DoorWatcherEntity e = DoorWatcher.watcher(p);
        h.assertTrue(e != null && p.getUUID().equals(e.ownerId()) && DoorWatcher.claims(e), "It is theirs, and out");
        h.assertTrue(DoorWatcher.watcherOut(p), "watcherOut knows");
        h.assertTrue(!DoorWatcher.manifest(w, false), "Only one at a time");
        double d = e.distanceTo(p);
        h.assertTrue(d >= DoorWatcher.SPAWN_MIN * .5 - 1 && d <= DoorWatcher.SPAWN_MAX + 2, "Some way off: " + d);
        h.assertTrue(!e.hurtServer(sl, sl.damageSources().generic(), 100), "Nothing but a blow or a spell hurts it");
        h.assertTrue(!e.hurtServer(sl, sl.damageSources().fall(), 100), "Falls never hurt it");
        e.hurtServer(sl, sl.damageSources().playerAttack(p), DoorWatcher.BANISH_DAMAGE / 2);
        h.assertTrue(DoorWatcher.watcherOut(p), "One blow is not enough");
        e.hurtServer(sl, sl.damageSources().playerAttack(p), DoorWatcher.BANISH_DAMAGE);
        h.assertTrue(!DoorWatcher.watcherOut(p) && !DoorWatcher.claims(e), "Driven back through its door");
        h.assertTrue(DoorWatcher.attention(p) <= DoorWatcher.BANISHED_ATTENTION, "And the attention drops");
        h.assertTrue(w.state().getIntOr(DoorWatcher.COOLDOWN, 0) >= DoorWatcher.BANISH_COOLDOWN_SECONDS, "It stays away a while");
        h.runAfterDelay(DoorWatcherEntity.CLOSE_TICKS + 5, () -> {
            h.assertTrue(e.isRemoved(), "Its door closed and it is gone");
            h.succeed();
        });
    }

    /** A Watcher nobody claims (one loaded from disk, or left over) closes its door and goes by itself. */
    static void strayCloses(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        DoorWatcherEntity e = DoorWatcher.WATCHER.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        h.assertTrue(e != null, "It can be made");
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        e.setPos(at.x, at.y, at.z);
        sl.addFreshEntity(e);
        h.runAfterDelay(DoorWatcherEntity.CLOSE_TICKS + 10, () -> {
            h.assertTrue(e.isRemoved(), "Unclaimed: it went");
            h.succeed();
        });
    }

    /** Worms of Star: glowing, named, tagged, going for the bearer, and only out of Peaceful. */
    static void worms(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        floor(h, 3, 3, 7);
        Vec3 at = h.absoluteVec(new Vec3(3.5, 1, 3.5));
        int made = DoorWatcher.letOutWorms(sl, p, at, 3);
        if (sl.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            h.assertTrue(made == 0, "Peaceful: none");
            h.succeed();
            return;
        }
        h.assertTrue(made == 3, "Three worms: " + made);
        var found = sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(at.x - 8, at.y - 8, at.z - 8, at.x + 8, at.y + 8, at.z + 8),
                DoorWatcher::isWorm);
        h.assertTrue(found.size() == 3, "Tagged as Worms of Star: " + found.size());
        for (var m : found) {
            h.assertTrue(m.getTarget() == p, "Going for the bearer");
            m.discard();
        }
        h.succeed();
    }
}
