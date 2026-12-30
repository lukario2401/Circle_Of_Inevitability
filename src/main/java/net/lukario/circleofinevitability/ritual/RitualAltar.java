package net.lukario.circleofinevitability.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Measured from the table each time a rite is performed. Nothing is owned by the builder. */
public record RitualAltar(int rank, int limit, String pattern, List<Missing> missing) {
    public record Missing(BlockPos pos, Block block) {
        String description() { return block.getName().getString() + " at " + pos.toShortString(); }

        void mark(ServerPlayer player) {
            player.level().sendParticles(player, ParticleTypes.END_ROD, false, true, pos.getX() + 0.5,
                    pos.getY() + 0.65, pos.getZ() + 0.5, 6, 0.2, 0.15, 0.2, 0);
        }
    }

    private static final List<java.util.function.ToIntFunction<net.minecraft.world.entity.player.Player>> RANKS = new ArrayList<>();
    private static final List<java.util.function.Predicate<net.minecraft.world.entity.player.Player>> SKY = new ArrayList<>();

    /** Once, in a static block: an altar counts so many ranks higher for this player (3 at most). */
    public static void addRank(java.util.function.ToIntFunction<net.minecraft.world.entity.player.Player> more) { RANKS.add(more); }

    /** Once, in a static block: this player needs no table: under an open sky they stand before a full altar. */
    public static void addOpenSky(java.util.function.Predicate<net.minecraft.world.entity.player.Player> rule) { SKY.add(rule); }

    /** What the altar is worth for this player: see addRank. */
    public static RitualAltar inspect(net.minecraft.world.entity.player.Player player, BlockPos pos) {
        RitualAltar altar = inspect(player.level(), pos);
        int more = 0;
        if (altar.rank > 0) for (var rule : RANKS) more = Math.max(more, rule.applyAsInt(player));
        int rank = Math.min(3, altar.rank + more);
        return rank == altar.rank ? altar : new RitualAltar(rank, rank == 3 ? 100 : 60, altar.pattern, altar.missing);
    }

    /** The rank a rite of theirs has here: of the table (null: none near), or of the open sky. */
    public static int rank(net.minecraft.world.entity.player.Player player, @org.jspecify.annotations.Nullable BlockPos table) {
        if (table != null) return inspect(player, table).rank;
        for (var rule : SKY) if (rule.test(player) && player.level().canSeeSky(player.blockPosition().above())) return 3;
        return 0;
    }

    public static RitualAltar inspect(Level level, BlockPos pos) {
        List<Missing> missing = new ArrayList<>();
        if (!level.getBlockState(pos).is(RitualTableBlock.TABLE.get())) {
            return new RitualAltar(0, 0, "Place a Ritual Table.", List.of());
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                require(level, pos.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE, missing);
            }
        }
        if (!missing.isEmpty()) return new RitualAltar(1, 25,
                "Center a solid 3×3 polished deepslate floor directly beneath the table.", missing);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pedestal = pos.relative(side, 2);
            require(level, pedestal, Blocks.CHISELED_DEEPSLATE, missing);
            require(level, pedestal.above(), Blocks.SOUL_LANTERN, missing);
        }
        if (!missing.isEmpty()) return new RitualAltar(2, 60,
                "Two blocks north, east, south and west of the table, place chiseled deepslate at table height with a soul lantern on top.", missing);
        return new RitualAltar(3, 100, "The four lanterns surround a complete sanctuary.", List.of());
    }

    private static void require(Level level, BlockPos pos, Block block, List<Missing> missing) {
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(block)) {
            missing.add(new Missing(pos, block));
        }
    }
}
