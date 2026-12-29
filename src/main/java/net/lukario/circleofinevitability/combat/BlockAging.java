package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Real blocks that age for a while and then are what they were: wood loses its bark and sags, stone crumbles to cobblestone
 * and gravel, iron rusts, copper turns green, crops and grass wither. For decay, entropy, a hundred years in a minute.
 *
 *   BlockAging.sprinkle(caster, sl, center, 48, 3, 40, 6000, pos -> MyFx.flakes(sl, pos));
 *       // up to 3 blocks somewhere within 48 blocks, found in 40 tries, for 5 minutes. Call it every few ticks: how much
 *       // the world changes then depends on the budget, never on the radius. Returns how many aged
 *   BlockAging.age(caster, sl, pos, 6000)     // this block, one stage. False: it does not age, or may not be changed
 *   BlockAging.next(state)                    // what it becomes, or null
 *   BlockAging.isAged(sl, pos)   BlockAging.original(sl, pos)   BlockAging.restore(sl, pos)   BlockAging.restoreAll(sl)
 *   BlockAging.becomes("stone", "cobblestone")     // one more line of the table, once, in a static block
 *   BlockAging.turn(caster, sl, pos, ash, 500)     // into a block of your own instead of the table's, with the same way back
 *   BlockAging.keep(sl, pos, 500)                  // it stays as it is for at least so long from now (a field that holds it)
 *
 * A block can age again and again; its time starts over and it still goes back to what it was first. It goes back when its
 * time is up, when its chunk is unloaded and when the server stops. What somebody has changed meanwhile stays as they left
 * it, and what a player has just placed (TOUCHED ticks) does not age. A plant that cannot live on what the ground has become
 * brings that ground back first, so it is never lost.
 *
 * It never touches block entities, blocks that cannot be broken, or what would drop or let something fall. The mobGriefing
 * rule decides whether anything ages at all (for a mob also BeyonderMobRules.MOBS_CHANGE_BLOCKS); a player ages only what
 * they may build on (spawn protection, adventure mode).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BlockAging {

    /** No more blocks than this are aged at once in one dimension. */
    public static int MOST = 12000;
    /** What a player placed less than this many ticks ago is left alone. */
    public static int TOUCHED = 1200;
    /** Somebody stands where a whole block has to come back: tried again after this long (ticks). */
    private static final int LATER = 100;
    private static final int TOUCHED_MOST = 4096;
    /** Nothing round it notices: nothing pops off, nothing drops. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static final class Aged {
        final BlockState original;
        BlockState now;
        long until;

        Aged(BlockState original) {
            this.original = original;
        }
    }

    private static final Map<Block, Block> BECOMES = new HashMap<>();
    /** By dimension, by chunk, by place. */
    private static final Map<ServerLevel, Map<Long, Map<BlockPos, Aged>>> AGED = new HashMap<>();
    private static final Map<ServerLevel, Integer> COUNT = new HashMap<>();
    private static final Map<GlobalPos, Long> PLACED = new LinkedHashMap<>() {
        @Override protected boolean removeEldestEntry(Map.Entry<GlobalPos, Long> eldest) {
            return size() > TOUCHED_MOST;
        }
    };

    static {
        for (String wood : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak")) {
            becomes(wood + "_log", "stripped_" + wood + "_log");
            becomes(wood + "_wood", "stripped_" + wood + "_wood");
            becomes(wood + "_planks", wood + "_slab");
        }
        for (String fungus : List.of("crimson", "warped")) {
            becomes(fungus + "_stem", "stripped_" + fungus + "_stem");
            becomes(fungus + "_hyphae", "stripped_" + fungus + "_hyphae");
            becomes(fungus + "_planks", fungus + "_slab");
        }
        becomes("bamboo_block", "stripped_bamboo_block");
        becomes("bamboo_planks", "bamboo_slab");

        chain("smooth_stone", "stone", "cobblestone", "gravel");
        chain("chiseled_stone_bricks", "cracked_stone_bricks");
        chain("stone_bricks", "cracked_stone_bricks", "cobblestone");
        becomes("stone_stairs", "cobblestone_stairs");
        becomes("stone_brick_stairs", "cobblestone_stairs");
        becomes("stone_slab", "cobblestone_slab");
        becomes("stone_brick_slab", "cobblestone_slab");
        chain("polished_deepslate", "deepslate", "cobbled_deepslate", "gravel");
        becomes("deepslate_bricks", "cracked_deepslate_bricks");
        becomes("deepslate_tiles", "cracked_deepslate_tiles");
        for (String rock : List.of("granite", "diorite", "andesite")) chain("polished_" + rock, rock, "cobblestone");
        chain("tuff_bricks", "tuff", "gravel");
        becomes("polished_tuff", "tuff");
        becomes("nether_bricks", "cracked_nether_bricks");
        chain("polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "blackstone");
        for (String sand : List.of("", "red_")) {
            chain("chiseled_" + sand + "sandstone", sand + "sandstone", sand + "sand");
            chain("smooth_" + sand + "sandstone", "cut_" + sand + "sandstone", sand + "sandstone");
        }

        becomes("iron_block", "raw_iron_block");
        becomes("iron_bars", "exposed_copper_bars");             // the colour of rust

        chain("grass_block", "dirt", "coarse_dirt");
        becomes("podzol", "coarse_dirt");
        becomes("mycelium", "dirt");
        becomes("moss_block", "dirt");
        becomes("short_grass", "short_dry_grass");
        becomes("fern", "short_dry_grass");
    }

    private BlockAging() {}

    // =========================
    // The table
    // =========================

    /** 'from' ages into 'to' (names as in /setblock; "minecraft:" may be left out). Its stairs, slab half and axis are kept. A name nothing has is skipped. */
    public static void becomes(String from, String to) {
        Block before = named(from), after = named(to);
        if (before != null && after != null) BECOMES.put(before, after);
        else CircleOfInevitability.LOGGER.warn("BlockAging: there is no {} or no {}", from, to);
    }

    /** Each of them ages into the next. */
    public static void chain(String... stages) {
        for (int i = 0; i + 1 < stages.length; i++) becomes(stages[i], stages[i + 1]);
    }

    private static @Nullable Block named(String name) {
        Identifier id = Identifier.parse(name);
        return BuiltInRegistries.BLOCK.containsKey(id) ? BuiltInRegistries.BLOCK.getValue(id) : null;
    }

    /** What this block becomes as it ages, or null if it does not. */
    public static @Nullable BlockState next(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.getAge(state) > 0 ? crop.getStateForAge(0) : null;
        if (state.is(BlockTags.LEAVES)) return Blocks.AIR.defaultBlockState();
        if (state.is(BlockTags.SMALL_FLOWERS)) return Blocks.DEAD_BUSH.defaultBlockState();
        Block after = BECOMES.get(block);
        if (after == null && !(block instanceof DoorBlock)) after = WeatheringCopper.getNext(block).orElse(null);
        return after == null ? null : after.withPropertiesOf(state);
    }

    // =========================
    // Ageing
    // =========================

    /** Whether this one may make blocks age here at all ('cause' null: the world itself). */
    public static boolean mayAge(@Nullable LivingEntity cause, ServerLevel sl) {
        if (cause instanceof Player player) return player.getAbilities().mayBuild && ForgeEventFactory.getMobGriefingEvent(sl, player);
        return cause == null || MobSpells.mayChangeBlocks(cause, sl);
    }

    /** This block ages by one stage for so many ticks. False: it does not age, or it may not be changed. */
    public static boolean age(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos, int ticks) {
        return mayAge(cause, sl) && ageOne(cause, sl, pos, ticks);
    }

    private static boolean ageOne(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos, int ticks) {
        if (!sl.isLoaded(pos)) return false;
        BlockState state = sl.getBlockState(pos), next = next(state);
        return next != null && change(cause, sl, pos, state, next, ticks);
    }

    /**
     * This block turns into 'into' for so many ticks, whatever the table says (ground that turns to ash, a plant to nothing).
     * All the rules of ageing hold, and the way back is the same. False: it may not be changed, it is 'into' already, there is
     * water in it, or it could not come back: sand or gravel with nothing under it, a plant that should not be there.
     *
     * Take care of what stands on it: nothing pops off by itself, but 'into' has to carry it. Turn a plant to air first and
     * the ground after it; they come back together. Pick an 'into' that neither falls nor changes by itself.
     */
    public static boolean turn(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos, BlockState into, int ticks) {
        if (!sl.isLoaded(pos) || !mayAge(cause, sl)) return false;
        BlockState state = sl.getBlockState(pos);
        if (state == into || !state.getFluidState().isEmpty() || !state.canSurvive(sl, pos)) return false;
        if (state.getBlock() instanceof FallingBlock && FallingBlock.isFree(sl.getBlockState(pos.below()))) return false;
        return change(cause, sl, pos, state, into, ticks);
    }

    /** What has aged here stays as it is for at least so many ticks from now. False: nothing has, or it is something else by now. */
    public static boolean keep(ServerLevel sl, BlockPos pos, int ticks) {
        if (!isAged(sl, pos)) return false;
        Aged aged = find(sl, pos);
        aged.until = Math.max(aged.until, sl.getGameTime() + ticks);
        return true;
    }

    private static boolean change(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos, BlockState state, BlockState next, int ticks) {
        if (cause instanceof Player player && !sl.mayInteract(player, pos)) return false;
        if (state.hasBlockEntity() || next.hasBlockEntity() || state.getDestroySpeed(sl, pos) < 0) return false;
        Long placed = PLACED.get(GlobalPos.of(sl.dimension(), pos));
        if (placed != null && placed + TOUCHED > sl.getGameTime()) return false;
        if (!holds(sl, pos, state, next)) return false;
        Aged aged = find(sl, pos);
        if (aged != null && !isStill(state, aged.now)) {                        // somebody has built something else here since
            forget(sl, pos);
            aged = null;
        }
        if (aged == null) {
            if (COUNT.getOrDefault(sl, 0) >= MOST) return false;
            aged = new Aged(state);
            BlockPos here = pos.immutable();
            AGED.computeIfAbsent(sl, level -> new HashMap<>()).computeIfAbsent(ChunkPos.pack(here), chunk -> new HashMap<>()).put(here, aged);
            COUNT.merge(sl, 1, Integer::sum);
        }
        aged.now = next;
        aged.until = sl.getGameTime() + ticks;
        sl.setBlock(pos, next, QUIETLY);
        return true;
    }

    /** Nothing falls, pops off or flows because of it. */
    private static boolean holds(ServerLevel sl, BlockPos pos, BlockState state, BlockState next) {
        if (next.getBlock() instanceof FallingBlock && FallingBlock.isFree(sl.getBlockState(pos.below()))) return false;
        if (!next.isAir() && !next.canSurvive(sl, pos)) return false;
        if (!state.isCollisionShapeFullBlock(sl, pos) || next.isCollisionShapeFullBlock(sl, pos)) return true;
        for (Direction side : Direction.values()) {                              // it gets smaller: what leans on it?
            BlockPos beside = pos.relative(side);
            if (side == Direction.DOWN && !next.isAir()) continue;
            if (!sl.isLoaded(beside)) return false;
            BlockState other = sl.getBlockState(beside);
            if (!other.isAir() && !other.is(BlockTags.LEAVES) && !(other.getBlock() instanceof SlabBlock) && !other.isCollisionShapeFullBlock(sl, beside)) return false;
        }
        return true;
    }

    /**
     * Up to 'most' blocks somewhere within 'radius' of 'center' age by one stage, for 'ticks' each, looked for in 'tries' random
     * places: near the surface or near the height of the center, a little more often close by, and only where one can be seen.
     */
    public static int sprinkle(@Nullable LivingEntity cause, ServerLevel sl, Vec3 center, double radius, int most, int tries, int ticks, @Nullable Consumer<BlockPos> onAged) {
        return sprinkle(cause, sl, center, radius, most, tries, ticks, state -> false, onAged);
    }

    /** The same, but what 'spared' says yes to does not age. */
    public static int sprinkle(@Nullable LivingEntity cause, ServerLevel sl, Vec3 center, double radius, int most, int tries, int ticks,
                               java.util.function.Predicate<BlockState> spared, @Nullable Consumer<BlockPos> onAged) {
        if (!mayAge(cause, sl)) return 0;
        RandomSource random = sl.getRandom();
        int done = 0;
        for (int i = 0; i < tries && done < most; i++) {
            double yaw = random.nextDouble() * Math.PI * 2, away = radius * Math.pow(random.nextDouble(), 0.7);
            BlockPos pos = BlockPos.containing(center.x + Math.cos(yaw) * away, center.y + random.nextInt(11) - 4, center.z + Math.sin(yaw) * away);
            if (!sl.isLoaded(pos)) continue;
            if (random.nextBoolean()) {
                int top = sl.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1 - random.nextInt(4);
                if (Math.abs(top - center.y) > radius) continue;
                pos = pos.atY(top);
            }
            if (!isSeen(sl, pos) || spared.test(sl.getBlockState(pos)) || !ageOne(cause, sl, pos, ticks)) continue;
            done++;
            if (onAged != null) onAged.accept(pos);
        }
        return done;
    }

    private static boolean isSeen(ServerLevel sl, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            if (sl.isLoaded(beside) && !sl.getBlockState(beside).isSolidRender()) return true;
        }
        return false;
    }

    // =========================
    // What it was
    // =========================

    private static @Nullable Aged find(ServerLevel sl, BlockPos pos) {
        return AGED.getOrDefault(sl, Map.of()).getOrDefault(ChunkPos.pack(pos), Map.of()).get(pos);
    }

    private static @Nullable Aged forget(ServerLevel sl, BlockPos pos) {
        Map<Long, Map<BlockPos, Aged>> chunks = AGED.get(sl);
        Map<BlockPos, Aged> here = chunks == null ? null : chunks.get(ChunkPos.pack(pos));
        Aged aged = here == null ? null : here.remove(pos);
        if (aged == null) return null;
        if (here.isEmpty()) chunks.remove(ChunkPos.pack(pos));
        COUNT.merge(sl, -1, Integer::sum);
        return aged;
    }

    /** Still what the ageing made of it (a crop may have grown and grass may have caught snow, a second slab is somebody's work). */
    private static boolean isStill(BlockState state, BlockState aged) {
        if (aged.isAir() && state.is(Blocks.SNOW)) return true;                  // it has only snowed in where something withered
        return state == aged || state.is(aged.getBlock()) && !(state.getBlock() instanceof SlabBlock);
    }

    public static boolean isAged(ServerLevel sl, BlockPos pos) {
        Aged aged = find(sl, pos);
        return aged != null && sl.isLoaded(pos) && isStill(sl.getBlockState(pos), aged.now);
    }

    /** What stood here before it aged, or null if nothing did. */
    public static @Nullable BlockState original(ServerLevel sl, BlockPos pos) {
        return isAged(sl, pos) ? find(sl, pos).original : null;
    }

    /** It is what it was, now. False if nothing had aged here, or it is something else by now. */
    public static boolean restore(ServerLevel sl, BlockPos pos) {
        boolean still = isAged(sl, pos);
        Aged aged = forget(sl, pos);
        if (!still) return false;
        // a plant whose ground has aged under it needs that ground first
        if (!aged.original.canSurvive(sl, pos) && isAged(sl, pos.below())) restore(sl, pos.below());
        if (!aged.original.canSurvive(sl, pos)) return false;
        return sl.setBlock(pos, aged.original, QUIETLY);
    }

    public static void restoreAll(ServerLevel sl) {
        for (Map<BlockPos, Aged> chunk : List.copyOf(AGED.getOrDefault(sl, Map.of()).values()))
            for (BlockPos pos : List.copyOf(chunk.keySet())) restore(sl, pos);
        AGED.remove(sl);
        COUNT.remove(sl);
    }

    /** Someone would be stuck in it. */
    private static boolean isInTheWay(ServerLevel sl, BlockPos pos, Aged aged) {
        return aged.original.isCollisionShapeFullBlock(sl, pos) && !aged.now.isCollisionShapeFullBlock(sl, pos)
                && !sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos), one -> one.isAlive() && !one.isSpectator()).isEmpty();
    }

    // =========================
    // Moments
    // =========================

    @SubscribeEvent
    public static void onBlockAgingTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel sl) || sl.getGameTime() % 20 != 0 || !AGED.containsKey(sl)) return;
        long now = sl.getGameTime();
        for (Map<BlockPos, Aged> chunk : List.copyOf(AGED.get(sl).values())) {
            for (Map.Entry<BlockPos, Aged> entry : List.copyOf(chunk.entrySet())) {
                Aged aged = entry.getValue();
                if (aged.until > now) continue;
                if (isInTheWay(sl, entry.getKey(), aged)) aged.until = now + LATER;
                else restore(sl, entry.getKey());
            }
        }
        if (AGED.get(sl).isEmpty()) AGED.remove(sl);
    }

    /** The chunk is saved right after this: straight into it, without waking the level. */
    @SubscribeEvent
    public static void onBlockAgingUnload(ChunkEvent.Unload event) {
        if (!(event.getChunk() instanceof LevelChunk chunk) || !(chunk.getLevel() instanceof ServerLevel sl) || !AGED.containsKey(sl)) return;
        Map<BlockPos, Aged> here = AGED.get(sl).remove(chunk.getPos().pack());
        if (here == null) return;
        COUNT.merge(sl, -here.size(), Integer::sum);
        here.forEach((pos, aged) -> {
            if (isStill(chunk.getBlockState(pos), aged.now)) chunk.setBlockState(pos, aged.original, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        });
    }

    @SubscribeEvent
    public static void onBlockAgingServerStops(ServerStoppingEvent event) {
        for (ServerLevel sl : List.copyOf(AGED.keySet())) restoreAll(sl);
        AGED.clear();
        COUNT.clear();
        PLACED.clear();
    }

    /** What somebody builds is theirs: it does not turn back, and it does not age at once. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBlockAgingPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || !(event.getEntity() instanceof ServerPlayer)) return;
        forget(sl, event.getPos());
        PLACED.put(GlobalPos.of(sl.dimension(), event.getPos().immutable()), sl.getGameTime());
    }

    /** Stone that has crumbled to gravel loses its hold: it is stone again rather than fall and be lost. */
    @SubscribeEvent
    public static boolean onBlockAgingFalls(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof FallingBlockEntity falling) || !(event.getLevel() instanceof ServerLevel sl)) return false;
        BlockPos pos = falling.getStartPos();
        Aged aged = find(sl, pos);
        if (aged == null || !falling.getBlockState().is(aged.now.getBlock()) || !sl.getBlockState(pos).canBeReplaced()) return false;
        forget(sl, pos);
        sl.setBlock(pos, aged.original, Block.UPDATE_ALL);
        return true;
    }
}
