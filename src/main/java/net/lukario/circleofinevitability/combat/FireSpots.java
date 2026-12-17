package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Real flames near a point, as places to stand in: fire, soul fire and lit campfires (soul campfires too). For powers
 * that step out of one fire into another, feed on flames, or light up when one is near.
 *
 *   List<Vec3> flames = FireSpots.around(sl, player.position(), 30, 10);   // nearest first, where to stand in each
 *   if (FireSpots.isFlame(sl.getBlockState(pos))) ...                       // fire, soul fire or a lit campfire
 *   Vec3 feet = FireSpots.standSpot(pos, state);                            // its floor in a fire, on top of a campfire
 *
 * A fire block is stood IN (feet on its floor); a campfire is stood ON (feet half a block up). Whether a body fits
 * there is not checked: ask Spells.fits / Teleport.fits for that.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class FireSpots {
    /** No more spots than this are returned, however much burns (a forest fire has thousands). */
    public static final int MAX_SPOTS = 256;

    private FireSpots() {}

    /** Fire, soul fire, or a lit campfire of either kind. */
    public static boolean isFlame(BlockState state) {
        return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || CampfireBlock.isLitCampfire(state);
    }

    /** Where someone's feet go to stand in this flame: the floor of a fire block, the top of a campfire. */
    public static Vec3 standSpot(BlockPos pos, BlockState state) {
        boolean fire = state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
        return new Vec3(pos.getX() + 0.5, pos.getY() + (fire ? 0.0 : 0.5), pos.getZ() + 0.5);
    }

    /**
     * Every flame (isFlame) whose block lies within 'reach' blocks sideways and 'height' up or down of 'centre', as the
     * spots to stand in (standSpot), nearest to 'centre' first; at most MAX_SPOTS. Only loaded chunks are looked at.
     */
    public static List<Vec3> around(ServerLevel sl, Vec3 centre, int reach, int height) {
        List<Vec3> found = new ArrayList<>();
        BlockPos middle = BlockPos.containing(centre);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        double r2 = (reach + 0.5) * (reach + 0.5);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                for (int dy = -height; dy <= height; dy++) {
                    pos.set(middle.getX() + dx, middle.getY() + dy, middle.getZ() + dz);
                    if (!sl.isLoaded(pos)) continue;
                    BlockState state = sl.getBlockState(pos);
                    if (isFlame(state)) found.add(standSpot(pos, state));
                }
            }
        }
        found.sort(Comparator.comparingDouble(spot -> spot.distanceToSqr(centre)));
        return found.size() > MAX_SPOTS ? new ArrayList<>(found.subList(0, MAX_SPOTS)) : found;
    }

    /** The nearest flame around 'centre' (as around(...)), or null when nothing burns there. */
    public static Vec3 nearest(ServerLevel sl, Vec3 centre, int reach, int height) {
        List<Vec3> all = around(sl, centre, reach, height);
        return all.isEmpty() ? null : all.get(0);
    }
}
