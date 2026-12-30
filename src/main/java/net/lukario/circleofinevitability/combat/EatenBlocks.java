package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Real blocks that are gone for a while and then come back: a place that is eaten, a hole torn into the world, a wall that is not there
 * for five minutes. Made for many blocks at once: they go and come a few hundred each tick, so the server does not stutter.
 *
 *   EatenBlocks.sphere(caster, sl, center, 12, 6000)           // everything within 12 blocks, back after 5 minutes
 *   EatenBlocks.bowl(caster, sl, ground, 24, 5, 8, 6000)       // a wide hollow: 5 deep in the middle, and whatever stands up to 8 above it
 *   EatenBlocks.eat(caster, sl, pos, 6000)                     // one block, now. False: it stays
 *   EatenBlocks.isEaten(sl, pos)   EatenBlocks.original(sl, pos)   EatenBlocks.restore(sl, pos)   EatenBlocks.restoreAll(sl)
 *
 * Left alone: whatever holds something (chests, furnaces, signs, every block entity), what a painting, an item frame or a leash hangs on, and
 * what cannot be broken. Water and lava go too.
 * Nothing drops, nothing round the hole falls or flows by itself. Who may: as in BlockAging (the mobGriefing rule, spawn protection).
 *
 * NOTHING IS LOST. What stood there is saved with the world, and written to the disk before the first block goes. A server that stops
 * or crashes meanwhile brings the blocks back when their time is up, or as soon as somebody is near again. What a player builds in the
 * hole stays theirs. Sand that fell in is dropped as an item. Whoever stands in the hole is lifted up with the ground as it returns; with no
 * room above them, the block waits until they have left.
 *
 * It has no look of its own. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EatenBlocks {

    /** No more blocks than this are gone at once in one dimension. */
    public static int MOST = 60000;
    /** So many go, and so many come back, in one tick. */
    public static int EATS_PER_TICK = 1200, RETURNS_PER_TICK = 800;
    /** Somebody stands where a block has to come back: tried again after this long (ticks). */
    private static final int LATER = 60;
    /** Nothing round it notices: nothing pops off, falls, flows or drops. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;

    /** One place. Written down before it is eaten (gone), and kept until the chunk with the returned block is saved (back). */
    private static final class Hole {
        BlockState original;
        long until;
        boolean gone, back;

        Hole(BlockState original, long until) {
            this.original = original;
            this.until = until;
        }
    }

    /** A place that is being eaten, from its middle outward, as soon as it has been written down. */
    private record Meal(@Nullable LivingEntity cause, List<BlockPos> blocks, long until, CompletableFuture<?> written, int[] next) {}

    private static final Map<ServerLevel, List<Meal>> MEALS = new HashMap<>();
    /** What is on its way back, the lowest first. */
    private static final Map<ServerLevel, Deque<BlockPos>> RETURNING = new HashMap<>();

    private EatenBlocks() {}

    // =========================
    // Eating
    // =========================

    /** Everything within 'radius' of 'center' goes in the next ticks, for 'ticks'. How many blocks that will be. */
    public static int sphere(@Nullable LivingEntity cause, ServerLevel sl, Vec3 center, double radius, int ticks) {
        int reach = (int) Math.ceil(radius);
        BlockPos middle = BlockPos.containing(center);
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -reach, -reach), middle.offset(reach, reach, reach)))
            if (Vec3.atCenterOf(pos).distanceToSqr(center) <= radius * radius && isEdible(cause, sl, pos)) blocks.add(pos.immutable());
        return begin(cause, sl, blocks, center, ticks);
    }

    /** The ground within 'radius' goes: 'deep' blocks in the middle and two at the rim, and what stands there up to 'high' blocks above 'ground'. */
    public static int bowl(@Nullable LivingEntity cause, ServerLevel sl, Vec3 ground, double radius, int deep, int high, int ticks) {
        int reach = (int) Math.ceil(radius);
        BlockPos middle = BlockPos.containing(ground);
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            double away = Math.sqrt(x * x + z * z);
            if (away > radius) continue;
            int down = 2 + (int) Math.round((Math.max(2, deep) - 2) * (1 - away / radius));
            for (int y = -down; y < high; y++) {
                BlockPos pos = middle.offset(x, y, z);
                if (isEdible(cause, sl, pos)) blocks.add(pos);
            }
        }
        return begin(cause, sl, blocks, ground, ticks);
    }

    /** Exactly these blocks, from the middle outward: a shaft, a wall, whatever shape you work out. How many go. */
    public static int these(@Nullable LivingEntity cause, ServerLevel sl, java.util.Collection<BlockPos> which, Vec3 middle, int ticks) {
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : which) if (isEdible(cause, sl, pos)) blocks.add(pos.immutable());
        return begin(cause, sl, blocks, middle, ticks);
    }

    /** One block, now. False: it may not go, or there is nothing. */
    public static boolean eat(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos, int ticks) {
        if (!BlockAging.mayAge(cause, sl) || hangs(sl, List.of(pos)).contains(pos)) return false;
        Holes holes = sl.getDataStorage().computeIfAbsent(Holes.TYPE);
        boolean eaten = goes(cause, sl, holes, pos.immutable(), sl.getGameTime() + ticks);
        holes.setDirty();
        return eaten;
    }

    private static int begin(@Nullable LivingEntity cause, ServerLevel sl, List<BlockPos> blocks, Vec3 middle, int ticks) {
        if (blocks.isEmpty() || !BlockAging.mayAge(cause, sl)) return 0;
        Holes holes = sl.getDataStorage().computeIfAbsent(Holes.TYPE);
        blocks.removeAll(hangs(sl, blocks));
        blocks.sort(Comparator.comparingDouble(pos -> Vec3.atCenterOf(pos).distanceToSqr(middle)));
        int room = Math.max(0, MOST - holes.count());
        if (blocks.size() > room) blocks = new ArrayList<>(blocks.subList(0, room));
        long until = sl.getGameTime() + ticks;
        for (BlockPos pos : blocks) if (holes.at(pos) == null) holes.put(pos, new Hole(sl.getBlockState(pos), until));
        holes.setDirty();
        MEALS.computeIfAbsent(sl, level -> new ArrayList<>()).add(new Meal(cause, blocks, until, sl.getDataStorage().scheduleSave(), new int[1]));
        return blocks.size();
    }

    /** Something is there, it holds nothing, it can be broken, and this one may change it. */
    private static boolean isEdible(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos) {
        if (!sl.isLoaded(pos)) return false;
        BlockState state = sl.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && state.getDestroySpeed(sl, pos) >= 0 && !(cause instanceof Player player && !sl.mayInteract(player, pos));
    }

    /** What paintings, item frames and leashes hang on: without it they would drop, and what is dropped is gone before the wall is back. */
    private static Set<BlockPos> hangs(ServerLevel sl, List<BlockPos> blocks) {
        Set<BlockPos> held = new HashSet<>();
        AABB area = new AABB(blocks.getFirst());
        for (BlockPos pos : blocks) area = area.minmax(new AABB(pos));
        for (BlockAttachedEntity one : sl.getEntitiesOfClass(BlockAttachedEntity.class, area.inflate(1)))
            for (BlockPos pos : BlockPos.betweenClosed(one.getBoundingBox().inflate(0.2))) held.add(pos.immutable());
        return held;
    }

    private static boolean goes(@Nullable LivingEntity cause, ServerLevel sl, Holes holes, BlockPos pos, long until) {
        BlockAging.restore(sl, pos);                                            // what comes back is what it was before it aged
        Hole hole = holes.at(pos);
        boolean stillGone = hole != null && hole.gone && !hole.back;            // water ran into an older hole: that is not what stood here
        if (!isEdible(cause, sl, pos)) {
            if (hole != null && !stillGone) holes.forget(pos);
            return false;
        }
        if (!stillGone) {
            if (hole == null && holes.count() >= MOST) return false;
            holes.put(pos, hole = new Hole(sl.getBlockState(pos), until));
        }
        hole.gone = true;
        hole.until = Math.max(hole.until, until);
        return sl.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIETLY);
    }

    // =========================
    // What it was
    // =========================

    private static @Nullable Hole hole(ServerLevel sl, BlockPos pos) {
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        Hole hole = holes == null ? null : holes.at(pos);
        return hole != null && hole.gone && !hole.back ? hole : null;
    }

    public static boolean isEaten(ServerLevel sl, BlockPos pos) {
        return hole(sl, pos) != null;
    }

    /** What stood here before it was eaten, or null. */
    public static @Nullable BlockState original(ServerLevel sl, BlockPos pos) {
        Hole hole = hole(sl, pos);
        return hole == null ? null : hole.original;
    }

    /** It is back, now. False: it was not eaten, or a player has built something else here. */
    public static boolean restore(ServerLevel sl, BlockPos pos) {
        Hole hole = hole(sl, pos);
        return hole != null && sl.isLoaded(pos) && comesBack(sl, sl.getDataStorage().computeIfAbsent(Holes.TYPE), pos, hole);
    }

    /** Everything that is gone in this dimension and near enough to somebody to be loaded; the rest as soon as it is loaded. */
    public static void restoreAll(ServerLevel sl) {
        MEALS.remove(sl);
        RETURNING.remove(sl);
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        if (holes == null) return;
        for (Map<BlockPos, Hole> chunk : List.copyOf(holes.chunks.values())) for (Map.Entry<BlockPos, Hole> one : List.copyOf(chunk.entrySet())) {
            one.getValue().until = 0;
            if (!one.getValue().back && sl.isLoaded(one.getKey())) comesBack(sl, holes, one.getKey(), one.getValue());
        }
        holes.setDirty();
    }

    private static boolean comesBack(ServerLevel sl, Holes holes, BlockPos pos, Hole hole) {
        BlockState now = sl.getBlockState(pos);
        holes.setDirty();
        if (!now.canBeReplaced() && !(now.getBlock() instanceof FallingBlock) || now == hole.original) {        // built on, or never eaten
            holes.forget(pos);
            return false;
        }
        if (now.getBlock() instanceof FallingBlock) Block.popResource(sl, pos, new ItemStack(now.getBlock()));
        hole.back = true;                                                       // remembered until the chunk is on the disk with it
        return sl.setBlock(pos, hole.original, QUIETLY);
    }

    /** Someone would be stuck in it. */
    private static boolean isInTheWay(ServerLevel sl, BlockPos pos, Hole hole) {
        return !hole.original.getCollisionShape(sl, pos).isEmpty() && !standing(sl, pos).isEmpty();
    }

    private static List<LivingEntity> standing(ServerLevel sl, BlockPos pos) {
        return sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos), one -> one.isAlive() && !one.isSpectator());
    }

    /** The lowest blocks come first, so whoever is in the hole rides up on them and is not walled in down there. False: there is no room above. */
    private static boolean lifted(ServerLevel sl, BlockPos pos, Hole hole) {
        double top = pos.getY() + hole.original.getCollisionShape(sl, pos).max(Direction.Axis.Y);
        for (LivingEntity one : standing(sl, pos)) {
            if (one.isPassenger()) continue;                                    // goes up with what carries it
            if (!sl.noCollision(one, one.getBoundingBox().move(0, top - one.getY(), 0))) return false;
            one.teleportTo(one.getX(), top, one.getZ());
            one.resetFallDistance();
        }
        return standing(sl, pos).isEmpty();
    }

    // =========================
    // Moments
    // =========================

    @SubscribeEvent
    public static void onEatenBlocksTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel sl)) return;
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        if (holes == null || holes.chunks.isEmpty()) return;
        if (MEALS.containsKey(sl)) eats(sl, holes);
        Deque<BlockPos> returning = RETURNING.get(sl);
        if (returning != null) returns(sl, holes, returning);
        else if (sl.getGameTime() % 20 == 0) looksForDue(sl, holes);
    }

    private static void eats(ServerLevel sl, Holes holes) {
        List<Meal> meals = MEALS.get(sl);
        int left = EATS_PER_TICK;
        for (Meal meal : List.copyOf(meals)) {
            if (!meal.written.isDone()) continue;
            for (; left > 0 && meal.next[0] < meal.blocks.size(); left--) goes(meal.cause, sl, holes, meal.blocks.get(meal.next[0]++), meal.until);
            holes.setDirty();
            if (meal.next[0] >= meal.blocks.size()) meals.remove(meal);
        }
        if (meals.isEmpty()) MEALS.remove(sl);
    }

    private static void looksForDue(ServerLevel sl, Holes holes) {
        long now = sl.getGameTime();
        List<BlockPos> due = new ArrayList<>();
        for (Map<BlockPos, Hole> chunk : holes.chunks.values()) {
            if (!sl.isLoaded(chunk.keySet().iterator().next())) continue;
            chunk.forEach((pos, hole) -> {
                if (hole.until <= now && !hole.back) due.add(pos);
            });
        }
        if (due.isEmpty()) return;
        due.sort(Comparator.comparingInt(BlockPos::getY));
        RETURNING.put(sl, new ArrayDeque<>(due));
    }

    private static void returns(ServerLevel sl, Holes holes, Deque<BlockPos> returning) {
        for (int i = 0; i < RETURNS_PER_TICK && !returning.isEmpty(); i++) {
            BlockPos pos = returning.poll();
            Hole hole = holes.at(pos);
            if (hole == null || hole.back || !sl.isLoaded(pos)) continue;
            if (isInTheWay(sl, pos, hole) && !lifted(sl, pos, hole)) hole.until = sl.getGameTime() + LATER;
            else comesBack(sl, holes, pos, hole);
        }
        if (returning.isEmpty()) RETURNING.remove(sl);
    }

    /** The returned blocks of this chunk are on the disk now: nobody needs to remember them any more. */
    @SubscribeEvent
    public static void onEatenBlocksChunkSaved(ChunkDataEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        if (holes != null) holes.forgetReturned(event.getChunk().getPos().pack());
    }

    /** What somebody builds in the hole is theirs. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onEatenBlocksPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || !(event.getEntity() instanceof ServerPlayer)) return;
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        if (holes != null) holes.forget(event.getPos());
    }

    /** What came back and was then mined, pushed or grown on is settled: a restart must not bring it a second time. */
    @SubscribeEvent
    public static void onEatenBlocksChanged(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        Hole hole = holes == null || holes.count == 0 ? null : holes.at(event.getPos());
        if (hole != null && hole.back && event.getState() != hole.original) holes.forget(event.getPos());
    }

    @SubscribeEvent
    public static void onEatenBlocksServerStopped(ServerStoppedEvent event) {
        MEALS.clear();
        RETURNING.clear();
    }

    // =========================
    // On the disk
    // =========================

    /** What a restart does: all that is remembered here goes through its saved form (for the game tests). */
    public static void reload(ServerLevel sl) {
        Holes holes = sl.getDataStorage().get(Holes.TYPE);
        if (holes != null) sl.getDataStorage().set(Holes.TYPE, Holes.read(holes.write()));
    }

    /** Kept with each dimension: every hole in it, by chunk. */
    static final class Holes extends SavedData {
        static final SavedDataType<Holes> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "eaten_blocks"),
                Holes::new, CompoundTag.CODEC.xmap(Holes::read, Holes::write), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

        private static final String KINDS = "kinds", WHAT = "what", WHERE = "where", UNTIL = "until";

        private final Map<Long, Map<BlockPos, Hole>> chunks = new HashMap<>();
        private int count;

        int count() {
            return count;
        }

        private @Nullable Hole at(BlockPos pos) {
            Map<BlockPos, Hole> chunk = chunks.get(ChunkPos.pack(pos));
            return chunk == null ? null : chunk.get(pos);
        }

        private void put(BlockPos pos, Hole hole) {
            if (chunks.computeIfAbsent(ChunkPos.pack(pos), chunk -> new HashMap<>()).put(pos, hole) == null) count++;
        }

        private void forget(BlockPos pos) {
            Map<BlockPos, Hole> chunk = chunks.get(ChunkPos.pack(pos));
            if (chunk == null || chunk.remove(pos) == null) return;
            count--;
            if (chunk.isEmpty()) chunks.remove(ChunkPos.pack(pos));
            setDirty();
        }

        private void forgetReturned(long where) {
            Map<BlockPos, Hole> chunk = chunks.get(where);
            if (chunk == null) return;
            int before = chunk.size();
            chunk.values().removeIf(hole -> hole.back);
            if (chunk.size() == before) return;
            count -= before - chunk.size();
            if (chunk.isEmpty()) chunks.remove(where);
            setDirty();
        }

        CompoundTag write() {
            Map<BlockState, Integer> kinds = new HashMap<>();
            ListTag palette = new ListTag();
            int[] what = new int[count];
            long[] where = new long[count], until = new long[count];
            int i = 0;
            for (Map<BlockPos, Hole> chunk : chunks.values()) for (Map.Entry<BlockPos, Hole> one : chunk.entrySet()) {
                what[i] = kinds.computeIfAbsent(one.getValue().original, state -> {
                    palette.add(NbtUtils.writeBlockState(state));
                    return palette.size() - 1;
                });
                where[i] = one.getKey().asLong();
                until[i++] = one.getValue().until;
            }
            CompoundTag tag = new CompoundTag();
            tag.put(KINDS, palette);
            tag.putIntArray(WHAT, what);
            tag.putLongArray(WHERE, where);
            tag.putLongArray(UNTIL, until);
            return tag;
        }

        static Holes read(CompoundTag tag) {
            Holes holes = new Holes();
            List<BlockState> palette = new ArrayList<>();
            for (var kind : tag.getListOrEmpty(KINDS)) palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) kind));
            int[] what = tag.getIntArray(WHAT).orElse(new int[0]);
            long[] where = tag.getLongArray(WHERE).orElse(new long[0]), until = tag.getLongArray(UNTIL).orElse(new long[0]);
            for (int i = 0; i < Math.min(what.length, Math.min(where.length, until.length)); i++) {
                BlockState state = what[i] < 0 || what[i] >= palette.size() ? Blocks.AIR.defaultBlockState() : palette.get(what[i]);
                if (state.isAir()) continue;                                    // a block of a mod that is not there any more
                Hole hole = new Hole(state, until[i]);
                hole.gone = true;
                holes.put(BlockPos.of(where[i]), hole);
            }
            return holes;
        }
    }
}
