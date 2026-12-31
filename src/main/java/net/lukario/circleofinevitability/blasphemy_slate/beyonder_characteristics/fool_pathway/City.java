package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "There were a city here": nine plots, thirteen blocks apart, with streets between them. A well in the middle, a clock tower, and houses. Where somebody has built
 * something already, or where the ground is too steep, nothing rises. One more building: a method that fills 'into', and a line in plan(...).
 */
final class City {

    static final int APART = 13, HOUSE = 3, STREET = 20, STAYS = 12000, EACH = 9, LEAST = 3;
    private static final Direction[] SIDES = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};

    /** One place for a building: the middle of it on the ground. */
    record Plot(BlockPos at, Direction door) {}

    private City() {}

    // ---------- where ----------

    /** The ground near this height, or null: a cliff, water, somebody's roof. */
    private static @Nullable BlockPos ground(ServerLevel sl, int x, int y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y + 6, z);
        for (int down = 0; down <= 14; down++, pos.move(Direction.DOWN)) {
            BlockState state = sl.getBlockState(pos), above = sl.getBlockState(pos.above());
            if (natural(state) && !grows(state) && !state.getCollisionShape(sl, pos).isEmpty() && (above.isAir() || above.canBeReplaced() && above.getFluidState().isEmpty() || grows(above))) return pos.immutable();
        }
        return null;
    }

    private static boolean grows(BlockState state) { return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.getBlock() instanceof net.minecraft.world.level.block.SaplingBlock; }

    /** Nobody has put it there. */
    static boolean natural(BlockState state) {
        return state.isAir() || state.canBeReplaced() || grows(state) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.SNOW)
                || state.is(BlockTags.GRASS_BLOCKS) || state.is(Blocks.GRAVEL) || state.is(Blocks.END_STONE) || state.is(Blocks.SANDSTONE) || state.is(Blocks.CLAY) || state.is(Blocks.BEDROCK);
    }

    private static @Nullable Plot plot(ServerPlayer you, ServerLevel sl, Vec3 at, int x, int z, int half, int high) {
        BlockPos middle = ground(sl, (int) Math.floor(at.x) + x * APART, (int) Math.floor(at.y), (int) Math.floor(at.z) + z * APART);
        if (middle == null) return null;
        for (int dx = -half; dx <= half; dx++) for (int dz = -half; dz <= half; dz++) for (int dy = -1; dy <= high; dy++) {
            BlockPos pos = middle.offset(dx, dy, dz);
            BlockState state = sl.getBlockState(pos);
            if (sl.isOutsideBuildHeight(pos) || !natural(state) || state.hasBlockEntity() || !sl.mayInteract(you, pos) || dy > 3 && !state.isAir() && !state.canBeReplaced() && !grows(state)) return null;
        }
        // its door looks at the street beside the well
        Direction door = z != 0 ? z < 0 ? Direction.SOUTH : Direction.NORTH : x < 0 ? Direction.EAST : Direction.WEST;
        return new Plot(middle, door);
    }

    private static List<Plot> houses(ServerPlayer you, ServerLevel sl, Vec3 at) {
        List<Plot> all = new ArrayList<>();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if ((x != 0 || z != 0) && plot(you, sl, at, x, z, HOUSE, 7) instanceof Plot plot) all.add(plot);
        return all;
    }

    /** Why there can be none here, or null. */
    static @Nullable String why(ServerPlayer you, ServerLevel sl, Vec3 at) {
        if (!BlockAging.mayAge(you, sl)) return "Nothing can be built here";
        return houses(you, sl, at).size() < LEAST ? "There is no room for a city here. It wants open ground" : null;
    }

    // ---------- what ----------

    static void rises(ServerPlayer you, ServerLevel sl, Vec3 at, boolean limited) {
        List<Plot> plots = houses(you, sl, at);
        if (limited) while (plots.size() > Math.max(LEAST, 4)) plots.removeLast();
        Map<BlockPos, BlockState> whole = new HashMap<>();
        Map<BlockPos, BlockState> streets = new LinkedHashMap<>();
        streets(you, sl, at, streets);
        Plot middle = plot(you, sl, at, 0, 0, 2, 5);
        if (middle != null) well(middle.at, streets);
        whole.putAll(streets);
        boolean stays = Config.foolCityStays;
        for (int i = 0; i < plots.size(); i++) {
            Plot plot = plots.get(i);
            Map<BlockPos, BlockState> into = new LinkedHashMap<>();
            if (i == 0 && !limited) tower(plot, into);
            else house(plot, into, i);
            whole.putAll(into);
            int late = i * EACH;
            Later.run(sl, late + 1, () -> MysteriesFx.houseRises(Eyes.all(sl), Vec3.atBottomCenterOf(plot.at.above()), plot.door.toYRot(), 1));
            if (stays) Later.run(sl, late + 1 + MysteriesFx.CITY_STANDS, () -> puts(you, sl, into));
        }
        if (stays) Later.run(sl, 10, () -> puts(you, sl, streets));
        else Later.run(sl, MysteriesFx.CITY_STANDS, () -> BorrowedBlocks.turn(you, sl, at, STREET + 12, STAYS, (pos, was) -> whole.get(pos)));
    }

    private static void puts(ServerPlayer you, ServerLevel sl, Map<BlockPos, BlockState> blocks) {
        blocks.forEach((pos, state) -> {
            BlockState was = sl.getBlockState(pos);
            if (natural(was) && !was.hasBlockEntity() && was.getDestroySpeed(sl, pos) >= 0 && sl.mayInteract(you, pos)) sl.setBlock(pos, state, 2 | 16);
        });
        for (net.minecraft.world.entity.LivingEntity one : sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, you.getBoundingBox().inflate(STREET + 8), net.minecraft.world.entity.LivingEntity::isAlive)) {
            double up = 0;
            while (up < 10 && !sl.noCollision(one, one.getBoundingBox().move(0, up, 0))) up += 1;
            if (up > 0 && up < 10) one.teleportTo(one.getX(), one.getY() + up, one.getZ());                  // nobody stands in a wall
        }
    }

    /** Two streets each way, three wide, and a lamp at every corner. */
    private static void streets(ServerPlayer you, ServerLevel sl, Vec3 at, Map<BlockPos, BlockState> into) {
        int x = (int) Math.floor(at.x), y = (int) Math.floor(at.y), z = (int) Math.floor(at.z);
        for (int dx = -STREET; dx <= STREET; dx++) for (int dz = -STREET; dz <= STREET; dz++) {
            boolean along = Math.abs(Math.abs(dx) - 6) <= 1, across = Math.abs(Math.abs(dz) - 6) <= 1;
            if (!along && !across) continue;
            BlockPos pos = ground(sl, x + dx, y, z + dz);
            if (pos == null || !sl.mayInteract(you, pos)) continue;
            into.put(pos, (Math.floorMod(dx * 7 + dz * 13, 5) < 2 ? Blocks.STONE_BRICKS : Math.floorMod(dx * 3 + dz * 5, 7) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState());
            for (int up = 1; up <= 3; up++) if (!sl.getBlockState(pos.above(up)).isAir()) into.put(pos.above(up), Blocks.AIR.defaultBlockState());
            boolean lamp = Math.abs(dx) == 5 && (Math.abs(dz) == 5 || Math.abs(dz) == 18) || Math.abs(dz) == 5 && Math.abs(dx) == 18;
            if (!lamp) continue;
            into.put(pos.above(), Blocks.COBBLESTONE_WALL.defaultBlockState());
            into.put(pos.above(2), Blocks.SPRUCE_FENCE.defaultBlockState());
            into.put(pos.above(3), Blocks.LANTERN.defaultBlockState());
        }
    }

    private static void well(BlockPos at, Map<BlockPos, BlockState> into) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean rim = Math.max(Math.abs(dx), Math.abs(dz)) == 2, corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
            BlockPos pos = at.offset(dx, 0, dz);
            into.put(pos.below(), Blocks.STONE_BRICKS.defaultBlockState());
            into.put(pos, rim ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
            into.put(pos.above(), rim ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.AIR.defaultBlockState());
            for (int up = 2; up <= 3; up++) into.put(pos.above(up), corner ? Blocks.SPRUCE_FENCE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            into.put(pos.above(4), Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        into.put(at.above(3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        into.put(at.above(4), Blocks.SPRUCE_PLANKS.defaultBlockState());
    }

    /** Seven by seven, one room: a bed, a table, a lamp. */
    private static void house(Plot plot, Map<BlockPos, BlockState> into, int kind) {
        BlockState wall = (kind % 3 == 0 ? Blocks.DYED_TERRACOTTA.white() : kind % 3 == 1 ? Blocks.OAK_PLANKS : Blocks.BRICKS).defaultBlockState(), post = Blocks.DARK_OAK_LOG.defaultBlockState(), roof = (kind % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.DEEPSLATE_TILES).defaultBlockState();
        for (int dx = -HOUSE; dx <= HOUSE; dx++) for (int dz = -HOUSE; dz <= HOUSE; dz++) {
            boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == HOUSE, corner = Math.abs(dx) == HOUSE && Math.abs(dz) == HOUSE;
            BlockPos pos = plot.at.offset(dx, 0, dz);
            into.put(pos.below(), Blocks.COBBLESTONE.defaultBlockState());
            into.put(pos, edge ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            for (int up = 1; up <= 3; up++) into.put(pos.above(up), corner ? post : edge ? up == 2 && (dx == 0 || dz == 0 || Math.abs(dx) == 2 && Math.abs(dz) == 3) ? Blocks.GLASS.defaultBlockState() : wall : Blocks.AIR.defaultBlockState());
            for (int up = 0; up <= 3; up++) into.put(pos.above(4 + up), Math.max(Math.abs(dx), Math.abs(dz)) == HOUSE - up || up == 0 && edge ? roof : Blocks.AIR.defaultBlockState());
        }
        BlockPos door = plot.at.relative(plot.door, HOUSE).above();
        // the door shuts the way it looks from inside
        BlockState leaf = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, plot.door.getOpposite());
        into.put(door, leaf);
        into.put(door.above(), leaf.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        into.put(plot.at.above(6), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        Direction back = plot.door.getOpposite(), side = plot.door.getClockWise();
        BlockPos foot = plot.at.above().relative(side, 2).relative(back);
        BlockState bed = Blocks.BED.gray().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, back);
        into.put(foot, bed.setValue(BedBlock.PART, BedPart.FOOT));
        into.put(foot.relative(back), bed.setValue(BedBlock.PART, BedPart.HEAD));
        into.put(plot.at.above().relative(side, -2).relative(back, 2), (kind % 2 == 0 ? Blocks.CRAFTING_TABLE : Blocks.BOOKSHELF).defaultBlockState());
    }

    /** Five by five and fifteen high, a clock on every side. */
    private static void tower(Plot plot, Map<BlockPos, BlockState> into) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == 2, corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
            BlockPos pos = plot.at.offset(dx, 0, dz);
            for (int up = -1; up <= 13; up++) {
                boolean clock = edge && !corner && up >= 9 && up <= 11;
                BlockState is = up <= 0 ? Blocks.STONE_BRICKS.defaultBlockState() : corner ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                        : clock ? (up == 10 && (dx == 0 || dz == 0) ? Blocks.POLISHED_BLACKSTONE : Blocks.SMOOTH_QUARTZ).defaultBlockState()
                        : edge ? (up == 5 && (dx == 0 || dz == 0) ? Blocks.GLASS : Blocks.STONE_BRICKS).defaultBlockState() : up == 13 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                into.put(pos.above(up), is);
            }
            for (int up = 0; up <= 2; up++) if (Math.max(Math.abs(dx), Math.abs(dz)) <= 2 - up) into.put(pos.above(14 + up), Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
        BlockPos door = plot.at.relative(plot.door, 2).above();
        into.put(door, Blocks.AIR.defaultBlockState());
        into.put(door.above(), Blocks.AIR.defaultBlockState());
        BlockPos rung = plot.at.relative(plot.door.getOpposite());
        for (int up = 1; up <= 12; up++) into.put(rung.above(up), Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, plot.door));
        into.put(plot.at.above(12), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ---------- whose ----------

    /** It has twisted: somebody lives here, and they did not invite you. */
    static void belongs(ServerPlayer you, ServerLevel sl, Vec3 at) {
        List<EntityType<? extends Mob>> all = List.of(EntityTypes.PILLAGER, EntityTypes.PILLAGER, EntityTypes.PILLAGER, EntityTypes.VINDICATOR, EntityTypes.VINDICATOR);
        for (int i = 0; i < all.size(); i++) {
            Direction side = SIDES[i % 4];
            BlockPos pos = ground(sl, (int) Math.floor(at.x) + side.getStepX() * 6 + i, (int) Math.floor(at.y), (int) Math.floor(at.z) + side.getStepZ() * 6);
            Mob one = pos == null ? null : all.get(i).create(sl, EntitySpawnReason.EVENT);
            if (one == null) continue;
            one.snapTo(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, side.toYRot(), 0);
            one.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(one.getType() == EntityTypes.PILLAGER ? Items.CROSSBOW : Items.IRON_AXE));
            one.setPersistenceRequired();
            one.setCustomName(Component.literal("Citizen"));
            sl.addFreshEntity(one);
        }
    }
}
