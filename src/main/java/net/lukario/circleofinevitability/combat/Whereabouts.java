package net.lukario.circleofinevitability.combat;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Whereabouts: the nearest of whatever somebody has typed the name of. A player, a creature by its own name or its kind, a thing that lies
 * about, a block, a biome, a structure. For a crystal ball, a dowsing rod, a compass that finds anything:
 *
 *   Whereabouts.find(player, "diamond ore", 2000, false, Whereabouts.EVERYTHING, found -> {
 *       if (found == null) return;                   // nowhere
 *       found.level(), found.at(), found.entity(), found.name(), found.distance()
 *   });
 *
 * "Diamond Ore", "diamond_ore" and "minecraft:diamond_ore" are the same, and part of a name will do ("village", "warden"). They are tried in the
 * order of Kind, and the first kind that has one answers. 'worlds': the other worlds too, after the one the asker is in.
 *
 * The answer comes at once, or a moment later on the server thread when it is a structure. Creatures, things and blocks are only known where
 * the world is loaded; for blocks that is SEEN chunks around.
 */
public final class Whereabouts {

    public enum Kind { PLAYER, NAMED, CREATURE, THING, BLOCK, BIOME, STRUCTURE }

    public static final Set<Kind> EVERYTHING = EnumSet.allOf(Kind.class);
    public static final Set<Kind> SOMEBODY = EnumSet.of(Kind.PLAYER, Kind.NAMED, Kind.CREATURE);
    /** What does not walk away. */
    public static final Set<Kind> PLACES = EnumSet.of(Kind.BLOCK, Kind.BIOME, Kind.STRUCTURE);
    public static final int SEEN = 10;
    /** Farther than this no biome is looked for. */
    private static final int BIOMES = 6400;

    /** 'distance' is from the asker, or -1 in another world. */
    public record Found(String name, Kind kind, ServerLevel level, Vec3 at, @Nullable Entity entity, double distance) {}

    private Whereabouts() {}

    public static void find(ServerPlayer asker, String name, double range, boolean worlds, Set<Kind> kinds, Consumer<@Nullable Found> then) {
        String wanted = plain(name);
        if (wanted.isEmpty()) {
            then.accept(null);
            return;
        }
        List<ServerLevel> levels = new ArrayList<>(List.of(asker.level()));
        if (worlds) for (ServerLevel sl : asker.level().getServer().getAllLevels()) if (!levels.contains(sl)) levels.add(sl);
        for (Kind kind : Kind.values()) if (kinds.contains(kind) && kind != Kind.STRUCTURE) for (ServerLevel sl : levels) {
            Found found = one(asker, sl, wanted, kind, range);
            if (found != null) {
                then.accept(found);
                return;
            }
        }
        if (kinds.contains(Kind.STRUCTURE)) structure(asker, levels, 0, wanted, range, then);
        else then.accept(null);
    }

    static String plain(String name) {
        String plain = name.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        return plain.startsWith("minecraft:") ? plain.substring(10) : plain;
    }

    /** 0: it is just that. 1: it is in there. -1: no. */
    private static int fits(Identifier id, String wanted) {
        if (id.getPath().equals(wanted) || id.toString().equals(wanted)) return 0;
        return wanted.length() >= 3 && id.getPath().contains(wanted) ? 1 : -1;
    }

