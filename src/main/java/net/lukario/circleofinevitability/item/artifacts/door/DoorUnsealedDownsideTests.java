package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.function.ToDoubleFunction;

/**
 * Real-server checks that the Door's four downsides hit harder while it is unsealed (DoorWatcher.unsealedScale, read
 * from DoorUnsealed.downsideScale). Registered as door_unsealed_downside_* in DoorUnsealedGameTests, run with -PdoorUnsealedTests (or -PdoorTests).
 *
 * They do not unseal anything: they swap DoorWatcher.scaleSource (the seam every downside reads its scale through) for
 * a fake that answers 'rig.scale' for the test player alone, and put it back when the test ends. So they check the
 * downsides' side of the contract whatever form or swap rules the unsealed core settles on.
 */
final class DoorUnsealedDownsideTests {
    private DoorUnsealedDownsideTests() {}

    private static final float EPS = 1e-4f;

    /** A test player and the unsealed scale the fake seam answers for them (1 = sealed). */
    static final class Rig {
        final ServerPlayer p;
        float scale = 1f;

        Rig(ServerPlayer p) {
            this.p = p;
        }
    }

    private static Rig rig(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        Rig rig = new Rig(p);
        ToDoubleFunction<Player> old = DoorWatcher.scaleSource;
        DoorWatcher.scaleSource = who -> who == p ? rig.scale : old.applyAsDouble(who);
        h.addCleanup(ok -> {
            DoorWatcher.scaleSource = old;
            DoorWatcher.dismiss(p, true);
            CompoundTag state = DoorUniqueness.UNIQUENESS.state(p);
            DoorWatcher.gain(state, -DoorWatcher.MAX);
            state.remove(DoorWatcher.SCRAMBLED);
            state.remove(DoorWatcher.COOLDOWN);
            p.getPersistentData().remove(DoorStillness.LOST);
            DoorStillness.reset(p);
        });
        return rig;
    }

    private static Wielder carry(ServerPlayer p) {
        p.getInventory().add(DoorGameTests.key());
        Wielder w = DoorUniqueness.UNIQUENESS.wielder((ServerLevel) p.level(), p,
                SealedArtifacts.carried(p, DoorUniqueness.UNIQUENESS.id()));
        DoorWatcher.remember(w);
        return w;
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < EPS;
    }

    // =========================
    // The scale itself
    // =========================

