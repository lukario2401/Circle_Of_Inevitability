package net.lukario.circleofinevitability.client.mixin;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/** The game's own test runner, which only runs on a test server: two of its habits made our game tests fail at random. */
@Mixin(GameTestInfo.class)
abstract class GameTestInfoMixin {
    /** The "padding" that build.gradle (testRoom) gives a test without its own. No test asks for this number itself. */
    private static final int COI_DEFAULT_ROOM = 25;
    /** With padding a test hangs in the air. Without, it stands this far above the ground: so a default one gets ground there. */
    private static final int COI_GROUND_BELOW = 3, COI_GROUND_REACH = 16;
    /** Blocks round a test's structure that tick with it. */
    private static final double COI_TICKS_AROUND = 16;
    /** Ticks a test waits for them before it starts anyway. */
    private static final int COI_WAITS_AT_MOST = 400;

    @Unique private int coi$waited;

    @Shadow private boolean started;

    @Shadow @Final private Object2LongMap<Runnable> runAtTickTimeMap;

    /**
     * A runAfterDelay inside a runAfterDelay adds to the map while the game walks through it, which now and then crashed the
     * server or lost a check. So it walks through a copy.
     */
    @Redirect(method = "tickInternal", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/ObjectSet;iterator()Lit/unimi/dsi/fastutil/objects/ObjectIterator;", ordinal = 0, remap = false))
    private ObjectIterator<Object2LongMap.Entry<Runnable>> coi$walksThroughACopy(ObjectSet<Object2LongMap.Entry<Runnable>> scheduled) {
        ObjectArrayList<Object2LongMap.Entry<Runnable>> copy = new ObjectArrayList<>();
        for (Object2LongMap.Entry<Runnable> entry : scheduled)
            copy.add(new it.unimi.dsi.fastutil.objects.AbstractObject2LongMap.BasicEntry<>(entry.getKey(), entry.getLongValue()));
        ObjectIterator<Object2LongMap.Entry<Runnable>> walk = copy.iterator();
        return new ObjectIterator<>() {
            private Object2LongMap.Entry<Runnable> at;

            @Override public boolean hasNext() { return walk.hasNext(); }

            @Override public Object2LongMap.Entry<Runnable> next() { return at = walk.next(); }

            @Override public void remove() { runAtTickTimeMap.removeLong(at.getKey()); }
        };
    }

    /** Ground for whatever falls, and for spells that look for some, as every test had before it got room. */
    @Inject(method = "startTest", at = @At("HEAD"))
    private void coi$ground(CallbackInfo done) {
        GameTestInfo self = (GameTestInfo) (Object) this;
        if (self.getTest().padding() != COI_DEFAULT_ROOM) return;
        BlockPos under = self.getTestOrigin().below(COI_GROUND_BELOW);
        for (BlockPos pos : BlockPos.betweenClosed(under.offset(-COI_GROUND_REACH, 0, -COI_GROUND_REACH), under.offset(COI_GROUND_REACH + 2, 0, COI_GROUND_REACH + 2)))
            self.getLevel().setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
    }

    /**
     * The game only ticks the chunks of the structure itself: a creature a block outside it stood still when a chunk ended
     * there, and one ten blocks off was not found at all.
     */
    @Inject(method = "startExecution", at = @At("TAIL"))
    private void coi$ticksAround(int delay, CallbackInfoReturnable<GameTestInfo> done) {
        ServerLevel level = ((GameTestInfo) (Object) this).getLevel();
        coi$chunksAround().forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true));
    }

    /** Those chunks take a moment to come alive, longer on a busy machine: the test starts when they have. */
    @Inject(method = "tickInternal", at = @At("HEAD"), cancellable = true)
    private void coi$waitsForThem(CallbackInfo tick) {
        if (started || coi$waited >= COI_WAITS_AT_MOST) return;
        ServerLevel level = ((GameTestInfo) (Object) this).getLevel();
        if (coi$chunksAround().allMatch(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()))) return;
        coi$waited++;
        tick.cancel();
    }

    @Unique
    private Stream<ChunkPos> coi$chunksAround() {
        AABB room = ((GameTestInfo) (Object) this).getStructureBounds().inflate(COI_TICKS_AROUND);
        return ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(room.minX, room.minY, room.minZ)),
                ChunkPos.containing(BlockPos.containing(room.maxX, room.maxY, room.maxZ)));
    }
}