    private static @Nullable Found one(ServerPlayer asker, ServerLevel sl, String wanted, Kind kind, double range) {
        return switch (kind) {
            case PLAYER -> nearest(asker, sl, range, kind, one -> one instanceof ServerPlayer player && player != asker && !player.isSpectator() && plain(player.getScoreboardName()).startsWith(wanted));
            case NAMED -> nearest(asker, sl, range, kind, one -> one instanceof LivingEntity && !(one instanceof ServerPlayer) && one.hasCustomName() && plain(one.getCustomName().getString()).contains(wanted));
            case CREATURE -> nearest(asker, sl, range, kind, one -> one instanceof LivingEntity && !(one instanceof ServerPlayer) && fits(BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()), wanted) >= 0);
            case THING -> nearest(asker, sl, range, kind, one -> one instanceof ItemEntity item && (fits(BuiltInRegistries.ITEM.getKey(item.getItem().getItem()), wanted) >= 0 || plain(item.getItem().getHoverName().getString()).contains(wanted)));
            case BLOCK -> block(asker, sl, wanted, range);
            case BIOME -> biome(asker, sl, wanted, range);
            case STRUCTURE -> null;
        };
    }

    private static @Nullable Found nearest(ServerPlayer asker, ServerLevel sl, double range, Kind kind, Predicate<Entity> which) {
        Entity best = null;
        double least = Double.MAX_VALUE;
        for (Entity one : sl.getAllEntities()) {
            if (one == null || !one.isAlive() || !which.test(one)) continue;
            double far = one.distanceToSqr(asker);
            if (far >= least || sl == asker.level() && far > range * range) continue;
            least = far;
            best = one;
        }
        return best == null ? null : new Found(best.getName().getString(), kind, sl, best.position(), best, sl == asker.level() ? Math.sqrt(least) : -1);
    }

    private static @Nullable Found block(ServerPlayer asker, ServerLevel sl, String wanted, double range) {
        Set<Block> blocks = new java.util.HashSet<>();
        int fits = 2;
        for (Block one : BuiltInRegistries.BLOCK) {
            int how = fits(BuiltInRegistries.BLOCK.getKey(one), wanted);
            if (how < 0 || how > fits) continue;
            if (how < fits) blocks.clear();
            fits = how;
            blocks.add(one);
        }
        if (blocks.isEmpty()) return null;
        Vec3 from = asker.position();
        SectionPos middle = SectionPos.of(asker.blockPosition());
        BlockPos best = null;
        double least = range * range;
        for (int far = 0; far <= SEEN; far++) for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != far || best != null && least < (far - 1) * (far - 1) * 256.0) continue;
            LevelChunk chunk = sl.getChunkSource().getChunkNow(middle.x() + x, middle.z() + z);
            if (chunk == null) continue;
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                LevelChunkSection section = sections[i];
                if (section.hasOnlyAir() || !section.maybeHas(state -> blocks.contains(state.getBlock()))) continue;
                int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
                for (int at = 0; at < 4096; at++) {
                    int dx = at & 15, dy = at >> 8, dz = at >> 4 & 15;
                    if (!blocks.contains(section.getBlockState(dx, dy, dz).getBlock())) continue;
                    BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + dx, bottom + dy, chunk.getPos().getMinBlockZ() + dz);
                    double way = Vec3.atCenterOf(pos).distanceToSqr(from);
                    if (way >= least) continue;
                    least = way;
                    best = pos;
                }
            }
        }
        return best == null ? null : new Found(sl.getBlockState(best).getBlock().getName().getString(), Kind.BLOCK, sl, Vec3.atCenterOf(best), null, sl == asker.level() ? Math.sqrt(least) : -1);
    }

    private static @Nullable Found biome(ServerPlayer asker, ServerLevel sl, String wanted, double range) {
        boolean any = sl.registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().anyMatch(key -> fits(key.identifier(), wanted) >= 0);
        if (!any) return null;
        int far = (int) Math.min(range, BIOMES);
        Pair<BlockPos, ?> found = sl.findClosestBiome3d(biome -> biome.unwrapKey().filter(key -> fits(key.identifier(), wanted) >= 0).isPresent(), asker.blockPosition(), far, far > 2500 ? 96 : 48, 64);
        if (found == null) return null;
        Vec3 at = Vec3.atCenterOf(found.getFirst());
        return new Found(wanted.replace('_', ' '), Kind.BIOME, sl, at, null, sl == asker.level() ? at.distanceTo(asker.position()) : -1);
    }

    private static void structure(ServerPlayer asker, List<ServerLevel> levels, int index, String wanted, double range, Consumer<@Nullable Found> then) {
        if (index >= levels.size()) {
            then.accept(null);
            return;
        }
        ServerLevel sl = levels.get(index);
        List<String> names = sl.registryAccess().lookupOrThrow(Registries.STRUCTURE).listElementIds().map(key -> key.identifier()).filter(id -> fits(id, wanted) >= 0).map(Identifier::toString).toList();
        if (names.isEmpty()) {
            structure(asker, levels, index + 1, wanted, range, then);
            return;
        }
        Vec3 from = asker.position();
        StructureFinder.nearest(sl, from, names, found -> {
            if (found == null || found.distance() > range) structure(asker, levels, index + 1, wanted, range, then);
            else then.accept(new Found(found.id().substring(found.id().indexOf(':') + 1).replace('_', ' '), Kind.STRUCTURE, sl, new Vec3(found.at().getX() + .5, asker.getY(), found.at().getZ() + .5), null, sl == asker.level() ? found.distance() : -1));
        });
    }
}
