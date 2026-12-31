package net.lukario.circleofinevitability.combat;

import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * A place that is another place for a while: the real blocks round a spot become the blocks round another spot, of this world or another, and
 * later everything is as it was. For a scene copied out of memory, a piece of the deep sea in a desert, a summoned battlefield.
 *
 *   BorrowedBlocks.lend(caster, sl, here, 16, otherLevel, there, 600);      // 16 blocks round 'here' are what is round 'there', 30 seconds
 *   BorrowedBlocks.lend(caster, sl, here, 48, otherLevel, there, BorrowedBlocks.FOR_GOOD);      // and it stays
 *   BorrowedBlocks.turn(caster, sl, here, 48, 1200, (pos, is) -> ...)          // no other place: say what each block becomes for a minute; null leaves it
 *   BorrowedBlocks.isLent(sl, pos)      BorrowedBlocks.giveBack(sl, here)      BorrowedBlocks.giveBackAll(sl)
 *
 * The two spots are laid on each other, so who stands at 'here' stands as on 'there'. No more than DEEP blocks down and HIGH blocks up. Many
 * blocks go a few thousand each tick, from the middle outward.
 *
 * Left alone: chests and everything else that holds something, what a painting or a leash hangs on, and what cannot be broken. Who may: as in
 * BlockAging (the mobGriefing rule, spawn protection). What holds something over there is air here, and portals are not copied.
 *
 * NOTHING IS LOST AND NOTHING IS WON. What stood here is saved with the world before the first block changes, so a server that stops or crashes
 * gives it back. A borrowed block drops nothing, however it is broken, and no bucket takes its water. What a player builds there falls as an
 * item when the time is up. A place lent out twice still gets back what it was at first.
 *
 * It has no look of its own. EatenBlocks is the same for a hole. The guide: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BorrowedBlocks {

    public static final int FOR_GOOD = -1;
    /** No more blocks than this are lent out at once in one dimension, and so many change in one tick. */
    public static int MOST = 300000, PER_TICK = 5000;
    public static int DEEP = 12, HIGH = 24;
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;

    /** One loan: for each place what stood there and what stands there now, as two numbers into the list of kinds. */
    private static final class Loan {
        BlockPos centre = BlockPos.ZERO;
        double radius;
        long until;
        /** Given back. Remembered until the chunks are surely on the disk with it. */
        boolean back;
        int saves;
        /** Read from the disk with 'back' set: only what still is the borrowed block is given back again. */
        boolean careful;
        final List<BlockState> kinds = new ArrayList<>();
        final Map<BlockState, Integer> index = new HashMap<>();
        final Long2LongLinkedOpenHashMap where = new Long2LongLinkedOpenHashMap();
        final LongOpenHashSet built = new LongOpenHashSet();

        int kind(BlockState state) {
            return index.computeIfAbsent(state, one -> {
                kinds.add(one);
                return kinds.size() - 1;
            });
        }

        void put(long pos, BlockState was, BlockState now) { where.put(pos, (long) kind(was) << 32 | kind(now)); }
        BlockState was(long pos) { return kinds.get((int) (where.get(pos) >>> 32)); }
        BlockState now(long pos) { return kinds.get((int) where.get(pos)); }
    }

    /** What still has to change, and into what. */
    private record Job(ServerLevel sl, @Nullable Loan loan, long[] places, BlockState @Nullable [] states, @Nullable CompletableFuture<?> written, int[] next, boolean returns) {}

    private static final List<Job> JOBS = new ArrayList<>();

    private BorrowedBlocks() {}

    /** How many blocks change. 0: it may not be, or both places are the same. */
    public static int lend(@Nullable LivingEntity cause, ServerLevel sl, Vec3 here, double radius, ServerLevel from, Vec3 there, int ticks) {
        SafeSpots.load(from, there, (int) Math.ceil(radius));
        BlockPos centre = BlockPos.containing(here.add(0, .1, 0)), source = BlockPos.containing(there.add(0, .1, 0));
        return turn(cause, sl, here, radius, ticks, (pos, was) -> shown(from, source.offset(pos.subtract(centre))));
    }

    /** What a block becomes; null: it stays. */
    @FunctionalInterface public interface Becomes { @Nullable BlockState of(BlockPos pos, BlockState was); }

    /** The same without a second place: 'into' says what each block round 'here' becomes. */
    public static int turn(@Nullable LivingEntity cause, ServerLevel sl, Vec3 here, double radius, int ticks, Becomes into) {
        if (!BlockAging.mayAge(cause, sl)) return 0;
        Loans loans = sl.getDataStorage().computeIfAbsent(Loans.TYPE);
        BlockPos centre = BlockPos.containing(here.add(0, .1, 0));
        int reach = (int) Math.ceil(radius);
        List<BlockPos> places = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = -Math.min(DEEP, reach); y <= Math.min(HIGH, reach); y++)
            if (x * x + y * y + z * z <= radius * radius) places.add(new BlockPos(x, y, z));
        places.sort(Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.ZERO)));
        Set<BlockPos> hangs = new HashSet<>();
        for (BlockAttachedEntity one : sl.getEntitiesOfClass(BlockAttachedEntity.class, new AABB(centre).inflate(radius + 1)))
            for (BlockPos pos : BlockPos.betweenClosed(one.getBoundingBox().inflate(.2))) hangs.add(pos.immutable());
        int room = MOST - loans.count();
        Loan loan = new Loan();
        loan.centre = centre;
        loan.radius = radius;
        loan.until = sl.getGameTime() + ticks;
        // read everything first: the two places may lie on each other
        LongArrayList change = new LongArrayList();
        List<BlockState> states = new ArrayList<>();
        for (BlockPos off : places) {
            BlockPos pos = centre.offset(off);
            if (change.size() >= room) break;
            if (!sl.isLoaded(pos) || sl.isOutsideBuildHeight(pos) || hangs.contains(pos)) continue;
            EatenBlocks.restore(sl, pos);
            BlockAging.restore(sl, pos);
            BlockState was = sl.getBlockState(pos), now = into.of(pos, was);
            if (now == null || was == now || was.hasBlockEntity() || was.getDestroySpeed(sl, pos) < 0 || cause instanceof Player player && !sl.mayInteract(player, pos)) continue;
            change.add(pos.asLong());
            states.add(now);
            Loan before = loans.of(pos.asLong());
            if (before != null) {                                                       // lent twice: it gets back what it was at first
                was = before.was(pos.asLong());
                before.where.remove(pos.asLong());
                before.built.remove(pos.asLong());
            }
            if (ticks != FOR_GOOD) loan.put(pos.asLong(), was, now);
        }
        if (change.isEmpty()) return 0;
        CompletableFuture<?> written = null;
        if (ticks != FOR_GOOD) {
            loans.all.add(loan);
            loans.setDirty();
            written = sl.getDataStorage().scheduleSave();
        }
        JOBS.add(new Job(sl, ticks == FOR_GOOD ? null : loan, change.toLongArray(), states.toArray(BlockState[]::new), written, new int[1], false));
        return change.size();
    }

    private static BlockState shown(ServerLevel from, BlockPos pos) {
        if (from.isOutsideBuildHeight(pos)) return Blocks.AIR.defaultBlockState();
        BlockState state = from.getBlockState(pos);
        if (state.hasBlockEntity() || state.is(BlockTags.PORTALS)) return Blocks.AIR.defaultBlockState();
        return state.getDestroySpeed(from, pos) < 0 ? Blocks.STONE.defaultBlockState() : state;
    }

    private static @Nullable Loan loan(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl)) return null;
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        return loans == null || loans.all.isEmpty() ? null : loans.of(pos.asLong());
    }

    public static boolean isLent(ServerLevel sl, BlockPos pos) { return loan(sl, pos) != null; }

    /** The loan whose middle is nearest to this spot ends now. */
    public static boolean giveBack(ServerLevel sl, Vec3 here) {
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        if (loans == null) return false;
        Loan best = null;
        for (Loan one : loans.all) if (!one.back && Vec3.atCenterOf(one.centre).distanceTo(here) <= one.radius && (best == null || one.centre.distToCenterSqr(here) < best.centre.distToCenterSqr(here))) best = one;
        if (best == null) return false;
        best.until = 0;
        return true;
    }

    public static void giveBackAll(ServerLevel sl) {
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        if (loans != null) for (Loan one : loans.all) one.until = 0;
    }

    // =========================
    // The work
    // =========================

    @SubscribeEvent
    public static void onBorrowedTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel sl)) return;
        if (!JOBS.isEmpty()) {
            int left = PER_TICK;
            for (Job job : List.copyOf(JOBS)) if (job.sl == sl && left > 0) left = works(job, left);
        }
        if (sl.getGameTime() % 10 != 0) return;
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        if (loans == null || loans.all.isEmpty()) return;
        for (Loan loan : List.copyOf(loans.all)) {
            if (loan.back && !loan.careful || loan.until > sl.getGameTime() || JOBS.stream().anyMatch(job -> job.loan == loan)) continue;
            if (!sl.isLoaded(loan.centre)) continue;
            long[] places = loan.where.keySet().toLongArray();
            java.util.Arrays.sort(places);
            JOBS.add(new Job(sl, loan, places, null, null, new int[1], true));
        }
    }

    private static int works(Job job, int left) {
        if (job.written != null && !job.written.isDone()) return left;
        for (; left > 0 && job.next[0] < job.places.length; left--) {
            int i = job.next[0]++;
            long at = job.places[i];
            BlockPos pos = BlockPos.of(at);
            if (!job.returns) {
                if (job.loan == null || job.loan.where.containsKey(at)) job.sl.setBlock(pos, job.states[i], QUIETLY);
            } else if (job.loan.where.containsKey(at)) returns(job.sl, job.loan, at, pos);
        }
        if (job.next[0] < job.places.length) return left;
        JOBS.remove(job);
        if (job.returns) settles(job.sl, job.loan);
        return left;
    }

    private static void returns(ServerLevel sl, Loan loan, long at, BlockPos pos) {
        if (loan.careful && sl.getBlockState(pos) != loan.now(at)) return;
        EatenBlocks.restore(sl, pos);
        if (loan.built.contains(at)) sl.destroyBlock(pos, true);
        sl.setBlock(pos, loan.was(at), QUIETLY);
        for (Direction side : Direction.values()) {                                      // what ran out over the edge dries up
            BlockPos next = pos.relative(side);
            if (loan.where.containsKey(next.asLong())) continue;
            var fluid = sl.getFluidState(next);
            if (!fluid.isEmpty() && !fluid.isSource()) sl.scheduleTick(next, fluid.getType(), 5);
        }
    }

    /** It is over: nobody is left inside a wall. */
    private static void settles(ServerLevel sl, Loan loan) {
        loan.back = true;
        loan.careful = false;
        sl.getDataStorage().computeIfAbsent(Loans.TYPE).setDirty();
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(loan.centre).inflate(loan.radius), one -> one.isAlive() && !one.isSpectator() && !one.isPassenger())) {
            if (sl.noCollision(one)) continue;
            for (int up = 1; up <= 40; up++) if (sl.noCollision(one, one.getBoundingBox().move(0, up, 0))) {
                one.teleportTo(one.getX(), Math.floor(one.getY()) + up, one.getZ());
                one.resetFallDistance();
                break;
            }
        }
    }

    // =========================
    // Nothing is won
    // =========================

    @SubscribeEvent(priority = Priority.LOW)
    public static boolean onBorrowedBroken(BlockEvent.BreakEvent event) {
        Loan loan = loan(event.getLevel(), event.getPos());
        if (loan == null || loan.back || loan.built.contains(event.getPos().asLong())) return false;
        event.getLevel().setBlock(event.getPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

    @SubscribeEvent
    public static void onBorrowedBlast(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        event.getAffectedBlocks().removeIf(pos -> {
            Loan loan = loan(sl, pos);
            if (loan == null || loan.back || loan.built.contains(pos.asLong())) return false;
            sl.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return true;
        });
    }

    @SubscribeEvent
    public static boolean onBorrowedScooped(FillBucketEvent event) {
        if (!(event.getTarget() instanceof BlockHitResult hit) || !event.getEmptyBucket().is(Items.BUCKET)) return false;
        Loan loan = loan((LevelAccessor) event.getLevel(), hit.getBlockPos());
        return loan != null && !loan.back;
    }

    @SubscribeEvent
    public static boolean onBorrowedPushed(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return false;
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        return loans != null && loans.all.stream().anyMatch(one -> !one.back && one.centre.distSqr(event.getPos()) < (one.radius + 13) * (one.radius + 13));
    }

    @SubscribeEvent
    public static boolean onBorrowedFalls(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof FallingBlockEntity falls) || event.loadedFromDisk()) return false;
        Loan loan = loan(event.getLevel(), falls.blockPosition());
        return loan != null && !loan.back;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBorrowedBuilt(BlockEvent.EntityPlaceEvent event) {
        Loan loan = loan(event.getLevel(), event.getPos());
        if (loan != null && !loan.back && event.getEntity() instanceof Player) loan.built.add(event.getPos().asLong());
    }

    // =========================
    // On the disk
    // =========================

    /** What was given back is forgotten once it has surely been written: at the second save after it. */
    @SubscribeEvent
    public static void onBorrowedSaved(LevelEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        if (loans != null && loans.all.removeIf(one -> one.back && ++one.saves >= 2)) loans.setDirty();
    }

    @SubscribeEvent
    public static void onBorrowedStopped(ServerStoppedEvent event) { JOBS.clear(); }

    /** What a restart does: everything goes through its saved form (for the game tests). */
    public static void reload(ServerLevel sl) {
        Loans loans = sl.getDataStorage().get(Loans.TYPE);
        JOBS.removeIf(job -> job.sl == sl);
        if (loans != null) sl.getDataStorage().set(Loans.TYPE, Loans.read(loans.write()));
    }

    static final class Loans extends SavedData {
        static final SavedDataType<Loans> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "borrowed_blocks"),
                Loans::new, CompoundTag.CODEC.xmap(Loans::read, Loans::write), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

        private final List<Loan> all = new ArrayList<>();

        private int count() {
            int count = 0;
            for (Loan one : all) if (!one.back) count += one.where.size();
            return count;
        }

        private @Nullable Loan of(long pos) {
            for (Loan one : all) if (!one.back && one.where.containsKey(pos)) return one;
            return null;
        }

        CompoundTag write() {
            ListTag list = new ListTag();
            for (Loan one : all) {
                CompoundTag tag = new CompoundTag();
                ListTag kinds = new ListTag();
                for (BlockState state : one.kinds) kinds.add(NbtUtils.writeBlockState(state));
                tag.put("kinds", kinds);
                tag.putLongArray("where", one.where.keySet().toLongArray());
                tag.putLongArray("what", one.where.values().toLongArray());
                tag.putLongArray("built", one.built.toLongArray());
                tag.putLong("centre", one.centre.asLong());
                tag.putDouble("radius", one.radius);
                tag.putLong("until", one.until);
                tag.putBoolean("back", one.back);
                list.add(tag);
            }
            CompoundTag out = new CompoundTag();
            out.put("loans", list);
            return out;
        }

        static Loans read(CompoundTag from) {
            Loans loans = new Loans();
            for (var entry : from.getListOrEmpty("loans")) if (entry instanceof CompoundTag tag) {
                Loan one = new Loan();
                for (var kind : tag.getListOrEmpty("kinds")) {
                    BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) kind);
                    one.index.put(state, one.kinds.size());
                    one.kinds.add(state);
                }
                long[] where = tag.getLongArray("where").orElse(new long[0]), what = tag.getLongArray("what").orElse(new long[0]);
                for (int i = 0; i < Math.min(where.length, what.length); i++) one.where.put(where[i], what[i]);
                for (long pos : tag.getLongArray("built").orElse(new long[0])) one.built.add(pos);
                one.centre = BlockPos.of(tag.getLongOr("centre", 0));
                one.radius = tag.getDoubleOr("radius", 0);
                one.until = tag.getLongOr("until", 0);
                one.back = one.careful = tag.getBooleanOr("back", false);
                loans.all.add(one);
            }
            return loans;
        }
    }
}
