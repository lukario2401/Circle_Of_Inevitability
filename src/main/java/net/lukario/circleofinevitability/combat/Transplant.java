package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Two pieces of the world change places, for good, chests and all: a ball of blocks here for a ball of blocks there, in this world or another.
 * For a place that goes into a bottle, a tower that is moved, an island that is taken out of the sea.
 *
 *   Transplant.of(here, spot, there, otherSpot, 12)       // 12 blocks round 'spot' for 12 blocks round 'otherSpot'
 *           .takes(one -> one != player)                  // who goes along from here to there (default: nobody)
 *           .back(one -> true)                            // who comes back from there to here
 *           .onDone(() -> ...)                            // everything stands
 *           .start(player);                               // false: this player may not change blocks here
 *   .fillsOnly(place -> ...)       // blocks go only from here to there, only where air is and this says yes. What finds no room drops what it holds
 *
 * It is an exchange, so nothing is lost and nothing is won. Bedrock and whatever else cannot be broken stays, and so does what stands opposite
 * to it. A few thousand blocks change each tick, from the middle outward; a server that stops finishes what has begun
 * (so note what belongs to it in onDone, not when you start it).
 * For a place that is only there for a while: combat/BorrowedBlocks. The guide: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Transplant {

    public static int PER_TICK = 6000;
    private static final int WAITS = 200;
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_SKIP_ON_PLACE;
    private static final List<Transplant> GOING = new ArrayList<>();

    private final ServerLevel here, there;
    private final BlockPos one, other;
    private final double radius;
    private final List<BlockPos> places = new ArrayList<>();
    private Predicate<Entity> takes = who -> false, back = who -> false;
    private @Nullable Predicate<BlockPos> fills;
    private Runnable done = () -> {};
    private final Map<Entity, Vec3> go = new LinkedHashMap<>(), come = new LinkedHashMap<>();
    private int next, waits;

    private Transplant(ServerLevel here, BlockPos one, ServerLevel there, BlockPos other, double radius) {
        this.here = here;
        this.one = one;
        this.there = there;
        this.other = other;
        this.radius = radius;
    }

    public static Transplant of(ServerLevel here, BlockPos spot, ServerLevel there, BlockPos otherSpot, double radius) { return new Transplant(here, spot, there, otherSpot, radius); }

    public Transplant takes(Predicate<Entity> who) { takes = who; return this; }
    public Transplant back(Predicate<Entity> who) { back = who; return this; }
    public Transplant fillsOnly(Predicate<BlockPos> where) { fills = where; return this; }
    public Transplant onDone(Runnable action) { done = action; return this; }

    /** 'cause': who does it, or null for nobody. */
    public boolean start(@Nullable LivingEntity cause) {
        if (cause != null && (!BlockAging.mayAge(cause, here) || !BlockAging.mayAge(cause, there))) return false;
        int reach = (int) Math.ceil(radius);
        for (int x = -reach; x <= reach; x++) for (int y = -reach; y <= reach; y++) for (int z = -reach; z <= reach; z++) if (x * x + y * y + z * z <= radius * radius) places.add(new BlockPos(x, y, z));
        places.sort(Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.ZERO)));
        loads(here, one, reach);
        loads(there, other, reach);
        GOING.add(this);
        return true;
    }

    private static void loads(ServerLevel sl, BlockPos spot, int reach) {
        SafeSpots.load(sl, Vec3.atCenterOf(spot), reach);
        sl.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(spot), (reach >> 4) + 1);
    }

    /** Whoever lives there is read from the disk a little after the blocks: nobody is left behind. */
    private boolean everybodyIsThere() { return ++waits > WAITS || areThere(here, one) && areThere(there, other); }

    private boolean areThere(ServerLevel sl, BlockPos spot) {
        int reach = (int) Math.ceil(radius);
        for (int x = spot.getX() - reach >> 4; x <= spot.getX() + reach >> 4; x++) for (int z = spot.getZ() - reach >> 4; z <= spot.getZ() + reach >> 4; z++) if (!sl.areEntitiesLoaded(ChunkPos.pack(x, z))) return false;
        return true;
    }

    /** Is anything still on its way there. */
    public static boolean isGoing(ServerLevel sl, BlockPos spot) { return GOING.stream().anyMatch(job -> job.here == sl && job.one.equals(spot) || job.there == sl && job.other.equals(spot)); }

    private void goOn(int many) {
        if (next == 0 && fills == null) {                                                  // where they stand now: the ground is about to go
            those(here, one, takes).forEach(who -> go.put(who, who.position()));
            those(there, other, back).forEach(who -> come.put(who, who.position()));
        }
        for (; many > 0 && next < places.size(); many--) {
            BlockPos off = places.get(next++);
            if (fills == null) exchanges(one.offset(off), other.offset(off));
            else fills(one.offset(off), other.offset(off));
        }
        if (next < places.size()) return;
        go.forEach((who, at) -> goes(who, at, here, one, there, other));
        come.forEach((who, at) -> goes(who, at, there, other, here, one));
        done.run();
    }

    private List<Entity> those(ServerLevel sl, BlockPos middle, Predicate<Entity> which) {
        Vec3 centre = Vec3.atCenterOf(middle);
        return sl.getEntities((Entity) null, new AABB(middle).inflate(radius), who -> !who.isRemoved() && !who.isPassenger() && !who.isSpectator() && who.position().distanceTo(centre) <= radius + 1 && which.test(who));
    }

    private static void goes(Entity who, Vec3 stood, ServerLevel from, BlockPos one, ServerLevel to, BlockPos other) {
        if (who.isRemoved() || who.level() != from) return;
        Vec3 at = stood.add(Vec3.atLowerCornerOf(other.subtract(one)));
        if (who instanceof LivingEntity body) FallGuard.protect(body, 100);
        if (from == to) who.teleportTo(at.x, at.y, at.z);
        else who.teleport(new TeleportTransition(to, at, who.getDeltaMovement(), who.getYRot(), who.getXRot(), TeleportTransition.DO_NOTHING));
    }

    // ---------- blocks ----------

    private static boolean stays(ServerLevel sl, BlockPos pos, BlockState state) { return sl.isOutsideBuildHeight(pos) || !state.isAir() && state.getDestroySpeed(sl, pos) < 0; }

    private static @Nullable CompoundTag inside(ServerLevel sl, BlockPos pos) {
        BlockEntity holds = sl.getBlockEntity(pos);
        return holds == null ? null : holds.saveWithoutMetadata(sl.registryAccess());
    }

    private static void sets(ServerLevel sl, BlockPos pos, BlockState state, @Nullable CompoundTag inside) {
        sl.removeBlockEntity(pos);
        sl.setBlock(pos, state, QUIETLY);
        if (inside != null && sl.getBlockEntity(pos) instanceof BlockEntity holds) {
            holds.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), inside));
            holds.setChanged();
            sl.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
        if (!state.getFluidState().isEmpty()) sl.scheduleTick(pos, state.getFluidState().getType(), 5);
    }

    private void exchanges(BlockPos a, BlockPos b) {
        BlockState first = here.getBlockState(a), second = there.getBlockState(b);
        if (first == second && !first.hasBlockEntity() || stays(here, a, first) || stays(there, b, second)) return;
        CompoundTag in = inside(here, a), out = inside(there, b);
        sets(here, a, second, out);
        sets(there, b, first, in);
    }

    private void fills(BlockPos from, BlockPos to) {
        BlockState state = here.getBlockState(from);
        if (state.isAir() || stays(here, from, state)) return;
        if (!there.isOutsideBuildHeight(to) && there.getBlockState(to).isAir() && fills.test(to)) sets(there, to, state, inside(here, from));
        else if (here.getBlockEntity(from) instanceof Container full && !there.isOutsideBuildHeight(to)) Containers.dropContents(there, to, full);
        sets(here, from, Blocks.AIR.defaultBlockState(), null);
    }

    // ---------- time ----------

    @SubscribeEvent
    public static void onTransplantTick(TickEvent.ServerTickEvent.Post event) {
        if (GOING.isEmpty()) return;
        Transplant job = GOING.getFirst();                                                 // one after another: two may touch the same place
        if (job.next > 0 || job.everybodyIsThere()) run(job, PER_TICK);
    }

    private static void run(Transplant job, int many) {
        try {
            job.goOn(many);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("A transplant failed", e);
            job.next = job.places.size();
        }
        if (job.next >= job.places.size()) GOING.remove(job);
    }

    @SubscribeEvent
    public static void onTransplantStopping(ServerStoppingEvent event) {
        GOING.removeIf(job -> job.next == 0 && job.fills == null);                         // it has not begun: then it never was
        while (!GOING.isEmpty()) run(GOING.getFirst(), Integer.MAX_VALUE);
    }
}
