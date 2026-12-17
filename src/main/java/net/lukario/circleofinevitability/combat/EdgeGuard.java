package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Would a push carry someone off a ledge? For powers that keep their bearer on their feet (the Fool's Clown Body: never
 * knocked off edges), or that only throw a foe when it would fall. docs/HELPERS.md.
 *
 *   if (EdgeGuard.wouldFallOff(player, push, 2.5, 2)) return true;   // cancel the knockback
 *
 * It walks the straight line from the feet in 'direction' (flattened) for 'distance' blocks: a wall in the way stops the
 * push there (safe), and a spot with no ground within 'maxDrop' blocks under the feet level is a ledge. Only the centre
 * line is checked.
 */
public final class EdgeGuard {
    /** Blocks between two looks along the line. */
    public static final double STEP = .4;

    private EdgeGuard() {}

    /** True when a push of 'distance' blocks in 'direction' would take 'who' over a drop deeper than 'maxDrop' blocks. */
    public static boolean wouldFallOff(Entity who, Vec3 direction, double distance, int maxDrop) {
        return wouldFallOff(who.level(), who.position(), direction, distance, maxDrop);
    }

    /** As wouldFallOff(who, ...) from the feet position 'feet'. */
    public static boolean wouldFallOff(Level level, Vec3 feet, Vec3 direction, double distance, int maxDrop) {
        Vec3 flat = new Vec3(direction.x, 0, direction.z);
        if (flat.lengthSqr() < 1.0E-6 || distance <= 0) return false;
        flat = flat.normalize();
        int steps = Math.max(1, (int) Math.ceil(distance / STEP));
        for (int i = 1; i <= steps; i++) {
            Vec3 spot = feet.add(flat.scale(Math.min(distance, i * STEP)));
            BlockPos at = BlockPos.containing(spot.x, feet.y + .01, spot.z);
            if (solid(level, at) || solid(level, at.above())) return false;             // a wall: the push stops here
            if (!groundWithin(level, at, maxDrop)) return true;
        }
        return false;
    }

    /** True when there is ground under 'feet' no more than 'maxDrop' blocks down (the block just under counts as 0). */
    public static boolean groundWithin(Level level, BlockPos feet, int maxDrop) {
        for (int down = 1; down <= maxDrop + 1; down++) {
            BlockPos below = feet.below(down);
            if (below.getY() < level.getMinY()) return false;                            // the void
            if (solid(level, below)) return true;
        }
        return false;
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