    /** 1 while sealed; the core's scale once unsealed, never below 1 or above SCALE_MAX; 1 for anyone exempt. */
    static void scale(GameTestHelper h) {
        Rig rig = rig(h);
        ServerPlayer p = rig.p;
        p.getInventory().add(DoorGameTests.key());
        h.assertTrue(DoorWatcher.unsealedScale(p) == 1f, "Sealed: no change");
        rig.scale = 1.5f;
        h.assertTrue(near(DoorWatcher.unsealedScale(p), 1.5f), "Unsealed: the core's scale");
        rig.scale = 10f;
        h.assertTrue(DoorWatcher.unsealedScale(p) == DoorWatcher.SCALE_MAX, "Never past SCALE_MAX");
        rig.scale = Float.NaN;
        h.assertTrue(DoorWatcher.unsealedScale(p) == 1f, "A broken scale changes nothing");
        rig.scale = .5f;
        h.assertTrue(DoorWatcher.unsealedScale(p) == 1f, "A scale below 1 never softens the downsides");
        rig.scale = 1.5f;
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.UNSHADOWED_HELMET.get()));
        h.assertTrue(DoorWatcher.unsealedScale(p) == 1f, "Under the Unshadowed helmet: nothing to make worse");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(DoorWatcher.unsealedScale(p) == 1f, "Creative: nothing to make worse");
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(DoorWatcher.unsealedScale(null) == 1f, "No player: 1");
        h.succeed();
    }

    // =========================
    // Someone Is Watching: the stars notice faster
    // =========================

    /** The same door draws SCALE times the attention unsealed; worms and the Watcher come more often, within caps. */
    static void watchFaster(GameTestHelper h) {
        Rig rig = rig(h);
        ServerPlayer p = rig.p;
        ServerLevel sl = h.getLevel();
        Wielder w = carry(p);
        CompoundTag state = w.state();
        float sky = DoorWatcher.sky(sl, p);

        DoorWatcher.gain(state, -DoorWatcher.MAX);
        DoorWatcher.doorOpened(p, sl, p.position(), 32);
        float sealed = DoorWatcher.attention(state);
        h.assertTrue(near(sealed, DoorWatcher.doorAttention(32) * sky), "Sealed: the old attention per door, got " + sealed);

        DoorWatcher.gain(state, -DoorWatcher.MAX);
        rig.scale = 1.5f;
        DoorWatcher.doorOpened(p, sl, p.position(), 32);
        float unsealed = DoorWatcher.attention(state);
        h.assertTrue(near(unsealed, sealed * 1.5f), "Unsealed: 1.5 times the attention, got " + unsealed + " vs " + sealed);
        h.assertTrue(DoorWatcher.stage(unsealed) == 0, "One door still does not get you noticed");

        // what comes out of the doors, and the Watcher
        h.assertTrue(near(DoorWatcher.wormChance(1, 1f, 1f), DoorWatcher.WORM_CHANCE[1]), "Sealed worm chance unchanged");
        h.assertTrue(near(DoorWatcher.wormChance(1, 1f, 1.5f), DoorWatcher.WORM_CHANCE[1] * 1.5f), "Unsealed: more worms");
        h.assertTrue(DoorWatcher.wormChance(4, 1f, 3f) == DoorWatcher.WORM_CHANCE_CAP, "Worms never past WORM_CHANCE_CAP");
        h.assertTrue(near(DoorWatcher.wormChance(2, .5f, 1.5f), DoorWatcher.WORM_CHANCE[2] * .5f * 1.5f), "The Door's strength still counts");
        h.assertTrue(near(DoorWatcher.manifestChance(1f, 1f), DoorWatcher.MANIFEST_PER_SECOND), "Sealed Watcher odds unchanged");
        h.assertTrue(near(DoorWatcher.manifestChance(1f, 1.5f), DoorWatcher.MANIFEST_PER_SECOND * 1.5f), "Unsealed: it comes sooner");
        h.assertTrue(near(DoorWatcher.manifestChance(0f, .2f), DoorWatcher.MANIFEST_PER_SECOND * .25f), "Never below the old floor");

        // the Unshadowed helmet still blocks it all, unsealed or not
        DoorWatcher.gain(state, -DoorWatcher.MAX);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.UNSHADOWED_HELMET.get()));
        DoorWatcher.doorOpened(p, sl, p.position(), 32);
        h.assertTrue(DoorWatcher.attention(state) == 0, "Unshadowed and unsealed: nothing notices the door");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        h.succeed();
    }

    // =========================
    // Lost Coordinates: doors miss more often
    // =========================

    /** The miss chance is multiplied by the scale, up to MISS_CAP_UNSEALED; same seeds miss at least as often. */
    static void lostMore(GameTestHelper h) {
        h.assertTrue(near(DoorLostCoordinates.scaled(.12f, 1f), .12f), "Sealed: unchanged");
        h.assertTrue(near(DoorLostCoordinates.scaled(.12f, 1.5f), .18f), "Unsealed: 1.5 times");
        h.assertTrue(DoorLostCoordinates.scaled(.9f, 1f) == DoorLostCoordinates.MISS_CAP, "Sealed cap unchanged");
        h.assertTrue(DoorLostCoordinates.scaled(.7f, 1.5f) == DoorLostCoordinates.MISS_CAP_UNSEALED, "Unsealed cap");
        h.assertTrue(DoorLostCoordinates.MISS_CAP_UNSEALED > DoorLostCoordinates.MISS_CAP && DoorLostCoordinates.MISS_CAP_UNSEALED < 1f,
                "Unsealed doors can miss more, but never every time");

        Rig rig = rig(h);
        ServerPlayer p = rig.p;
        ServerLevel sl = h.getLevel();
        carry(p);
        float sealed = DoorLostCoordinates.missChance(p, 2);
        rig.scale = 1.5f;
        float unsealed = DoorLostCoordinates.missChance(p, 2);
        h.assertTrue(near(unsealed, sealed * 1.5f), "A carried, unsealed Door: 1.5 times the miss chance, got " + unsealed + " vs " + sealed);
        h.assertTrue(DoorLostCoordinates.missChance(p, 1e6) <= DoorLostCoordinates.MISS_CAP_UNSEALED, "Never past the unsealed cap");

        // the same rolls on open ground: every sealed miss is still a miss unsealed, and there are more of them
        for (int x = 0; x <= 16; x++)
            for (int z = 0; z <= 16; z++) {
                sl.setBlock(h.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 1; y <= 3; y++) sl.setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 3);
            }
        Vec3 target = h.absoluteVec(new Vec3(8.5, 1, 8.5));
        int sealedMisses = 0, unsealedMisses = 0;
        for (int seed = 0; seed < 400; seed++) {              // (spread out: the first rolls of seeds 0, 1, 2... are all alike)
            boolean a = DoorLostCoordinates.roll(p, sl, target, 2, DoorLostCoordinates.scaled(DoorLostCoordinates.MISS_CHANCE, 1f),
                    false, RandomSource.create(seed * 0x9E3779B97F4A7C15L)).missed();
            boolean b = DoorLostCoordinates.roll(p, sl, target, 2, DoorLostCoordinates.scaled(DoorLostCoordinates.MISS_CHANCE, 1.5f),
                    false, RandomSource.create(seed * 0x9E3779B97F4A7C15L)).missed();
            if (a) sealedMisses++;
            if (b) unsealedMisses++;
            h.assertTrue(!a || b, "A door that misses sealed also misses unsealed (seed " + seed + ")");
        }
        h.assertTrue(unsealedMisses > sealedMisses, "Unsealed doors miss more: " + unsealedMisses + " vs " + sealedMisses);
        h.succeed();
    }

    // =========================
    // The Wild Door: a bit more often
    // =========================

    /** Gaps between wild casts shrink by rate(scale) (1.3 at 1.5): sooner, but only a bit. */
    static void wildSooner(GameTestHelper h) {
        h.assertTrue(DoorWildCasting.rate(1f) == 1f, "Sealed: same gaps");
        h.assertTrue(near(DoorWildCasting.rate(1.5f), 1.3f), "Unsealed 1.5: gaps 1.3 times shorter");
        h.assertTrue(DoorWildCasting.rate(1.5f) < 1.5f, "Only a bit more often: less than the full scale");

        Rig rig = rig(h);
        ServerPlayer p = rig.p;
        long now = h.getLevel().getGameTime();
        long sealedSum = 0, unsealedSum = 0;
        int runs = 200;
        float rate = DoorWildCasting.rate(1.5f);
        for (int i = 0; i < runs; i++) {
            rig.scale = 1f;
            long a = firstGap(p, now);
            rig.scale = 1.5f;
            long b = firstGap(p, now);
            h.assertTrue(a >= DoorWildCasting.GAP_MIN && a <= DoorWildCasting.GAP_MAX, "Sealed gap in range: " + a);
            h.assertTrue(b >= Math.round(DoorWildCasting.GAP_MIN / rate) && b <= Math.round(DoorWildCasting.GAP_MAX / rate),
                    "Unsealed gap in its shorter range: " + b);
            sealedSum += a;
            unsealedSum += b;
        }
        h.assertTrue(unsealedSum < sealedSum, "Unsealed, wild casts come sooner on average: " + unsealedSum / runs + " s vs " + sealedSum / runs + " s");
        h.succeed();
    }

    /** Seconds until the first wild cast on a fresh schedule for 'p' (the Door held, strength 1). */
    private static long firstGap(ServerPlayer p, long now) {
        CompoundTag state = new CompoundTag();
        DoorWildCasting.tick(p, state, 1f, now);
        return (state.getLongOr(DoorWildCasting.NEXT, now) - now) / 20L;
    }

    // =========================
    // Standing still: the timer comes sooner, and never jumps
    // =========================

    /** Unsealed at 1.5: the whisper at 16 s, the timer at 24 s, then a full TIMER_SECONDS before the drop. */
    static void stillSooner(GameTestHelper h) {
        h.assertTrue(DoorStillness.graceSeconds(1f) == DoorStillness.GRACE_SECONDS, "Sealed grace unchanged");
        h.assertTrue(DoorStillness.whisperSeconds(1f) == DoorStillness.WHISPER_SECONDS, "Sealed whisper unchanged");
        h.assertTrue(DoorStillness.graceSeconds(1.5f) == 24 && DoorStillness.whisperSeconds(1.5f) == 16, "Unsealed 1.5: 16 s and 24 s");
        h.assertTrue(DoorStillness.graceSeconds(DoorWatcher.SCALE_MAX) >= DoorStillness.MIN_GRACE_SECONDS, "Never below MIN_GRACE_SECONDS");
        h.assertTrue(DoorStillness.whisperSeconds(DoorWatcher.SCALE_MAX) < DoorStillness.graceSeconds(DoorWatcher.SCALE_MAX),
                "The whisper always comes before the timer");

        Rig rig = rig(h);
        ServerPlayer p = rig.p;
        rig.scale = 1.5f;
        int grace = DoorStillness.graceSeconds(1.5f);
        h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.STILL, "The first second sets the spot");
        int whisperAt = -1, timerAt = -1, shutAt = -1;
        for (int s = 1; s <= grace + DoorStillness.TIMER_SECONDS; s++) {
            DoorStillness.Outcome o = DoorStillness.second(p, true, () -> false);
            if (o == DoorStillness.Outcome.WHISPER) whisperAt = s;
            if (o == DoorStillness.Outcome.TIMER_STARTED) timerAt = s;
            if (o == DoorStillness.Outcome.HELD_SHUT) shutAt = s;
        }
        h.assertTrue(whisperAt == DoorStillness.whisperSeconds(1.5f), "Whisper at " + whisperAt);
        h.assertTrue(timerAt == grace, "Timer at " + timerAt + " s, not " + DoorStillness.GRACE_SECONDS);
        h.assertTrue(shutAt == grace + DoorStillness.TIMER_SECONDS, "A full timer before the floor would open, at " + shutAt);
        h.assertTrue(!DoorStillness.isLost(p), "Held shut: nobody dropped");
        h.succeed();
    }

    /** Unsealing mid-wait starts the timer sooner; unsealing under a running timer never cuts it short. */
    static void stillNoJump(GameTestHelper h) {
        Rig rig = rig(h);
        ServerPlayer p = rig.p;
        int grace = DoorStillness.GRACE_SECONDS, timer = DoorStillness.TIMER_SECONDS;

        // a running timer (sealed, 3 s in), then unsealed: it still runs its full length
        DoorStillness.second(p, true, () -> false);
        for (int s = 1; s <= grace + 3; s++) DoorStillness.second(p, true, () -> false);
        h.assertTrue(DoorStillness.stillSeconds(p) == grace + 3, "Three seconds into the timer");
        rig.scale = 1.5f;
        for (int s = grace + 4; s < grace + timer; s++)
            h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.TICKING, "Still ticking at " + s);
        h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.HELD_SHUT, "Ends on time, no sooner");

        // walk off, stand sealed past the unsealed grace but short of the sealed one, then unseal: the timer starts at once, in full
        p.setPos(p.getX() + DoorStillness.MOVE_RADIUS + 2, p.getY(), p.getZ());
        rig.scale = 1f;
        h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.MOVED, "Moved: the clock starts over");
        int waited = DoorStillness.graceSeconds(1.5f) + 2;
        for (int s = 1; s <= waited; s++)
            h.assertTrue(DoorStillness.second(p, true, () -> false) != DoorStillness.Outcome.TIMER_STARTED, "Sealed: no timer yet at " + s);
        rig.scale = 1.5f;
        h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.TIMER_STARTED, "Unsealed past its grace: the timer appears");
        for (int s = 1; s < timer; s++)
            h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.TICKING, "A full countdown, second " + s);
        h.assertTrue(DoorStillness.second(p, true, () -> false) == DoorStillness.Outcome.HELD_SHUT, "Then the floor would open");
        h.succeed();
    }
}
