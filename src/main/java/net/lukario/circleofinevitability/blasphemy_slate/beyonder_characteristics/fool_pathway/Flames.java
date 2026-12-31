package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.FireSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/** Every flame Flaming Jump and Control Flames know of: what burns now, what you lit, what you have seen, and where it has burned before. */
final class Flames {

    static final int KNOWN = 48;
    private static final String SEEN = "fool_flames";

    /** One place where a fire burns, or somebody who does. */
    record Flame(ServerLevel sl, Vec3 at, @Nullable Entity one) {
        BlockPos pos() { return BlockPos.containing(at.add(0, .1, 0)); }
    }

    private record Lit(UUID by, ResourceKey<Level> world, BlockPos pos) {}
    private static final List<Lit> LIT = new ArrayList<>();
    /** Where a fire has burned since the server started: the last few hundred. */
    private static final Deque<Lit> BURNED = new ArrayDeque<>();

    private Flames() {}

    /** Fire, a campfire, a torch, a candle, a lantern: whatever has a flame. */
    static boolean burns(BlockState state) {
        return FireSpots.isFlame(state) || state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH) || state.is(BlockTags.CANDLES) && state.getValue(BlockStateProperties.LIT) || state.is(Blocks.FURNACE) && state.getValue(BlockStateProperties.LIT);
    }

    static List<Flame> around(LivingEntity you, ServerLevel sl, Vec3 at, double radius) {
        List<Flame> all = new ArrayList<>();
        int reach = (int) Math.min(30, Math.ceil(radius)), high = Math.min(12, reach);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-reach, -high, -reach), BlockPos.containing(at).offset(reach, high, reach))) if (pos.distToCenterSqr(at) <= radius * radius && burns(sl.getBlockState(pos))) all.add(new Flame(sl, Vec3.atBottomCenterOf(pos), null));
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), one -> one != you && one.isOnFire() && one.distanceToSqr(at) <= radius * radius)) all.add(new Flame(sl, one.position(), one));
        return all;
    }

    static boolean near(LivingEntity you, ServerLevel sl, double blocks) { return you.isOnFire() || !around(you, sl, you.position(), blocks).isEmpty(); }

    /** The one you look at, or null. */
    static @Nullable Flame aimed(LivingEntity you, ServerLevel sl, double range) {
        Flame best = null;
        double most = .96;
        for (Flame one : around(you, sl, you.position(), Math.min(30, range))) {
            Vec3 way = one.at.add(0, .5, 0).subtract(you.getEyePosition());
            double far = way.length(), toward = way.normalize().dot(you.getLookAngle());
            if (far > range || toward < most || !Spells.clearLine(you, sl, you.getEyePosition(), one.at.add(0, .6, 0)) && far > 3) continue;
            most = toward;
            best = one;
        }
        if (best == null && range > 30 && you.pick(Math.min(range, 256), 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS) for (BlockPos pos : BlockPos.betweenClosed(hit.getBlockPos().offset(-2, -1, -2), hit.getBlockPos().offset(2, 2, 2))) if (burns(sl.getBlockState(pos))) return new Flame(sl, Vec3.atBottomCenterOf(pos), null);
        return best;
    }

    /** Somebody lit this one. */
    static void lit(LivingEntity by, ServerLevel sl, BlockPos pos) {
        LIT.add(new Lit(by.getUUID(), sl.dimension(), pos.immutable()));
        if (LIT.size() > 512) LIT.removeFirst();
        burned(sl, pos);
        if (by instanceof ServerPlayer player) seen(player, sl, pos);
    }

    static void burned(ServerLevel sl, BlockPos pos) {
        Lit one = new Lit(new UUID(0, 0), sl.dimension(), pos.immutable());
        if (BURNED.contains(one)) return;
        BURNED.add(one);
        if (BURNED.size() > 512) BURNED.removeFirst();
    }

    static List<BlockPos> burnedNear(ServerLevel sl, Vec3 at, double radius) { return BURNED.stream().filter(one -> one.world.equals(sl.dimension()) && one.pos.distToCenterSqr(at) <= radius * radius).map(Lit::pos).toList(); }

    /** The last one of yours that still burns, within so many blocks. */
    static @Nullable Flame yours(LivingEntity you, ServerLevel sl, double range) {
        for (Lit one : LIT.reversed()) if (one.by.equals(you.getUUID()) && one.world.equals(sl.dimension()) && one.pos.distToCenterSqr(you.position()) <= range * range && one.pos.distToCenterSqr(you.position()) > 9 && sl.isLoaded(one.pos) && burns(sl.getBlockState(one.pos))) return new Flame(sl, Vec3.atBottomCenterOf(one.pos), null);
        return null;
    }

    /** From Sequence 1 on every flame you have ever seen is remembered, the last few dozen. */
    static void seen(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        if (FoolPathway.sequenceOf(you) > 2) return;
        String now = sl.dimension().identifier() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
        List<String> all = new ArrayList<>(List.of(Kept.of(you).getStringOr(SEEN, "").split(";")));
        all.removeIf(one -> one.isEmpty() || one.equals(now) || at(you, one) instanceof Flame old && old.sl == sl && old.at.distanceTo(Vec3.atBottomCenterOf(pos)) < 12);
        all.addFirst(now);
        while (all.size() > KNOWN) all.removeLast();
        Kept.of(you).putString(SEEN, String.join(";", all));
    }

    static List<Flame> remembered(ServerPlayer you) {
        List<Flame> all = new ArrayList<>();
        for (String one : Kept.of(you).getStringOr(SEEN, "").split(";")) if (!one.isEmpty() && at(you, one) instanceof Flame flame) all.add(flame);
        return all;
    }

    private static @Nullable Flame at(ServerPlayer you, String saved) {
        String[] part = saved.split("\\|");
        ServerLevel sl = Teleport.levelNamed(you.level().getServer(), part[0]);
        return sl == null || part.length < 4 ? null : new Flame(sl, Vec3.atBottomCenterOf(new BlockPos(Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3]))), null);
    }

    static void stops() {
        LIT.clear();
        BURNED.clear();
    }
}
