package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * HiddenBlocks: these blocks are there only for some. A chest nobody else can find, a door that is not in the wall any more, a whole house. Everybody
 * else sees nothing there, and cannot open, use or break it. No block is touched, so nothing can be lost:
 *
 *   HiddenBlocks.hide(player, sl, blocks, one -> one == player || Spells.isFriend(player, one))      // who still sees them
 *   HiddenBlocks.of(player)                             // every block they have hidden in this world
 *   HiddenBlocks.isHidden(sl, pos)      HiddenBlocks.isHiddenFrom(viewer, pos)
 *   HiddenBlocks.show(player)                           // all of theirs are back
 *   HiddenBlocks.showNear(sl, at, 48, owner -> true)    // whoever hid them: how many came back (a power that reveals)
 *
 * A block still stops whoever walks into it: they feel it and see nothing. For a whole area that looks different: combat/Scenery.
 * They are back when the owner leaves the game or the server stops. The guide: docs/SPELL_KIT.md
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class HiddenBlocks {

    private static final int AGAIN = 40;
    private static final double SEEN = 96;

    private record Hidden(LivingEntity owner, ServerLevel level, Set<BlockPos> blocks, Predicate<LivingEntity> sees) {}

    private static final Map<UUID, List<Hidden>> ALL = new HashMap<>();

    private HiddenBlocks() {}

    public static int hide(LivingEntity owner, ServerLevel sl, Collection<BlockPos> blocks, Predicate<LivingEntity> sees) {
        Set<BlockPos> fresh = new LinkedHashSet<>();
        for (BlockPos pos : blocks) if (!sl.getBlockState(pos).isAir() && !isHidden(sl, pos)) fresh.add(pos.immutable());
        if (fresh.isEmpty()) return 0;
        Hidden set = new Hidden(owner, sl, fresh, sees);
        ALL.computeIfAbsent(owner.getUUID(), id -> new ArrayList<>()).add(set);
        for (ServerPlayer player : sl.players()) sends(set, player, false);
        return fresh.size();
    }

    public static List<BlockPos> of(LivingEntity owner) {
        List<BlockPos> all = new ArrayList<>();
        for (Hidden set : ALL.getOrDefault(owner.getUUID(), List.of())) if (set.level == owner.level()) all.addAll(set.blocks);
        return all;
    }

    private static @Nullable Hidden at(ServerLevel sl, BlockPos pos) {
        if (ALL.isEmpty()) return null;
        for (List<Hidden> all : ALL.values()) for (Hidden set : all) if (set.level == sl && set.blocks.contains(pos)) return set;
        return null;
    }

    public static boolean isHidden(ServerLevel sl, BlockPos pos) { return at(sl, pos) != null; }

    public static boolean isHiddenFrom(LivingEntity viewer, BlockPos pos) { return viewer.level() instanceof ServerLevel sl && at(sl, pos) instanceof Hidden set && !set.sees.test(viewer); }

    public static int show(LivingEntity owner) {
        List<Hidden> all = ALL.remove(owner.getUUID());
        if (all == null) return 0;
        int many = 0;
        for (Hidden set : all) {
            many += set.blocks.size();
            for (ServerPlayer player : set.level.players()) sends(set, player, true);
        }
        return many;
    }

    public static int showNear(ServerLevel sl, net.minecraft.world.phys.Vec3 at, double radius, Predicate<LivingEntity> whose) {
        int many = 0;
        for (List<Hidden> all : List.copyOf(ALL.values())) for (Hidden set : List.copyOf(all)) {
            if (set.level != sl || !whose.test(set.owner) || set.blocks.stream().noneMatch(pos -> pos.distToCenterSqr(at) <= radius * radius)) continue;
            all.remove(set);
            many += set.blocks.size();
            for (ServerPlayer player : sl.players()) sends(set, player, true);
        }
        ALL.values().removeIf(List::isEmpty);
        return many;
    }

    /** What this player sees there: nothing, or (real) what stands there. */
    private static void sends(Hidden set, ServerPlayer player, boolean real) {
        boolean sees = set.sees.test(player);
        if (sees && !real || set.blocks.iterator().next().distToCenterSqr(player.position()) > SEEN * SEEN * 4) return;
        for (BlockPos pos : set.blocks) {
            if (pos.distToCenterSqr(player.position()) > SEEN * SEEN) continue;
            player.connection.send(real ? new ClientboundBlockUpdatePacket(set.level, pos) : new ClientboundBlockUpdatePacket(pos, Blocks.AIR.defaultBlockState()));
            if (real && set.level.getBlockEntity(pos) instanceof BlockEntity entity) player.connection.send(ClientboundBlockEntityDataPacket.create(entity));
        }
    }

    // ---------- events ----------

    /** Whoever comes near later, and whose game has been told the truth by some change, is told again. */
    @SubscribeEvent
    public static void onHiddenBlocksTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.server();
        if (ALL.isEmpty() || server.getTickCount() % AGAIN != 0) return;
        for (List<Hidden> all : List.copyOf(ALL.values())) for (Hidden set : all) {
            set.blocks.removeIf(pos -> set.level.isLoaded(pos) && set.level.getBlockState(pos).isAir());
            if (!set.blocks.isEmpty()) for (ServerPlayer player : set.level.players()) sends(set, player, false);
        }
        ALL.values().forEach(all -> all.removeIf(set -> set.blocks.isEmpty()));
        ALL.values().removeIf(List::isEmpty);
    }

    private static boolean refuses(Player player, BlockPos pos) {
        if (!(player instanceof ServerPlayer one) || !isHiddenFrom(one, pos)) return false;
        Later.run(one.level(), 1, () -> { if (isHiddenFrom(one, pos)) one.connection.send(new ClientboundBlockUpdatePacket(pos, Blocks.AIR.defaultBlockState())); });
        return true;
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHiddenBlockUsed(PlayerInteractEvent.RightClickBlock event) { return refuses(event.getEntity(), event.getPos()); }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHiddenBlockStruck(PlayerInteractEvent.LeftClickBlock event) { return refuses(event.getEntity(), event.getPos()); }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHiddenBlockBroken(BlockEvent.BreakEvent event) { return refuses(event.getPlayer(), event.getPos()); }

    @SubscribeEvent
    public static void onHiddenBlocksLogout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer player) show(player); }

    @SubscribeEvent
    public static void onHiddenBlocksStopped(ServerStoppedEvent event) { ALL.clear(); }

    /** Blocks of the same kind that touch this one, the nearest first: a chest with its other half, a door, a piece of wall. */
    public static Set<BlockPos> connected(ServerLevel sl, BlockPos from, int most, Predicate<BlockPos> belongs) {
        Set<BlockPos> all = new LinkedHashSet<>(List.of(from.immutable())), seen = new HashSet<>(all);
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(all);
        while (!next.isEmpty() && all.size() < most) {
            BlockPos pos = next.poll();
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                BlockPos to = pos.relative(side);
                if (all.size() >= most || !seen.add(to) || !sl.isLoaded(to) || sl.getBlockState(to).isAir() || !belongs.test(to)) continue;
                all.add(to);
                next.add(to);
            }
        }
        return all;
    }
}
