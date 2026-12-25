package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Where someone may be put down safely: after a teleport, a door, a summoning. The finders, from the strictest:
 *
 *   Vec3 spot = SafeSpots.nearest(who, sl, wanted, 4, true);          // nearest block spot: room, ground, nothing harmful near
 *   Vec3 next = SafeSpots.closest(who, sl, wanted, 8, true);          // the same, up and down as near as sideways
 *   Vec3 land = SafeSpots.landing(who, sl, wanted, 5.0, true);        // nearest landing in rings round it, dropped to the ground
 *   Vec3 rise = SafeSpots.randomStandSpot(sl, center, 3, 7, random);  // a random spot 3..7 blocks off to stand on
 *   Vec3 safe = SafeSpots.safest(who, sl, center, 12, foes);         // the landing within 12 blocks furthest from every foe
 *
 * and the checks behind them: standSafe (room, sturdy ground if asked, nothing harmful at, on or beside it, no lava
 * beside, head out of water), landingSafe (nothing that hurts at the feet, head or underfoot, and not over the void),
 * harmful / hurts (blocks to keep out of), groundUnder, overGround (no void under it) and grounded. A place far away or in
 * another level: load(...) first, or nothing there is seen.
 * (Moved here from the Door's DoorLostCoordinates and DoorTeleport and from ShadowSoldier, which now call these.)
 */
public final class SafeSpots {

    private SafeSpots() {}

    // =========================
    // Nearest safe block spot (the Door's lost coordinates, the watcher's slips)
    // =========================

    /**
     * The nearest spot to 'wanted' (within 'radius' blocks each way, and 3 up or down) where 'who' fits whole and comes
     * to no harm (standSafe), or null. 'ground': only spots standing on something solid; else open air is fine too.
     * Spots are block centres at the bottom of the block.
     */
    public static @Nullable Vec3 nearest(LivingEntity who, ServerLevel sl, Vec3 wanted, int radius, boolean ground) {
        BlockPos middle = BlockPos.containing(wanted);
        int[] heights = {0, 1, -1, 2, -2, 3, -3};
        for (int r = 0; r <= radius; r++) {
            Vec3 best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;   // only this ring
                    for (int dy : heights) {
                        BlockPos feet = middle.offset(dx, dy, dz);
                        Vec3 at = new Vec3(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
                        if (!standSafe(who, sl, feet, at, ground)) continue;
                        double d = at.distanceToSqr(wanted);
                        if (d < bestDistance) {
                            best = at;
                            bestDistance = d;
                        }
                        break;                                       // the nearest height in this column is enough
                    }
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    /**
     * As nearest(...), with every direction alike: of all block spots within 'radius' blocks the closest where 'who' may stand, so beside a wall
     * and not on top of it. nearest(...) takes the whole column first. Looks at up to (2 x radius + 1)^3 places, so not every tick.
     */
    public static @Nullable Vec3 closest(LivingEntity who, ServerLevel sl, Vec3 wanted, int radius, boolean ground) {
        BlockPos middle = BlockPos.containing(wanted);
        Vec3 best = null;
        double bestDistance = radius * radius;
        for (BlockPos feet : BlockPos.betweenClosed(middle.offset(-radius, -radius, -radius), middle.offset(radius, radius, radius))) {
            Vec3 at = new Vec3(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
            double d = at.distanceToSqr(wanted);
            if (d >= bestDistance || !standSafe(who, sl, feet, at, ground)) continue;
            best = at;
            bestDistance = d;
        }
        return best;
    }

    /** True when 'who' may stand with their feet in block 'feet' (at 'at'): room, ground if asked, nothing harmful. */
    public static boolean standSafe(LivingEntity who, ServerLevel sl, BlockPos feet, Vec3 at, boolean ground) {
        if (!sl.hasChunkAt(feet) || !sl.hasChunkAt(feet.below()) || !sl.hasChunkAt(feet.above())) return false;
        if (!sl.getWorldBorder().isWithinBounds(feet)) return false;
        if (feet.getY() <= sl.getMinY() + 1 || feet.getY() >= sl.getMinY() + sl.getHeight() - 3) return false;
        if (!Spells.fits(who, sl, at)) return false;
        BlockState below = sl.getBlockState(feet.below());
        if (ground && !below.isFaceSturdy(sl, feet.below(), Direction.UP)) return false;
        if (harmful(below) || harmful(sl.getBlockState(feet)) || harmful(sl.getBlockState(feet.above()))) return false;
        if (!sl.getBlockState(feet.above()).getFluidState().isEmpty()) return false;     // never with the head under water
        for (Direction side : Direction.Plane.HORIZONTAL) {                                 // never beside lava
            if (lava(sl.getBlockState(feet.relative(side))) || lava(sl.getBlockState(feet.above().relative(side)))
                    || lava(sl.getBlockState(feet.below().relative(side)))) return false;
        }
        return true;
    }

    private static boolean lava(BlockState state) {
        return state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.LAVA);
    }

    /** Blocks nobody should be put into, onto or beside (standSafe): fire, lava, cactus, cobweb, portals... */
    public static boolean harmful(BlockState state) {
        return lava(state) || state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POINTED_DRIPSTONE)
                || state.is(Blocks.COBWEB) || state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.END_GATEWAY);
    }

    /** True when there is solid ground under 'target' within 3 blocks (aimed at the ground, not at the sky). */
    public static boolean grounded(ServerLevel sl, Vec3 target) {
        BlockPos feet = BlockPos.containing(target);
        for (int down = 0; down <= 3; down++) {
            BlockPos below = feet.below(down + 1);
            if (!sl.hasChunkAt(below)) return false;
            if (!sl.getBlockState(below).getCollisionShape(sl, below).isEmpty()) return true;
        }
        return false;
    }

    // =========================
    // A safe landing (the Door's own doors, its last exit, its ambush and swap)
    // =========================

    /**
     * The nearest spot to 'wanted' ('search' blocks round in rings, a few up and down) where the entity fits and lands
     * safely (landingSafe): not in lava, fire, magma, cactus, berry bushes, powder snow or a wither rose, and not over
     * the void. With 'snapToGround' a spot in the air drops to the ground under it (no more than 24 blocks). Loads the
     * chunk at 'wanted' first. Null if none.
     */
    public static @Nullable Vec3 landing(LivingEntity who, ServerLevel sl, Vec3 wanted, double search, boolean snapToGround) {
        Vec3 clamped = new Vec3(wanted.x, Math.max(sl.getMinY() + 1, Math.min(sl.getMaxY() - 2, wanted.y)), wanted.z);
        load(sl, clamped);
        double[] heights = {0.0, 1.0, -1.0, 2.0, -2.0, 3.0};
        for (double r = 0; r <= search; r += 1.0) {
            int steps = r == 0 ? 1 : Math.max(8, (int) (r * 8));
            for (int i = 0; i < steps; i++) {
                double angle = Math.PI * 2 * i / steps;
                for (double up : heights) {
                    Vec3 spot = clamped.add(Math.cos(angle) * r, up, Math.sin(angle) * r);
                    if (!sl.hasChunkAt(BlockPos.containing(spot))) continue;
                    Vec3 feet = spot;
                    if (snapToGround) {
                        Vec3 ground = groundUnder(sl, spot, 24);
                        if (ground != null) feet = ground;
                    }
                    if (Teleport.fits(who, sl, feet) && landingSafe(sl, feet)) return feet;
                }
            }
        }
        return null;
    }

    /**
     * The first thing under 'spot' (no more than 'reach' blocks) to stand on or in: the top of a block, or the top of
     * water (aimed at a lake: its surface, not its bed). Null if there is nothing that close.
     */
    public static @Nullable Vec3 groundUnder(ServerLevel sl, Vec3 spot, int reach) {
        BlockPos start = BlockPos.containing(spot);
        for (int d = 0; d <= reach; d++) {
            BlockPos pos = start.below(d);
            if (pos.getY() < sl.getMinY()) return null;
            if (!sl.getFluidState(pos).isEmpty()) return d == 0 ? spot : new Vec3(spot.x, pos.getY() + 1.0, spot.z);
            VoxelShape shape = sl.getBlockState(pos).getCollisionShape(sl, pos);
            if (!shape.isEmpty()) return new Vec3(spot.x, pos.getY() + shape.max(Direction.Axis.Y), spot.z);
        }
        return null;
    }

    /** Nothing at the feet, the head or underfoot that hurts, and ground somewhere under it (not the void). */
    public static boolean landingSafe(ServerLevel sl, Vec3 feet) {
        BlockPos at = BlockPos.containing(feet);
        for (BlockPos pos : new BlockPos[]{at, at.above(), at.below()}) {
            if (hurts(sl.getBlockState(pos)) || sl.getFluidState(pos).is(FluidTags.LAVA)) return false;
        }
        for (int down = 1; down <= 64; down++) {                            // the void under it: not a landing
            BlockPos pos = at.below(down);
            if (pos.getY() <= sl.getMinY()) return false;
            BlockState state = sl.getBlockState(pos);
            if (!state.isAir()) return !sl.getFluidState(pos).is(FluidTags.LAVA) || down > 3;
        }
        return true;                                                        // ground somewhere far below: a fall guard
    }

    /**
     * There is something to land on straight under 'feet', however far down. landingSafe looks 64 blocks down and takes what it
     * does not see for ground: high over the End's void it says yes, and this says no.
     */
    public static boolean overGround(ServerLevel sl, Vec3 feet) {
        return feet.y >= sl.getMinY() && groundUnder(sl, feet, (int) Math.ceil(feet.y) - sl.getMinY()) != null;
    }

    /** Blocks that hurt to land in or on (landingSafe; a shorter list than harmful). */
    public static boolean hurts(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.WITHER_ROSE)
                || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.POINTED_DRIPSTONE);
    }

    /** Loads the chunk at a spot (a far marked place, another dimension), so the checks see its blocks. */
    public static void load(ServerLevel sl, Vec3 at) {
        sl.getChunk(BlockPos.containing(at).getX() >> 4, BlockPos.containing(at).getZ() >> 4);
    }

    /** Loads every chunk within 'radius' blocks of a spot, for a search round it (nearest(...) passes over what is not loaded). */
    public static void load(ServerLevel sl, Vec3 at, int radius) {
        BlockPos middle = BlockPos.containing(at);
        for (int x = (middle.getX() - radius) >> 4; x <= (middle.getX() + radius) >> 4; x++)
            for (int z = (middle.getZ() - radius) >> 4; z <= (middle.getZ() + radius) >> 4; z++) sl.getChunk(x, z);
    }

    // =========================
    // The safest landing (the Chaos Mist's white mist reforming away from its foes)
    // =========================

    /** How many directions safest(...) tries round the centre, and at what shares of the radius. */
    private static final int SAFEST_DIRECTIONS = 24;
    private static final double[] SAFEST_SHARES = {1.0, .75, .5, .25};
    /** How far up or down from the centre a landing may be (no dropping someone off a cliff or onto a tower). */
    public static final double SAFEST_HEIGHT = 6;

    /**
     * The safest place to land within 'radius' blocks of 'center' (level distance): of the safe landings found round it
     * (it fits there, nothing at the feet, head or underfoot hurts, not over the void: landingSafe, and no more than
     * SAFEST_HEIGHT up or down), the one whose nearest threat is furthest away. Threats that are dead, gone or in another
     * level are left out. With no threats it is the safe landing nearest 'center' (landing(...)). Null if there is none.
     *
     *   Vec3 spot = SafeSpots.safest(player, sl, player.position(), 12, Spells.foesAround(player, sl, player.position(), 24));
     */
    public static @Nullable Vec3 safest(LivingEntity who, ServerLevel sl, Vec3 center, double radius,
                                        java.util.Collection<? extends net.minecraft.world.entity.Entity> threats) {
        java.util.List<Vec3> dangers = new java.util.ArrayList<>();
        if (threats != null)
            for (net.minecraft.world.entity.Entity threat : threats)
                if (threat != null && threat != who && threat.isAlive() && !threat.isRemoved() && threat.level() == sl)
                    dangers.add(threat.position());
        if (dangers.isEmpty()) return landing(who, sl, center, Math.max(1, radius), true);

        Vec3 best = null;
        double bestScore = -1;
        for (int i = 0; i < SAFEST_DIRECTIONS; i++) {
            double angle = Math.PI * 2 * i / SAFEST_DIRECTIONS;
            for (double share : SAFEST_SHARES) {
                double r = radius * share;
                Vec3 spot = new Vec3(center.x + Math.cos(angle) * r, center.y + 2, center.z + Math.sin(angle) * r);
                if (!sl.hasChunkAt(BlockPos.containing(spot))) continue;
                Vec3 feet = groundUnder(sl, spot, (int) Math.ceil(SAFEST_HEIGHT + 2));
                if (feet == null || Math.abs(feet.y - center.y) > SAFEST_HEIGHT) continue;
                if (!Teleport.fits(who, sl, feet) || !landingSafe(sl, feet)) continue;
                double nearest = Double.MAX_VALUE;
                for (Vec3 danger : dangers) nearest = Math.min(nearest, danger.distanceToSqr(feet));
                if (nearest > bestScore) {
                    bestScore = nearest;
                    best = feet;
                }
                break;                                   // the furthest safe share in this direction is enough
            }
        }
        return best != null ? best : landing(who, sl, center, Math.max(1, radius), true);
    }

    // =========================
    // A random spot to stand (where companions rise)
    // =========================

    /**
     * A random spot 'min'..'max' blocks (level) from 'center' with a sturdy block under it and room for feet and head
     * (from 3 above to 4 below 'center'), or null after 16 tries.
     */
    public static @Nullable Vec3 randomStandSpot(ServerLevel level, Vec3 center, double min, double max, RandomSource random) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = min + random.nextDouble() * (max - min);
            BlockPos column = BlockPos.containing(center.x + Math.cos(angle) * distance, center.y, center.z + Math.sin(angle) * distance);
            for (int dy = 3; dy >= -4; dy--) {
                BlockPos feet = column.above(dy);
                if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                        && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty())
                    return Vec3.atBottomCenterOf(feet);
            }
        }
        return null;
    }
}
