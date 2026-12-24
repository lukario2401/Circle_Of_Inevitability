package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * StructureFinder: the way to the nearest village, fortress, stronghold... without the server standing still. The game's own search
 * (/locate, explorer maps) loads chunks on the server thread and can hold everyone up for seconds. This one works the answer out from
 * the world's seed on a worker thread, as the game itself does when it plans a chunk, and loads nothing.
 *
 *   StructureFinder.nearest(sl, player.position(), List.of("fortress"), found -> {
 *       if (found == null) return;                          // none within RANGE, or none in this dimension
 *       found.at()   found.distance()   found.id()          // "minecraft:fortress"
 *       StructureFinder.direction(player.position(), found.center())     // "north-east"
 *   });
 *   StructureFinder.exists(sl, List.of("#village"))         // can such a thing stand in this dimension at all (at once)
 *
 * Names are structure ids, or tags with a '#'; "minecraft:" may be left out. The answer comes on the server thread, some ticks later:
 * check there whether whoever asked is still about.
 *
 * What it does not do: it knows where a structure is planned, not whether it still stands or was dug out, and it does not see one that
 * was placed by command or grew under older world generation. The height is the middle of nothing (0): only x and z mean something.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class StructureFinder {

    /** How far it looks (blocks), and for how long at most (nanoseconds). */
    public static final int RANGE = 12000;
    private static final long PATIENCE = 6_000_000_000L;

    /** 'at' is the middle of the chunk it is planned in; its height is 0. 'distance' is level, in blocks. */
    public record Found(String id, BlockPos at, double distance) {
        public Vec3 center() {
            return Vec3.atCenterOf(at);
        }
    }

    /** All a search needs, gathered on the server thread and only read afterwards. */
    private record Search(Vec3 from, Set<Structure> wanted, List<StructureSet> sets, ChunkGeneratorStructureState state, ChunkGenerator generator,
                          RegistryAccess registries, StructureTemplateManager templates, LevelHeightAccessor heights) {}

    private StructureFinder() {}

    /** Whether one of these can stand in this dimension at all. */
    public static boolean exists(ServerLevel sl, Collection<String> names) {
        return !setsWith(sl, resolve(sl, names)).isEmpty();
    }

    /** The nearest of any of these, told to 'then' on the server thread; null when there is none. */
    public static void nearest(ServerLevel sl, Vec3 from, Collection<String> names, Consumer<@Nullable Found> then) {
        Set<Structure> wanted = resolve(sl, names);
        List<StructureSet> sets = setsWith(sl, wanted);
        if (sets.isEmpty()) {
            then.accept(null);
            return;
        }
        Search search = new Search(from, wanted, sets, sl.getChunkSource().getGeneratorState(), sl.getChunkSource().getGenerator(), sl.registryAccess(),
                sl.getStructureManager(), LevelHeightAccessor.create(sl.getMinY(), sl.getHeight()));
        CompletableFuture.supplyAsync(() -> search(search), Util.backgroundExecutor()).whenComplete((found, error) -> {
            if (error != null) CircleOfInevitability.LOGGER.error("Looking for {} failed", names, error);
            sl.getServer().execute(() -> then.accept(error == null ? found : null));
        });
    }

    /** The way from here to there as a word: "north", "south-west". */
    public static String direction(Vec3 from, Vec3 to) {
        String[] names = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        double angle = Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));      // a yaw: 0 is south, 90 is west
        return names[Math.floorMod(Math.round(angle / 45), 8)];
    }

    // =========================
    // What is looked for
    // =========================

    private static Set<Structure> resolve(ServerLevel sl, Collection<String> names) {
        HolderLookup.RegistryLookup<Structure> all = sl.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Set<Structure> found = new HashSet<>();
        for (String name : names) {
            if (name.startsWith("#")) all.get(TagKey.create(Registries.STRUCTURE, Identifier.parse(name.substring(1)))).ifPresent(tag -> tag.forEach(one -> found.add(one.value())));
            else all.get(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(name))).ifPresent(one -> found.add(one.value()));
        }
        return found;
    }

    private static List<StructureSet> setsWith(ServerLevel sl, Set<Structure> wanted) {
        if (wanted.isEmpty() || !sl.getServer().getWorldGenSettings().options().generateStructures()) return List.of();
        return sl.getChunkSource().getGeneratorState().possibleStructureSets().stream().map(Holder::value)
                .filter(set -> set.structures().stream().anyMatch(one -> wanted.contains(one.structure().value()))).toList();
    }

    // =========================
    // Looking, off the server thread
    // =========================

    private static @Nullable Found search(Search search) {
        long until = System.nanoTime() + PATIENCE;
        Found best = null;
        for (StructureSet set : search.sets) {
            Found one = set.placement() instanceof ConcentricRingsStructurePlacement rings ? inRings(search, set, rings, until)
                    : set.placement() instanceof RandomSpreadStructurePlacement spread ? inGrid(search, set, spread, until) : null;
            if (one != null && (best == null || one.distance < best.distance)) best = one;
        }
        return best;
    }

    /** Strongholds: a fixed list of chunks. */
    private static @Nullable Found inRings(Search search, StructureSet set, ConcentricRingsStructurePlacement rings, long until) {
        List<ChunkPos> places = search.state.getRingPositionsFor(rings);
        if (places == null) return null;
        List<ChunkPos> nearest = new ArrayList<>(places);
        nearest.sort(java.util.Comparator.comparingDouble(chunk -> distance(search, chunk)));
        for (ChunkPos chunk : nearest) {
            if (distance(search, chunk) > RANGE || System.nanoTime() > until) return null;
            Found found = plannedAt(search, set, chunk);
            if (found != null) return found;
        }
        return null;
    }

    /** Everything else: one chance in each square of a grid. Square rings outward; one more ring after the first find, for a corner is further than a side. */
    private static @Nullable Found inGrid(Search search, StructureSet set, RandomSpreadStructurePlacement spread, long until) {
        int x = SectionPos.blockToSectionCoord((int) Math.floor(search.from.x)), z = SectionPos.blockToSectionCoord((int) Math.floor(search.from.z));
        int last = Math.max(1, RANGE / (spread.spacing() * 16));
        Found best = null;
        for (int ring = 0; ring <= last; ring++) {
            boolean had = best != null;
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz += Math.abs(dx) == ring ? 1 : Math.max(1, 2 * ring)) {
                    if (System.nanoTime() > until) return best;
                    ChunkPos chunk = spread.getPotentialStructureChunk(search.state.getLevelSeed(), x + dx * spread.spacing(), z + dz * spread.spacing());
                    if (best != null && distance(search, chunk) >= best.distance || !spread.isStructureChunk(search.state, chunk.x(), chunk.z())) continue;
                    Found found = plannedAt(search, set, chunk);
                    if (found != null) best = found;
                }
            }
            if (had) return best;
        }
        return best;
    }

    /** What the game would plan in this chunk (ChunkGenerator.createStructures): one of the set by weight, the next one if that finds no footing. */
    private static @Nullable Found plannedAt(Search search, StructureSet set, ChunkPos chunk) {
        List<StructureSet.StructureSelectionEntry> options = new ArrayList<>(set.structures());
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureSeed(search.state.getLevelSeed(), chunk.x(), chunk.z());
        while (!options.isEmpty()) {
            StructureSet.StructureSelectionEntry chosen = options.size() == 1 && set.structures().size() == 1 ? options.getFirst() : byWeight(options, random);
            if (stands(search, chosen.structure().value(), chunk)) {
                return search.wanted.contains(chosen.structure().value())
                        ? new Found(chosen.structure().unwrapKey().map(key -> key.identifier().toString()).orElse(""), chunk.getMiddleBlockPosition(0), distance(search, chunk)) : null;
            }
            options.remove(chosen);
        }
        return null;
    }

    private static StructureSet.StructureSelectionEntry byWeight(List<StructureSet.StructureSelectionEntry> options, WorldgenRandom random) {
        int choice = random.nextInt(options.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum());
        for (StructureSet.StructureSelectionEntry option : options) if ((choice -= option.weight()) < 0) return option;
        return options.getLast();
    }

    private static boolean stands(Search search, Structure structure, ChunkPos chunk) {
        return structure.findValidGenerationPoint(new Structure.GenerationContext(search.registries, search.generator, search.generator.getBiomeSource(), search.state.randomState(),
                search.templates, search.state.getLevelSeed(), chunk, search.heights, structure.biomes()::contains)).isPresent();
    }

    private static double distance(Search search, ChunkPos chunk) {
        return Math.hypot(chunk.getMiddleBlockX() - search.from.x, chunk.getMiddleBlockZ() - search.from.z);
    }
}
