package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Declining;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ash Desert (part 4): from Noon on, while the glass is broken, the ground round the holder turns to ash as they walk.
 *
 *  - Real blocks, through combat/BlockAging.turn: they always come back, less than ASH_BACK ticks after the holder has gone, sealed the
 *    glass, died, logged out or the fight was over. Ash is grey rock that neither falls nor changes by itself.
 *  - Only open natural ground: earth, sand, gravel and plain rock with nothing on it but air or a small plant, which goes and
 *    comes back with it. Never ores, worked blocks (planks, bricks, cobblestone), what a player has just placed, or ground that carries something else
 *    (a tree, a tall flower, a torch).
 *  - A few blocks a tick, the nearest first, so it spreads from the holder outward and follows them.
 *  - Each second an enemy that stands on ash gains ASH_ROT; fire goes out; and what enemies have conjured or called up within
 *    ASH_RADIUS wears away, as in the Second Law Pathway's Decline (Declining).
 *  - Where blocks may not change (the mobGriefing rule, adventure mode) every enemy standing on the ground counts as on ash.
 *
 * In the inventory there are no Hours, and so no Ash Desert either.
 *
 * It follows the player's own tick, which a game test's player does not have: a test calls open, spread and second itself, on a
 * few blocks, and never turns the ground of the test next door.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AshDesert implements UniquenessBoon {

    static final AshDesert BOON = new AshDesert();

    /** Ticks between two looks whether it should be there. */
    private static final int ASK_EVERY = 10;
    /** Blocks walked before the places nearest to the feet (so many) come first again, and ticks from round to round while standing still. */
    private static final int STEP = 3, NEAR = 60, ROUND_EVERY = 100;

    private static final List<Block> ASH = named("dead_tube_coral_block", "dead_bubble_coral_block", "dead_brain_coral_block",
            "dead_horn_coral_block", "dead_fire_coral_block");
    private static final Set<Block> GROUND = new HashSet<>(named("grass_block", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mycelium",
            "moss_block", "pale_moss_block", "sand", "red_sand", "gravel", "clay", "snow_block", "stone", "granite", "diorite", "andesite",
            "tuff", "deepslate", "calcite", "netherrack", "basalt", "blackstone", "crimson_nylium", "warped_nylium", "end_stone"));
    /** Small, alone in its block, and nothing you would walk against. */
    private static final Set<Block> PLANTS = new HashSet<>(named("short_grass", "fern", "bush", "dead_bush", "short_dry_grass", "tall_dry_grass",
            "firefly_bush", "leaf_litter", "pink_petals", "wildflowers", "snow"));

    /** A place in the desert, seen from its middle. */
    private record Column(int x, int z) {}

    private static List<Column> columns = List.of();
    private static double columnsReach = -1;

    static final class Field {
        final ServerPlayer player;
        final ServerLevel sl;
        final double radius;
        final long opened;
        final Declining powers;
        /** Blocks may change here (asked once a second). */
        boolean turns;
        /** This round: its middle, when it began, and how far it has got. */
        @Nullable Vec3 from;
        long began;
        int next;
        /** Where they last had walked to, and how much of the ground round their feet is done there. */
        @Nullable Vec3 step;
        int near;

        Field(ServerPlayer player, double radius) {
            this.player = player;
            this.sl = player.level();
            this.radius = radius;
            this.opened = sl.getGameTime();
            this.turns = BlockAging.mayAge(player, sl);
            this.powers = new Declining(player, sl, new Look());
        }
    }

    /** How its fires and other people's powers go. */
    private static final class Look implements Declining.Look {
        @Override public void wears(ServerLevel sl, Vec3 at) { HourglassFx.ashCrumbles(sl, at); }
        @Override public void flameDies(ServerLevel sl, Vec3 at) { HourglassFx.ashFireDies(sl, at); }
        @Override public void fireDies(ServerLevel sl, Vec3 at) { HourglassFx.ashFireDies(sl, at); }
    }

    private static final PlayerMap<Field> FIELDS = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION);

    private AshDesert() {}

    private static List<Block> named(String... names) {
        List<Block> blocks = new ArrayList<>();
        for (String name : names) {
            Identifier id = Identifier.parse(name);
            if (BuiltInRegistries.BLOCK.containsKey(id)) blocks.add(BuiltInRegistries.BLOCK.getValue(id));
        }
        return blocks;
    }

    /** Once, from HourglassWiring. */
    static void connect() {
        LastHourglass.onEnd((player, why) -> close(player));
    }

    @Override public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Ash Desert (Noon): the ground within " + (int) HourglassTuning.ASH_RADIUS + " blocks turns to ash as you walk, and"
                + " comes back. Enemies on it rot, fire goes out, and what they conjured or summoned crumbles.");
    }

    // =========================
    // When it is there
    // =========================

    /** Whether it should be there for them now. */
    static boolean isDue(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && LastHourglass.unsealed(player) && Hours.atLeast(player, Hours.Hour.NOON);
    }

    public static boolean isOpen(ServerPlayer player) {
        return FIELDS.has(player);
    }

    /** It begins under their feet. What has begun stays as it is. */
    static Field open(ServerPlayer player, double radius) {
        Field field = FIELDS.get(player);
        if (field == null || field.player != player) FIELDS.put(player, field = new Field(player, radius));
        return field;
    }

    /** It spreads no further and hurts nobody. The ground comes back by itself. */
    static void close(ServerPlayer player) {
        FIELDS.remove(player);
    }

    @SubscribeEvent
    public static void onAshDesertTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        if (player.tickCount % ASK_EVERY == 0) {
            if (isDue(player)) open(player, HourglassTuning.ASH_RADIUS);
            else close(player);
        }
        Field field = FIELDS.get(player);
        if (field == null) return;
        if (field.player != player || field.sl != player.level()) {
            close(player);
            return;
        }
        long age = field.sl.getGameTime() - field.opened;
        if (field.turns) spread(field);
        if (age > 0 && age % 20 == 0) second(field);
    }

    @SubscribeEvent
    public static void onAshDesertServerStops(ServerStoppingEvent event) {
        FIELDS.clear();
    }

    // =========================
    // The ground
    // =========================

    /**
     * One tick of it: the ground round their feet first when they have walked, then a round goes on from its middle outward. New
     * ground turns, and what is ash already is held. Returns how many blocks turned.
     */
    static int spread(Field field) {
        List<Column> all = columns(field.radius);
        Vec3 at = field.player.position();
        if (hasLeft(field.step, at)) {
            field.step = at;
            field.near = 0;
        }
        long now = field.sl.getGameTime();
        if (field.from == null || field.next >= all.size() && (hasLeft(field.from, at) || now - field.began >= ROUND_EVERY)) {
            field.from = at;
            field.began = now;
            field.next = 0;
        }
        BlockPos feet = BlockPos.containing(field.step), middle = BlockPos.containing(field.from);
        int turned = 0, near = Math.min(NEAR, all.size());
        for (int looks = 0; looks < HourglassTuning.ASH_LOOKS && turned < HourglassTuning.ASH_BLOCKS; looks++) {
            if (field.near < near) turned += turnColumn(field, feet, all.get(field.near++));
            else if (field.next < all.size()) turned += turnColumn(field, middle, all.get(field.next++));
            else break;
        }
        return turned;
    }

    private static boolean hasLeft(@Nullable Vec3 spot, Vec3 now) {
        return spot == null || spot.distanceToSqr(now) > STEP * STEP;
    }

    /** Every open piece of ground above and below this place. */
    private static int turnColumn(Field field, BlockPos center, Column column) {
        ServerLevel sl = field.sl;
        BlockPos middle = center.offset(column.x, 0, column.z);
        if (!sl.isLoaded(middle)) return 0;
        int turned = 0;
        BlockState above = sl.getBlockState(middle.above(HourglassTuning.ASH_UP + 1));
        for (int y = HourglassTuning.ASH_UP; y >= -HourglassTuning.ASH_DOWN; y--) {
            BlockPos pos = middle.above(y);
            BlockState state = sl.getBlockState(pos);
            if (isAsh(sl, pos, state)) {
                BlockAging.keep(sl, pos, HourglassTuning.ASH_BACK);
                BlockAging.keep(sl, pos.above(), HourglassTuning.ASH_BACK);
            } else if (isGround(sl, pos, state) && (above.isAir() || isPlant(sl, pos.above(), above)) && turn(field.player, sl, pos, state, above)) {
                turned++;
                HourglassFx.ashSpreads(sl, new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
            }
            above = state;
        }
        return turned;
    }

    /** The plant first, then the ground under it: neither without the other. */
    private static boolean turn(ServerPlayer player, ServerLevel sl, BlockPos pos, BlockState ground, BlockState above) {
        boolean plant = !above.isAir();
        if (plant && !BlockAging.turn(player, sl, pos.above(), Blocks.AIR.defaultBlockState(), HourglassTuning.ASH_BACK)) return false;
        if (BlockAging.turn(player, sl, pos, ashFor(pos, ground), HourglassTuning.ASH_BACK)) return true;
        if (plant) BlockAging.restore(sl, pos.above());
        return false;
    }

    /** The same place always turns into the same ash. */
    private static BlockState ashFor(BlockPos pos, BlockState ground) {
        long mix = pos.getX() * 3129871L ^ pos.getZ() * 116129781L ^ pos.getY() * 7919L;
        mix = mix * mix * 42317861L + mix * 11L;
        int pick = (int) Math.floorMod(mix >> 16, (long) ASH.size());
        if (ground.is(ASH.get(pick))) pick = (pick + 1) % ASH.size();                     // dead coral has to turn into something else
        return ASH.get(pick).defaultBlockState();
    }

    /** Bare earth or rock, a whole block of it, that would not fall when it comes back. */
    static boolean isGround(ServerLevel sl, BlockPos pos, BlockState state) {
        if (state.isAir() || state.hasBlockEntity()) return false;
        if (!GROUND.contains(state.getBlock()) && !state.is(BlockTags.DIRT) && !state.is(BlockTags.SAND)
                && !state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.is(BlockTags.BASE_STONE_NETHER)) return false;
        return state.isCollisionShapeFullBlock(sl, pos)
                && !(state.getBlock() instanceof FallingBlock && FallingBlock.isFree(sl.getBlockState(pos.below())));
    }

    private static boolean isPlant(ServerLevel sl, BlockPos pos, BlockState state) {
        return (PLANTS.contains(state.getBlock()) || state.is(BlockTags.SMALL_FLOWERS)) && state.getFluidState().isEmpty()
                && state.getCollisionShape(sl, pos).isEmpty();
    }

    /** Ground that has turned to ash and comes back (natural tuff is no ash). */
    public static boolean isAsh(ServerLevel sl, BlockPos pos) {
        return sl.isLoaded(pos) && isAsh(sl, pos, sl.getBlockState(pos));
    }

    private static boolean isAsh(ServerLevel sl, BlockPos pos, BlockState state) {
        return ASH.contains(state.getBlock()) && BlockAging.isAged(sl, pos);
    }

    /** The places within 'radius' of the middle, the nearest first. */
    private static List<Column> columns(double radius) {
        if (columnsReach == radius) return columns;
        List<Column> all = new ArrayList<>();
        int reach = (int) Math.ceil(radius);
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) if (x * x + z * z <= radius * radius) all.add(new Column(x, z));
        all.sort(Comparator.comparingInt(column -> column.x * column.x + column.z * column.z));
        columns = all;
        columnsReach = radius;
        return all;
    }

    // =========================
    // Each second
    // =========================

    /** Whoever stands on it rots, fires go out, powers crumble. */
    static void second(Field field) {
        ServerPlayer player = field.player;
        field.turns = BlockAging.mayAge(player, field.sl);
        for (LivingEntity foe : HourglassFoes.near(player, field.radius))
            if (field.turns ? standsOnAsh(field.sl, foe) : foe.onGround()) HourglassRot.give(player, foe, HourglassTuning.ASH_ROT);
        field.powers.second(field.radius, HourglassTuning.ASH_WEAR * LastHourglass.power(player));
    }

    /** Its feet on ash, or a jump above it. */
    static boolean standsOnAsh(ServerLevel sl, LivingEntity one) {
        BlockPos feet = one.blockPosition();
        return isAsh(sl, feet.below()) || isAsh(sl, feet) || !one.onGround() && isAsh(sl, feet.below(2));
    }
}
