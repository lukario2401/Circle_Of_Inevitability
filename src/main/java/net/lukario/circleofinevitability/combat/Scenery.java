package net.lukario.circleofinevitability.combat;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A place that looks different, to everybody who stands in it, for a while: ash for grass, bone for trees, black water, another sky. No
 * block is touched. Only what is sent to the players' games changes, so nothing can be lost, nothing drops, and mobs, redstone and
 * whoever stands outside know nothing of it. For a wilderness somebody unfolds, a dream, the hour a town was burned.
 *
 *   private static final Scenery.Look ASH = Scenery.look()
 *           .ground(Blocks.CALCITE, Blocks.DIORITE)          // earth, grass, sand and gravel. Several: they lie in patches
 *           .stone(Blocks.TUFF)                              // what is under it, in cliffs and caves
 *           .wood(Blocks.BONE_BLOCK).leaves(Blocks.PALE_OAK_LEAVES)
 *           .plants(Blocks.DEAD_BUSH, Blocks.AIR)            // grass and flowers
 *           .grows(0.02f, Blocks.DEAD_BUSH)                  // on bare ground, two in a hundred blocks
 *           .turns(state -> state.is(Blocks.BRICKS), Blocks.CRACKED_STONE_BRICKS)       // anything else
 *           .biome("circle_of_inevitability:paramita_wilderness")   // sky, water, and the tint of grass and leaves
 *           .fog(0xB9B4AE, 18, 60);                          // clear for 18 blocks, nothing left to see at 60
 *
 *   Scenery.look().nothing()                    // all of it is gone: a house nobody sees any more. Blocks still stop whoever walks there!
 *   Scenery.at(...).seenFrom(96)                // whoever is this far outside of it sees it too (default: only those inside)
 *
 *   Scenery place = Scenery.at(ASH, center, 32).lasts(800).open(caster, sl, "my_pathway_ash");
 *           .height(20).depth(8)                // how far up and down it reaches (default: as far as to the sides)
 *           .seenBy(player -> ...)              // who sees it (default: everybody inside)
 *   Scenery.close(caster, "my_pathway_ash")    Scenery.isOpen(caster, name)    place.end()    place.covers(at)
 *   place.seen(pos)                             // what stands there for those who see it
 *
 * WHAT MAY TURN INTO WHAT. Only blocks one can walk on, through and into just the same: the same collision shape, the same water in it,
 * neither slippery nor sticky nor climbable where the other is not. Anything else in a recipe stays as it is, so nobody falls through a
 * floor that is only a picture or hangs in the air over one. Chests, signs and whatever else holds something are never changed.
 *
 * It spreads from the middle outward, one piece of 16 by 16 blocks each tick (about a second for a radius of 32, three for 48), and the
 * truth returns as fast when it ends or when somebody leaves it. A block that really changes, a chunk that is sent again, a player who
 * walks in or joins: they see it as they should a moment later. It ends when its owner dies, leaves or changes world. Not saved.
 *
 * What it does not do: it hurts, holds and hides nobody (hiding who is inside from those outside: combat/Seclusion), and digging a
 * block takes as long as the real one does. Two on top of each other: the newest is seen.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Scenery {

    /** Pieces of 16 by 16 blocks worked out in a tick, sent to one player in a tick, and given back to one player in a tick. */
    public static int PAINTS_PER_TICK = 1, SENDS_PER_TICK = 2, RETURNS_PER_TICK = 3;
    /** Who stands in it is looked up this often. */
    private static final int LOOKS_AROUND = 5;
    /** The game has sent the real block by then. */
    private static final int AFTER_CHANGE = 2;
    private static final int FOG_EVERY = 20;

    /** What a block does to whoever touches it: never shown and never covered up. */
    private static final Set<Block> TOUCHY = Set.of(Blocks.COBWEB, Blocks.SLIME_BLOCK, Blocks.HONEY_BLOCK, Blocks.POWDER_SNOW, Blocks.SWEET_BERRY_BUSH,
            Blocks.BUBBLE_COLUMN, Blocks.SCAFFOLDING, Blocks.NETHER_PORTAL, Blocks.END_PORTAL, Blocks.END_GATEWAY, Blocks.MAGMA_BLOCK, Blocks.CACTUS,
            Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.BARRIER, Blocks.LIGHT, Blocks.STRUCTURE_VOID);

    // =========================
    // The look
    // =========================

    private record Rule(Predicate<BlockState> what, Block[] into) {}

    /** The recipe of a look. Keep it in a constant and use it as often as you like. */
    public static final class Look {
        private static final Rule STAYS = new Rule(state -> true, new Block[0]);
        private final List<Rule> rules = new ArrayList<>();
        private final Map<BlockState, Rule> known = new IdentityHashMap<>();
        private Block[] grows = {};
        private float growth;
        private @Nullable ResourceKey<Biome> biome;
        private int fog = -1;
        private boolean nothing;
        private float near, far;

        private Look() {}

        /** Whatever this says yes to becomes one of these. The first line that fits a block counts. */
        public Look turns(Predicate<BlockState> what, Block... into) {
            rules.add(new Rule(what, into));
            return this;
        }

        /** Earth, grass, sand, gravel, clay, snow and moss. */
        public Look ground(Block... into) { return turns(Scenery::isGround, into); }

        /** Natural stone of all three worlds, and the ore in it. */
        public Look stone(Block... into) { return turns(Scenery::isStone, into); }

        public Look wood(Block... into) { return turns(state -> state.is(BlockTags.LOGS), into); }

        public Look leaves(Block... into) { return turns(state -> state.is(BlockTags.LEAVES), into); }

        /** Whatever small grows there: grass, flowers, ferns, mushrooms. AIR: it is gone. */
        public Look plants(Block... into) { return turns(Scenery::isPlant, into); }

        /** On bare ground of the open air stands one of these, with this chance (0 to 1) for each block. Few: whoever aims at something behind it hits the plant. */
        public Look grows(float chance, Block... plants) {
            growth = chance;
            grows = plants;
            return this;
        }

        /** Nothing is there, whatever it is, chests too. The blocks still stop them: keep those who see it out, or lead them round it. */
        public Look nothing() {
            nothing = true;
            return this;
        }

        /** The biome they seem to be in: its sky, water, fog, music, and the tint of grass and leaves. One that nobody has written changes nothing. */
        public Look biome(String id) {
            biome = ResourceKey.create(Registries.BIOME, Identifier.parse(id));
            return this;
        }

        /** Whoever stands in it sees clearly for 'near' blocks and nothing beyond 'far' (combat/FogVeil), so that the world outside is lost in this colour. */
        public Look fog(int rgb, float near, float far) {
            this.fog = rgb;
            this.near = near;
            this.far = far;
            return this;
        }

        private Rule rule(BlockState state) {
            return known.computeIfAbsent(state, one -> {
                if (one.isAir() || one.hasBlockEntity()) return STAYS;
                for (Rule rule : rules) if (rule.what.test(one)) return rule;
                return STAYS;
            });
        }
    }

    public static Look look() { return new Look(); }

    private static boolean isGround(BlockState state) {
        return state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(BlockTags.SAND) || state.is(BlockTags.NYLIUM) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY)
                || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.END_STONE);
    }

    private static boolean isStone(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.BADLANDS_TERRACOTTA)
                || state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK) || state.is(net.minecraftforge.common.Tags.Blocks.ORES);
    }

    private static boolean isPlant(BlockState state) {
        return state.is(BlockTags.REPLACEABLE_BY_TREES) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.CLIMBABLE) && state.getFluidState().isEmpty()
                || state.is(BlockTags.FLOWERS) || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.WARPED_FUNGUS) || state.is(Blocks.CRIMSON_FUNGUS);
    }

    // =========================
    // What may turn into what
    // =========================

    private static final Long2BooleanOpenHashMap SAME = new Long2BooleanOpenHashMap();

    /** Can one be shown in place of the other: whoever walks, climbs, swims or stands there notices nothing. */
    public static boolean sameToTheTouch(BlockState real, BlockState seen) {
        long key = (long) Block.getId(real) << 32 | Block.getId(seen);
        if (SAME.containsKey(key)) return SAME.get(key);
        boolean same = compare(real, seen);
        SAME.put(key, same);
        return same;
    }

    private static boolean compare(BlockState real, BlockState seen) {
        Block one = real.getBlock(), other = seen.getBlock();
        if (real.hasBlockEntity() || seen.hasBlockEntity() || TOUCHY.contains(one) || TOUCHY.contains(other)) return false;
        if (one.hasDynamicShape() || other.hasDynamicShape() || real.getFluidState() != seen.getFluidState()) return false;
        if (real.is(BlockTags.CLIMBABLE) != seen.is(BlockTags.CLIMBABLE)) return false;
        if (one.getFriction() != other.getFriction() || one.getSpeedFactor() != other.getSpeedFactor() || one.getJumpFactor() != other.getJumpFactor()) return false;
        VoxelShape its = shape(real), shown = shape(seen);
        if (its.isEmpty() && shown.isEmpty()) return true;
        return !real.hasOffsetFunction() && !seen.hasOffsetFunction() && !Shapes.joinIsNotEmpty(its, shown, BooleanOp.NOT_SAME);
    }

    private static VoxelShape shape(BlockState state) { return state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }

    // =========================
    // One place
    // =========================

    /** One block that looks different. */
    private record Swap(BlockState real, BlockState seen) {}

    /** What looks different in one chunk, worked out once for everybody. */
    private static final class Patch {
        final ChunkPos pos;
        final Map<BlockPos, Swap> swaps = new HashMap<>();
        @Nullable List<Packet<?>> packets;

        Patch(ChunkPos pos) { this.pos = pos; }
    }

    /** Somebody who sees it: what their game was told, what it has still to be told, and what it has to be told the truth about. */
    private static final class View {
        final ServerPlayer player;
        final LongOpenHashSet shown = new LongOpenHashSet();
        final LongLinkedOpenHashSet toShow = new LongLinkedOpenHashSet(), toReturn = new LongLinkedOpenHashSet();
        boolean leaving;

        View(ServerPlayer player) { this.player = player; }
    }

    private static final List<Scenery> OPEN = new ArrayList<>();

    private final Look look;
    private final Vec3 center;
    private final double radius;
    private double height, depth;
    private int lasts = 200;
    private Predicate<ServerPlayer> seenBy = player -> true;
    private double from;

    private LivingEntity owner;
    private ServerLevel level;
    private String name = "";
    private @Nullable Holder<Biome> biome;
    private int age, sweep;
    private boolean closed;
    /** Chunks not worked out yet, the nearest first. */
    private final LongLinkedOpenHashSet blank = new LongLinkedOpenHashSet();
    private final Long2ObjectLinkedOpenHashMap<Patch> patches = new Long2ObjectLinkedOpenHashMap<>();
    private final Map<UUID, View> views = new HashMap<>();
    /** Something really changed there: looked at again at this age. */
    private final Map<BlockPos, Integer> changed = new HashMap<>();

    private Scenery(Look look, Vec3 center, double radius) {
        this.look = look;
        this.center = center;
        this.radius = Mth.clamp(radius, 1, 64);
        this.height = this.depth = this.radius;
    }

    public static Scenery at(Look look, Vec3 center, double radius) { return new Scenery(look, center, radius); }

    public Scenery height(double blocks) { this.height = Math.max(1, blocks); return this; }
    public Scenery depth(double blocks) { this.depth = Math.max(0, blocks); return this; }
    public Scenery lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    /** Asked of everybody inside, four times a second. */
    public Scenery seenBy(Predicate<ServerPlayer> who) { this.seenBy = who; return this; }

    /** Whoever is within so many blocks of its edge sees it as well. */
    public Scenery seenFrom(double blocks) { this.from = Math.max(0, blocks); return this; }

    private boolean inView(Vec3 at) {
        if (from <= 0) return covers(at);
        double x = at.x - center.x, z = at.z - center.z, far = radius + from;
        return x * x + z * z <= far * far;
    }

    /** From now on. One of that name the owner has already ends first. */
    public Scenery open(LivingEntity owner, ServerLevel sl, String name) {
        close(owner, name);
        this.owner = owner;
        this.level = sl;
        this.name = name;
        this.biome = look.biome == null ? null : sl.registryAccess().lookupOrThrow(Registries.BIOME).get(look.biome).orElse(null);
        List<ChunkPos> near = new ArrayList<>();
        for (int x = Mth.floor(center.x - radius) >> 4; x <= Mth.floor(center.x + radius) >> 4; x++)
            for (int z = Mth.floor(center.z - radius) >> 4; z <= Mth.floor(center.z + radius) >> 4; z++) if (reaches(x, z)) near.add(new ChunkPos(x, z));
        near.sort(java.util.Comparator.comparingDouble(pos -> toMiddle(pos, center)));
        for (ChunkPos pos : near) blank.add(pos.pack());
        OPEN.add(this);
        return this;
    }

    public Vec3 center() { return center; }
    public double radius() { return radius; }
    public int ticksLeft() { return closed ? 0 : Math.max(0, lasts - age); }

    public boolean covers(Vec3 at) {
        double x = at.x - center.x, z = at.z - center.z;
        return x * x + z * z <= radius * radius && at.y >= center.y - depth && at.y <= center.y + height;
    }

    /** What stands at that spot for those who see the place: the picture, or the real block where there is none. */
    public BlockState seen(BlockPos pos) {
        Patch patch = patches.get(ChunkPos.pack(pos));
        Swap swap = patch == null ? null : patch.swaps.get(pos);
        return swap == null || closed ? level.getBlockState(pos) : swap.seen;
    }

    /** Does this player see it (all of it, or as much as was sent yet)? */
    public boolean isSeenBy(ServerPlayer player) {
        View view = views.get(player.getUUID());
        return !closed && view != null && !view.leaving;
    }

    public static boolean isOpen(LivingEntity owner, String name) { return find(owner, name) != null; }

    public static @Nullable Scenery find(LivingEntity owner, String name) {
        for (Scenery one : OPEN) if (!one.closed && one.name.equals(name) && one.owner.getUUID().equals(owner.getUUID())) return one;
        return null;
    }

    public static void close(LivingEntity owner, String name) {
        Scenery open = find(owner, name);
        if (open != null) open.end();
    }

    /** The world is itself again: piece by piece, in the next ticks. */
    public void end() {
        if (closed) return;
        closed = true;
        blank.clear();
        for (View view : views.values()) leave(view);
    }

    private boolean reaches(int chunkX, int chunkZ) {
        double x = Mth.clamp(center.x, chunkX << 4, (chunkX << 4) + 16) - center.x, z = Mth.clamp(center.z, chunkZ << 4, (chunkZ << 4) + 16) - center.z;
        return x * x + z * z <= radius * radius;
    }

    private static double toMiddle(ChunkPos pos, Vec3 at) {
        double x = pos.getMiddleBlockX() - at.x, z = pos.getMiddleBlockZ() - at.z;
        return x * x + z * z;
    }

    // =========================
    // Working out what is seen
    // =========================

    private void paintNext() {
        int tries = blank.size();
        for (int painted = 0; painted < PAINTS_PER_TICK && tries > 0; tries--) {
            long next = blank.removeFirstLong();
            ChunkPos pos = ChunkPos.unpack(next);
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
            if (chunk == null) {
                blank.addAndMoveToLast(next);                                       // nobody near enough to have it loaded: later
                continue;
            }
            Patch patch = new Patch(pos);
            paint(patch, chunk);
            patches.put(next, patch);
            for (View view : views.values()) if (!view.leaving) view.toShow.add(next);
            painted++;
        }
    }

    private void paint(Patch patch, LevelChunk chunk) {
        int from = Math.max(level.getMinY(), Mth.ceil(center.y - depth - 1)), to = Math.min(level.getMaxY(), Mth.floor(center.y + height));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        for (int index = level.getSectionIndex(from); index <= level.getSectionIndex(to); index++) {
            // open air needs a look only where the ground may be in the section below
            if (sections[index].hasOnlyAir() && (look.grows.length == 0 || index == 0 || sections[index - 1].hasOnlyAir())) continue;
            int bottom = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(index));
            for (int y = Math.max(from, bottom); y <= Math.min(to, bottom + 15); y++)
                for (int x = patch.pos.getMinBlockX(); x <= patch.pos.getMaxBlockX(); x++)
                    for (int z = patch.pos.getMinBlockZ(); z <= patch.pos.getMaxBlockZ(); z++) {
                        if (!isInReach(x, z)) continue;
                        BlockState real = chunk.getBlockState(at.set(x, y, z)), seen = picture(at, real);
                        if (seen != null) patch.swaps.put(at.immutable(), new Swap(real, seen));
                    }
        }
    }

    private boolean isInReach(int x, int z) {
        double dx = x + 0.5 - center.x, dz = z + 0.5 - center.z;
        return dx * dx + dz * dz <= radius * radius;
    }

    /** What that block looks like here, or null: as it is. */
    private @Nullable BlockState picture(BlockPos pos, BlockState real) {
        if (look.nothing) return real.isAir() ? null : Blocks.AIR.defaultBlockState();
        if (real.isAir()) return grown(pos, real);
        Rule rule = look.rule(real);
        if (rule.into.length == 0) return null;
        if (real.isSolidRender() && !isExposed(pos)) return null;
        BlockState seen = pick(rule.into, pos).getBlock().withPropertiesOf(real);
        if (seen.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) != real.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            if (real.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {         // the upper half of tall grass has nothing to be
                if (real.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) seen = Blocks.AIR.defaultBlockState();
            } else return null;                                                     // and no small flower is half of a big one
        }
        return seen != real && sameToTheTouch(real, seen) ? seen : null;
    }

    private @Nullable BlockState grown(BlockPos pos, BlockState real) {
        if (look.grows.length == 0 || !real.is(Blocks.AIR)) return null;
        long luck = Mth.getSeed(pos.getX(), pos.getY(), pos.getZ()) >>> 16;
        if (luck % 10000 >= look.growth * 10000) return null;
        BlockState below = state(pos.getX(), pos.getY() - 1, pos.getZ());
        if (below == null || !isGround(below) || !below.isSolidRender()) return null;
        BlockState seen = look.grows[(int) (luck / 10000 % look.grows.length)].defaultBlockState();
        return seen.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || !sameToTheTouch(real, seen) ? null : seen;
    }

    private boolean isExposed(BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState beside = state(pos.getX() + side.getStepX(), pos.getY() + side.getStepY(), pos.getZ() + side.getStepZ());
            if (beside != null && !beside.isSolidRender()) return true;
        }
        return false;
    }

    /** What is really there; null: not loaded, or outside the world. Never loads anything. */
    private @Nullable BlockState state(int x, int y, int z) {
        if (level.isOutsideBuildHeight(y)) return null;
        LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        return chunk == null ? null : chunk.getBlockState(new BlockPos(x, y, z));
    }

    /** The same block always gets the same picture. Neighbours mostly get the same: patches, with a few strays. */
    private static BlockState pick(Block[] from, BlockPos pos) {
        if (from.length == 1) return from[0].defaultBlockState();
        long own = Mth.getSeed(pos.getX(), pos.getY(), pos.getZ()) >>> 16, patch = Mth.getSeed(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2) >>> 16;
        return from[(int) ((own % 10 < 4 ? own / 10 : patch) % from.length)].defaultBlockState();
    }

    // =========================
    // Telling the players' games
    // =========================

    private void show(View view, long where) {
        Patch patch = patches.get(where);
        if (patch == null) return;
        if (patch.packets == null) patch.packets = packets(patch);
        for (Packet<?> packet : patch.packets) view.player.connection.send(packet);
        view.shown.add(where);
    }

    private List<Packet<?>> packets(Patch patch) {
        List<Packet<?>> packets = new ArrayList<>();
        Packet<?> sky = biomes(patch.pos, true);
        if (sky != null) packets.add(sky);
        Map<BlockPos, BlockState> seen = new HashMap<>();
        patch.swaps.forEach((pos, swap) -> seen.put(pos, swap.seen));
        packets.addAll(blocks(seen));
        return packets;
    }

    /** The truth about one chunk, for one of them. Where another scenery lies there too, that one is seen again. */
    private void giveBack(View view, long where) {
        view.shown.remove(where);
        Patch patch = patches.get(where);
        if (patch == null || view.player.level() != level) return;
        LevelChunk chunk = level.getChunkSource().getChunkNow(patch.pos.x(), patch.pos.z());
        if (chunk == null) return;                                                  // their game has forgotten it as well
        Map<BlockPos, BlockState> real = new HashMap<>();
        for (BlockPos pos : patch.swaps.keySet()) real.put(pos, chunk.getBlockState(pos));
        for (Packet<?> packet : blocks(real)) view.player.connection.send(packet);
        if (look.nothing) for (BlockPos pos : patch.swaps.keySet()) if (chunk.getBlockEntity(pos) != null && chunk.getBlockEntity(pos).getUpdatePacket() instanceof Packet<?> inside) view.player.connection.send(inside);
        Packet<?> sky = biomes(patch.pos, false);
        if (sky != null) view.player.connection.send(sky);
        for (Scenery other : OPEN) {
            View theirs = other == this || other.closed || other.level != level ? null : other.views.get(view.player.getUUID());
            if (theirs != null && theirs.shown.contains(where)) theirs.toShow.add(where);
        }
    }

    /** One packet for each section of 16 blocks. Written and read back, for the game builds this packet only out of real sections. */
    private static List<Packet<?>> blocks(Map<BlockPos, BlockState> states) {
        Map<SectionPos, List<BlockPos>> bySection = new HashMap<>();
        for (BlockPos pos : states.keySet()) bySection.computeIfAbsent(SectionPos.of(pos), section -> new ArrayList<>()).add(pos);
        List<Packet<?>> packets = new ArrayList<>();
        bySection.forEach((section, blocks) -> {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            SectionPos.STREAM_CODEC.encode(buffer, section);
            buffer.writeVarInt(blocks.size());
            for (BlockPos pos : blocks) buffer.writeVarLong((long) Block.getId(states.get(pos)) << 12 | SectionPos.sectionRelativePos(pos));
            packets.add(ClientboundSectionBlocksUpdatePacket.STREAM_CODEC.decode(buffer));
        });
        return packets;
    }

    /** The biomes of one chunk: with the look's inside the place, or as they are. */
    private @Nullable Packet<?> biomes(ChunkPos pos, boolean changed) {
        LevelChunk chunk = biome == null ? null : level.getChunkSource().getChunkNow(pos.x(), pos.z());
        if (chunk == null) return null;
        if (!changed) return ClientboundChunksBiomesPacket.forChunks(List.of(chunk));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        for (int index = 0; index < chunk.getSections().length; index++) {
            var real = chunk.getSections()[index].getBiomes();
            PalettedContainer<Holder<Biome>> shown = real.recreate();
            int bottom = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(index));
            for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) for (int z = 0; z < 4; z++) {
                Vec3 at = new Vec3(pos.getMinBlockX() + x * 4 + 2, bottom + y * 4 + 2, pos.getMinBlockZ() + z * 4 + 2);
                shown.getAndSetUnchecked(x, y, z, covers(at) ? biome : real.get(x, y, z));
            }
            shown.write(buffer);
        }
        byte[] bytes = new byte[buffer.readableBytes()];
        buffer.readBytes(bytes);
        return new ClientboundChunksBiomesPacket(List.of(new ClientboundChunksBiomesPacket.ChunkBiomeData(pos, bytes)));
    }

    // =========================
    // Who sees it
    // =========================

    private void lookAround() {
        for (ServerPlayer player : level.players()) {
            View view = views.get(player.getUUID());
            if (view != null && view.player != player) {                            // died and is back: their game has forgotten everything
                views.remove(player.getUUID());
                view = null;
            }
            boolean sees = player.isAlive() && inView(player.position()) && seenBy.test(player);
            if (sees && (view == null || view.leaving)) enter(player, view);
            else if (!sees && view != null && !view.leaving) leave(view);
        }
        views.values().removeIf(view -> view.player.level() != level || view.player.hasDisconnected());
    }

    private void enter(ServerPlayer player, @Nullable View before) {
        View view = before == null ? new View(player) : before;
        view.leaving = false;
        view.toReturn.clear();
        views.put(player.getUUID(), view);
        List<Patch> all = new ArrayList<>(patches.values());
        all.sort(java.util.Comparator.comparingDouble(patch -> toMiddle(patch.pos, player.position())));
        for (Patch patch : all) if (!view.shown.contains(patch.pos.pack())) view.toShow.add(patch.pos.pack());
        fog(player);
    }

    private void leave(View view) {
        if (view.leaving) return;
        view.leaving = true;
        view.toShow.clear();
        view.toReturn.addAll(view.shown);
        if (look.fog >= 0) FogVeil.lift(view.player, "scenery_" + name);
    }

    private void fog(ServerPlayer player) {
        if (look.fog >= 0) FogVeil.show(player, "scenery_" + name, look.fog, look.near, look.far, FOG_EVERY + 15);
    }

    private void tell(View view) {
        for (int i = 0; i < SENDS_PER_TICK && !view.toShow.isEmpty(); i++) show(view, view.toShow.removeFirstLong());
        for (int i = 0; i < RETURNS_PER_TICK && !view.toReturn.isEmpty(); i++) giveBack(view, view.toReturn.removeFirstLong());
    }

    // =========================
    // Real changes
    // =========================

    /** Whatever happened there, the block and its neighbours are looked at again once the game has sent the truth. */
    private void touched(BlockPos pos) {
        if (Math.abs(pos.getX() - center.x) > radius + 2 || Math.abs(pos.getZ() - center.z) > radius + 2) return;
        changed.put(pos.immutable(), age + AFTER_CHANGE);
        for (Direction side : Direction.values()) changed.put(pos.relative(side), age + AFTER_CHANGE);
    }

    private void lookAgain() {
        for (Iterator<Map.Entry<BlockPos, Integer>> all = changed.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<BlockPos, Integer> one = all.next();
            if (one.getValue() > age) continue;
            all.remove();
            repaint(one.getKey());
        }
    }

    private void repaint(BlockPos pos) {
        long where = ChunkPos.pack(pos);
        Patch patch = patches.get(where);
        BlockState real = patch == null || !covers(Vec3.atCenterOf(pos)) ? null : state(pos.getX(), pos.getY(), pos.getZ());
        if (real == null) return;
        BlockState seen = picture(pos, real);
        Swap before = seen == null ? patch.swaps.remove(pos) : patch.swaps.put(pos, new Swap(real, seen));
        if (seen == null && before == null) return;
        patch.packets = null;
        Packet<?> packet = new ClientboundBlockUpdatePacket(pos, seen == null ? real : seen);
        for (View view : views.values()) if (!view.leaving && view.shown.contains(where)) view.player.connection.send(packet);
    }

    /** One chunk a tick is compared with the world: what changed without anybody saying so. */
    private void sweep() {
        if (patches.isEmpty()) return;
        List<Patch> all = List.copyOf(patches.values());
        Patch patch = all.get(sweep++ % all.size());
        LevelChunk chunk = level.getChunkSource().getChunkNow(patch.pos.x(), patch.pos.z());
        if (chunk == null) return;
        List<BlockPos> other = new ArrayList<>();
        patch.swaps.forEach((pos, swap) -> { if (chunk.getBlockState(pos) != swap.real) other.add(pos); });
        other.forEach(this::touched);
    }

    // =========================
    // Time and events
    // =========================

    private void tick() {
        age++;
        if (!closed && (age >= lasts || !Spells.casterStillHere(owner, level))) end();
        if (!closed) {
            paintNext();
            if (age % LOOKS_AROUND == 1) lookAround();
            if (!changed.isEmpty()) lookAgain();
            sweep();
            if (age % FOG_EVERY == 0) for (View view : views.values()) if (!view.leaving) fog(view.player);
        }
        views.values().removeIf(view -> view.player.hasDisconnected() || view.player.level() != level);
        for (View view : views.values()) tell(view);
        views.values().removeIf(view -> view.leaving && view.toReturn.isEmpty());
    }

    @SubscribeEvent
    public static void onSceneryLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (OPEN.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        for (Scenery one : List.copyOf(OPEN)) if (one.level == sl) one.tick();
        OPEN.removeIf(one -> one.closed && one.views.isEmpty());
    }

    /** Their game was sent the real chunk (again). */
    @SubscribeEvent
    public static void onSceneryChunkSent(ChunkWatchEvent.Watch event) {
        for (Scenery one : OPEN) {
            View view = one.closed || one.level != event.getLevel() ? null : one.views.get(event.getPlayer().getUUID());
            long where = event.getPos().pack();
            if (view != null && !view.leaving && one.patches.containsKey(where)) view.toShow.add(where);
        }
    }

    private static void touched(Object level, BlockPos pos) {
        for (Scenery one : OPEN) if (!one.closed && one.level == level) one.touched(pos);
    }

    @SubscribeEvent
    public static void onSceneryBlockChanged(BlockEvent.NeighborNotifyEvent event) {
        if (!OPEN.isEmpty()) touched(event.getLevel(), event.getPos());
    }

    @SubscribeEvent
    public static void onSceneryBlockBroken(BlockEvent.BreakEvent event) {
        if (!OPEN.isEmpty()) touched(event.getLevel(), event.getPos());
    }

    /** The game answers every use of a block with the real blocks there. */
    @SubscribeEvent
    public static void onSceneryBlockUsed(PlayerInteractEvent.RightClickBlock event) {
        if (OPEN.isEmpty()) return;
        touched(event.getLevel(), event.getPos());
        if (event.getFace() != null) touched(event.getLevel(), event.getPos().relative(event.getFace()));
    }

    @SubscribeEvent
    public static void onSceneryBlockStruck(PlayerInteractEvent.LeftClickBlock event) {
        if (!OPEN.isEmpty()) touched(event.getLevel(), event.getPos());
    }

    @SubscribeEvent
    public static void onSceneryLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        for (Scenery one : OPEN) one.views.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onSceneryLevelUnload(LevelEvent.Unload event) {
        OPEN.removeIf(one -> one.level == event.getLevel());
    }

    @SubscribeEvent
    public static void onSceneryServerStopped(ServerStoppedEvent event) {
        OPEN.clear();
        SAME.clear();
    }
}
