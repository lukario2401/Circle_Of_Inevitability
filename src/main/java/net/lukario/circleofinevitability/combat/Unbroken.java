package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Unbroken: the world remembers what was broken, blown up or burned down in the last Minecraft day, and it can stand again. For a wish, a rewind, a repair:
 *
 *   Unbroken.mend(sl, at, 32, 24000, by -> by != you.getUUID(), (pos, state) -> look(pos))      // how many blocks stand again
 *   Unbroken.broke(sl, pos, state, who)                                                         // something of yours has taken a block away for good
 *
 * Only places that are empty now (air, water, fire, grass) are filled. Chests come back empty, for what was in them has fallen out. 'by' is who did it, or
 * null for a blast, a fire or a creature: leave out whoever would get the blocks he dug a second time. Known are BlockEvent.BreakEvent, every blast, fire and
 * everything that goes through Level.destroyBlock (client/mixin/UnbrokenFireMixin, UnbrokenDestroyMixin). The newest MOST blocks of each world, not saved.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Unbroken {

    public static int MOST = 20000;

    private record Was(BlockState state, @Nullable UUID by, long when) {}

    /** The first state counts: what stood there before all of it began. */
    private static final Map<ServerLevel, LinkedHashMap<BlockPos, Was>> BROKEN = new HashMap<>();

    private Unbroken() {}

    public static void broke(ServerLevel sl, BlockPos pos, BlockState state, @Nullable Entity by) {
        if (state.isAir() || state.canBeReplaced() || state.getBlock() instanceof BaseFireBlock || state.getBlock() instanceof LiquidBlock || BorrowedBlocks.isLent(sl, pos)) return;
        LinkedHashMap<BlockPos, Was> all = BROKEN.computeIfAbsent(sl, level -> new LinkedHashMap<>());
        long now = sl.getGameTime();
        Was before = all.get(pos);
        if (before != null && now - before.when < 24000) return;
        all.remove(pos);
        all.put(pos.immutable(), new Was(state, by instanceof Player ? by.getUUID() : null, now));
        while (all.size() > MOST) all.remove(all.keySet().iterator().next());
    }

    /** Everything that was broken here within 'age' ticks, and that is still gone, stands again. 'by' gets who did it, or null. */
    public static int mend(ServerLevel sl, Vec3 at, double radius, int age, Predicate<@Nullable UUID> by, BiConsumer<BlockPos, BlockState> each) {
        LinkedHashMap<BlockPos, Was> all = BROKEN.get(sl);
        if (all == null) return 0;
        long now = sl.getGameTime();
        List<BlockPos> places = new ArrayList<>();
        for (Map.Entry<BlockPos, Was> one : all.entrySet())
            if (now - one.getValue().when <= age && by.test(one.getValue().by) && Vec3.atCenterOf(one.getKey()).distanceTo(at) <= radius && sl.isLoaded(one.getKey())) places.add(one.getKey());
        places.sort(Comparator.comparingInt(BlockPos::getY));                                             // from the ground up: what hangs on something finds it
        int stands = 0;
        for (int round = 0; round < 2; round++) for (BlockPos pos : List.copyOf(places)) {
            BlockState was = all.get(pos).state;
            BlockState now1 = sl.getBlockState(pos);
            if (!now1.canBeReplaced() && !now1.isAir() || !was.canSurvive(sl, pos) || !sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(pos), one -> was.isSuffocating(sl, pos)).isEmpty()) continue;
            sl.setBlock(pos, was, 2 | 16);
            places.remove(pos);
            all.remove(pos);
            each.accept(pos, was);
            stands++;
        }
        return stands;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onUnbrokenBreak(BlockEvent.BreakEvent event) { if (event.getLevel() instanceof ServerLevel sl) broke(sl, event.getPos(), event.getState(), event.getPlayer()); }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onUnbrokenBlast(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel sl) for (BlockPos pos : event.getAffectedBlocks()) broke(sl, pos, sl.getBlockState(pos), null);
    }

    @SubscribeEvent
    public static void onUnbrokenStopped(ServerStoppedEvent event) { BROKEN.clear(); }
}
