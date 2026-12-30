package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Passages.Passage;
import net.lukario.circleofinevitability.combat.OwnerNotes;
import net.lukario.circleofinevitability.combat.Pocket;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Concealed Room: a place of your own that is always the same one (combat/Pocket). It is built again, larger, when its owner has advanced;
 * whatever they have built and stored in it stays. The floor lies at 0, 'half' is half its width, and everything is reckoned from its middle.
 */
final class Rooms {

    static final int STANDS = 200, STRUCK = 200, GUESTS = 8, HALL = 12, GUEST_HIGH = 4, SKY = 40;
    static final double REACH = 6;
    static final GrowthList.Numbers WIDE = GrowthList.from(4, 16, 24, 24, 48, 128), HIGH = GrowthList.from(4, 6, 8, 8, 0, 0);
    private static final String BOOK = "door_rooms", ROOM = "door_room/", BACK = "door_room_back", BUILT = "door_room_built", GUEST = "door_room_guests";
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;

    private static final Map<UUID, Long> HURT = new HashMap<>();

    /** Where a Door to a room was opened lately: Sequence 1 finds it again. */
    private record Lately(ServerLevel level, Vec3 at, UUID owner, long until) {}
    private static final List<Lately> LATELY = new ArrayList<>();

    private static final Passages.Kind DOOR = Passages.kind("door_room").lasts(STANDS).most(owner -> 1).staysWithoutOwner()
            .carries((door, one) -> one == door.owner || one instanceof LivingEntity body && Spells.isFriend(door.owner, body) || !(one instanceof LivingEntity))
            .onPass(Rooms::enters).look(StandingDoors.farLook());

    private Rooms() {}

    static void init() { Suppression.addExemption(player -> player instanceof ServerPlayer one && owner(one.level(), one.position()) instanceof UUID owner && built(one.level().getServer(), owner) <= 2); }

    // ---------- the way in ----------

    static void hurt(LivingEntity one) { HURT.put(one.getUUID(), one.level().getGameTime()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (owner(sl, player.position()) != null) {
            leaves(player);
            return AbilityWheel.Result.FREE;
        }
        if (sl.getGameTime() - HURT.getOrDefault(player.getUUID(), -10000L) < STRUCK) return DoorPathway.refuse(player, "Not now: somebody has just struck you.");
        BlockHitResult wall = Eye.of(player).block(player, REACH);
        if (wall.getType() != HitResult.Type.BLOCK || wall.getDirection().getAxis() == Direction.Axis.Y) return DoorPathway.refuse(player, "Look at a wall. The Door opens in it.");
        Vec3 feet = Vec3.atBottomCenterOf(wall.getBlockPos().relative(wall.getDirection()));
        for (int i = 0; i < 4 && sl.getBlockState(BlockPos.containing(feet).below()).getCollisionShape(sl, BlockPos.containing(feet).below()).isEmpty(); i++) feet = feet.subtract(0, 1, 0);
        Vec3 at = feet.subtract(Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()).scale(.35));
        MinecraftServer server = sl.getServer();
        int sequence = Math.min(4, DoorPathway.sequenceOf(player));
        BlockPos middle = builds(server, player, sequence);
        ServerLevel room = Pocket.level(server);
        Passage door = DOOR.open(player, sl, at, wall.getDirection().toYRot()).leadsTo(room, arrival(middle, sequence));
        DoorsFx.stands(Eyes.all(sl), DoorsFx.standing(sequence, player.getId()), at, door.yaw, STANDS, door.tag);
        LATELY.removeIf(one -> one.until < sl.getGameTime());
        LATELY.add(new Lately(sl, at.add(door.front()), player.getUUID(), sl.getGameTime() + 6000));
        return AbilityWheel.Result.DONE;
    }

    private static void enters(Passage door, Entity who, @Nullable Passage exit) {
        if (!(who instanceof LivingEntity one)) return;
        if (one instanceof ServerPlayer player) remembers(player, door.level, door.at.add(door.front().scale(1.3)), door.yaw);
        welcomes(door.owner.getUUID(), one);
    }

    private static void remembers(ServerPlayer player, ServerLevel sl, Vec3 at, float yaw) {
        CompoundTag back = new CompoundTag();
        back.putString("in", sl.dimension().toString());
        back.putDouble("x", at.x);
        back.putDouble("y", at.y);
        back.putDouble("z", at.z);
        back.putFloat("yaw", yaw);
        Kept.of(player).put(BACK, back);
    }

    /** From Sequence 2 on a friend steps out into a room of their own. */
    private static void welcomes(UUID owner, LivingEntity one) {
        MinecraftServer server = one.level().getServer();
        ServerLevel room = Pocket.level(server);
        BlockPos middle = Pocket.of(server, ROOM + owner);
        DoorsFx.comesOut(Eyes.all(room), one.position());
        if (one.getUUID().equals(owner) || !(one instanceof ServerPlayer guest) || built(server, owner) > 2) return;
        int which = guestRoom(server, owner, guest.getUUID());
        if (which < 0) return;
        Vec3 there = Vec3.atBottomCenterOf(middle.offset(guest(which)).above());
        guest.teleportTo(there.x, there.y, there.z);
        guest.sendOverlayMessage(Component.literal("This room is yours. The Door out stands in the hall."));
    }

    /** Sequence 1 opens the Door of somebody else's room where it stood within the last five minutes. */
    static boolean follows(ServerPlayer player, ServerLevel sl, Eye eye) {
        for (Lately one : LATELY) {
            if (one.level != sl || one.until < sl.getGameTime() || one.owner.equals(player.getUUID()) || one.at.distanceTo(eye.at()) > 64 || eye.angle(one.at.add(0, 1, 0)) > 25) continue;
            int sequence = built(sl.getServer(), one.owner);
            remembers(player, sl, player.position(), player.getYRot());
            if (Teleport.of(player).ignoringTeleportRoots().fallGuard(100).goTo(Pocket.level(sl.getServer()), arrival(Pocket.of(sl.getServer(), ROOM + one.owner), sequence))) return true;
        }
        return false;
    }

    // ---------- the way out ----------

    private static void leaves(ServerPlayer player) {
        CompoundTag back = Kept.of(player).getCompoundOrEmpty(BACK);
        MinecraftServer server = player.level().getServer();
        ServerLevel to = back.isEmpty() ? null : Teleport.levelNamed(server, back.getStringOr("in", ""));
        Vec3 at = new Vec3(back.getDoubleOr("x", 0), back.getDoubleOr("y", 0), back.getDoubleOr("z", 0));
        if (to == null) {
            to = server.overworld();
            at = Vec3.atBottomCenterOf(to.getRespawnData().pos());
        }
        net.lukario.circleofinevitability.combat.SafeSpots.load(to, at);
        Vec3 spot = Teleport.fits(player, to, at) ? at : Teleport.standNear(player, to, at, 8);
        Scenes.through(player, to, spot == null ? at : spot);
        DoorsFx.comesOut(Eyes.all(to), player.position());
    }

    /** Whose room this spot belongs to, or null. */
    static @Nullable UUID owner(net.minecraft.world.level.Level level, Vec3 at) {
        String name = level.isClientSide() ? null : Pocket.at(level, at);
        return name == null || !name.startsWith(ROOM) ? null : UUID.fromString(name.substring(ROOM.length()));
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 5 != 0 || !Pocket.is(sl)) return;
        UUID owner = owner(sl, player.position());
        if (owner == null) return;
        BlockPos middle = Pocket.of(sl.getServer(), ROOM + owner);
        int sequence = built(sl.getServer(), owner), half = WIDE.intAt(sequence) / 2;
        Vec3 out = exit(middle, sequence);
        if (player.position().distanceTo(out) < .9 && !player.isSpectator()) {
            leaves(player);
            return;
        }
        if (player.getY() < middle.getY() - 8 || Math.max(Math.abs(player.getX() - middle.getX()), Math.abs(player.getZ() - middle.getZ())) > half + 24) {
            Vec3 in = arrival(middle, sequence);
            FallGuard.protect(player, 60);
            player.teleportTo(in.x, in.y, in.z);
        }
        if (player.tickCount % 100 != 0) return;
        Eyes only = Eyes.only(player);
        only.at(DoorLook.SHELF.still(DoorsFx.standing(sequence, owner.hashCode()), 0, 104).fade(0, 4).tag("door_room_out"), out, 180);
        if (sequence > 3 || sequence < 2) return;
        for (Direction side : Direction.Plane.HORIZONTAL) ConcealmentFx.window(only, Vec3.atCenterOf(middle.offset(window(side, 0, 2))).subtract(0, 1.1, 0).subtract(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(.6)), side.getOpposite().toYRot(), 104, "door_room_window_" + side.getName());
    }

    /** A window of the room looks out at a Coordinate: use its glass. Another use, another Coordinate. */
    static boolean looksOut(ServerPlayer player, BlockPos pos) {
        ServerLevel sl = player.level();
        if (!sl.getBlockState(pos).is(Blocks.TINTED_GLASS) || !(owner(sl, Vec3.atCenterOf(pos)) instanceof UUID owner) || !keeps(sl, pos)) return false;
        ServerPlayer whose = sl.getServer().getPlayerList().getPlayer(owner);
        List<Coordinates.Coordinate> all = whose == null ? List.of() : Coordinates.all(whose);
        if (all.isEmpty()) {
            player.sendOverlayMessage(Component.literal("Dark. Write down a Coordinate, and it looks out there."));
            return true;
        }
        Coordinates.choose(whose == player ? player : whose, "Look out where?", one -> true, one -> looks(player, one));
        if (whose != player) looks(player, all.getFirst());
        return true;
    }

    private static void looks(ServerPlayer player, Coordinates.Coordinate at) {
        ServerLevel to = at.level(player);
        if (to == null || Elsewhere.isAway(player)) return;
        Elsewhere.look(player, to, at.at()).lasts(400).endsOn(Peephole::moves).go();
        player.sendOverlayMessage(Component.literal(at.name() + ". Moving brings you back."));
    }

    // ---------- what it is made of ----------

    private static CompoundTag kept(MinecraftServer server, UUID owner) { return OwnerNotes.of(server, BOOK, owner); }

    /** The Sequence it was built for last. */
    static int built(MinecraftServer server, UUID owner) { return kept(server, owner).getIntOr(BUILT, 4); }

    private static int guestRoom(MinecraftServer server, UUID owner, UUID guest) {
        CompoundTag room = kept(server, owner), guests = room.getCompoundOrEmpty(GUEST);
        int now = guests.getIntOr(guest.toString(), -1);
        if (now >= 0 || guests.size() >= GUESTS) return now;
        now = guests.size();
        guests.putInt(guest.toString(), now);
        room.put(GUEST, guests);
        OwnerNotes.put(server, BOOK, owner, room);
        return now;
    }

    private static int half(int sequence) { return Math.min(HALL, WIDE.intAt(sequence) / 2); }

    private static Vec3 exit(BlockPos middle, int sequence) { return Vec3.atBottomCenterOf(middle.offset(half(sequence) - 2, 1, half(sequence) - 1)); }

    static Vec3 arrival(BlockPos middle, int sequence) { return Vec3.atBottomCenterOf(middle.offset(half(sequence) - 2, 1, half(sequence) - 4)); }

    /** The middle of a guest's floor: two on each side of the hall. */
    private static BlockPos guest(int which) {
        Direction side = Direction.from2DDataValue(which / 2);
        return BlockPos.ZERO.relative(side, HALL + 5).relative(side.getClockWise(), which % 2 == 0 ? 6 : -6);
    }

    /** Every block that belongs to the room itself, reckoned from its middle. */
    static Map<BlockPos, BlockState> plan(int sequence) {
        Map<BlockPos, BlockState> all = new LinkedHashMap<>();
        int half = WIDE.intAt(sequence) / 2, high = HIGH.intAt(sequence);
        BlockState floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), wall = Blocks.DEEPSLATE_TILES.defaultBlockState(), post = Blocks.POLISHED_BLACKSTONE.defaultBlockState(), night = Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK).defaultBlockState(), star = Blocks.SEA_LANTERN.defaultBlockState();
        if (high > 0) box(all, BlockPos.ZERO, half, high, floor, wall, post, night, star);
        else {
            for (int x = -half - 1; x <= half; x++) for (int z = -half - 1; z <= half; z++) {
                boolean edge = x == -half - 1 || z == -half - 1 || x == half || z == half;
                all.put(new BlockPos(x, 0, z), edge ? wall : Blocks.GRASS_BLOCK.defaultBlockState());
                for (int y = 1; y <= 3; y++) all.put(new BlockPos(x, -y, z), edge ? wall : Blocks.DIRT.defaultBlockState());
                all.put(new BlockPos(x, -4, z), Blocks.BARRIER.defaultBlockState());
                if (edge) for (int y = 1; y <= SKY; y++) all.put(new BlockPos(x, y, z), y <= 2 ? wall : Blocks.BARRIER.defaultBlockState());
            }
        }
        if (sequence <= 2) for (int i = 0; i < GUESTS; i++) guestRoom(all, i, floor, wall, post, night, star, sequence == 2);
        if (sequence == 3 || sequence == 2) for (Direction side : Direction.Plane.HORIZONTAL) for (int across = -1; across <= 1; across++) for (int y = 1; y <= 3; y++)
            all.put(window(side, across, y), Blocks.TINTED_GLASS.defaultBlockState());
        return all;
    }

    /** The walls stand outside of -half .. half - 1. */
    private static BlockPos window(Direction side, int across, int y) {
        int out = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? HALL : HALL + 1;
        return BlockPos.ZERO.relative(side, out).relative(side.getClockWise(), across).above(y);
    }

    private static void box(Map<BlockPos, BlockState> all, BlockPos middle, int half, int high, BlockState floor, BlockState wall, BlockState post, BlockState night, BlockState star) {
        for (int x = -half - 1; x <= half; x++) for (int z = -half - 1; z <= half; z++) {
            boolean edge = x == -half - 1 || z == -half - 1 || x == half || z == half;
            all.put(middle.offset(x, 0, z), floor);
            all.put(middle.offset(x, high + 1, z), !edge && Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1 ? star : night);
            if (edge) for (int y = 1; y <= high; y++) all.put(middle.offset(x, y, z), Math.floorMod(x + z, 6) == 0 ? post : wall);
        }
    }

    private static void guestRoom(Map<BlockPos, BlockState> all, int which, BlockState floor, BlockState wall, BlockState post, BlockState night, BlockState star, boolean atHall) {
        BlockPos middle = guest(which);
        Direction side = Direction.from2DDataValue(which / 2);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4;
            all.put(middle.offset(x, 0, z), floor);
            all.put(middle.offset(x, GUEST_HIGH + 1, z), x == 0 && z == 0 ? star : night);
            if (edge) for (int y = 1; y <= GUEST_HIGH; y++) all.put(middle.offset(x, y, z), Math.abs(x) == Math.abs(z) ? post : wall);
        }
        // the hall's own wall is one block nearer on two sides: the way through is cut twice
        BlockPos way = middle.relative(side, -4);
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, side);
        all.put(way.above(1), door);
        all.put(way.above(2), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        if (atHall) for (int back = 1; back <= 1; back++) for (int y = 1; y <= 2; y++) if (all.containsKey(way.relative(side, -back).above(y))) all.put(way.relative(side, -back).above(y), Blocks.AIR.defaultBlockState());
        all.put(middle.above(GUEST_HIGH), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Builds it, or builds it larger. What they have put into it is left alone. */
    static BlockPos builds(MinecraftServer server, ServerPlayer owner, int sequence) {
        BlockPos middle = Pocket.of(server, ROOM + owner.getUUID());
        CompoundTag room = kept(server, owner.getUUID());
        int before = room.contains(BUILT) ? room.getIntOr(BUILT, 4) : 9;
        if (before <= sequence) return middle;
        ServerLevel sl = Pocket.level(server);
        Map<BlockPos, BlockState> plan = plan(sequence), old = before > 4 ? Map.of() : plan(before);
        old.forEach((off, state) -> {
            BlockState now = plan.get(off);
            boolean under = off.getY() == 0;                                                // the floor they know stays the floor
            if (now != null && (now == state || under) || sl.getBlockState(middle.offset(off)).getBlock() != state.getBlock()) return;
            sl.setBlock(middle.offset(off), Blocks.AIR.defaultBlockState(), QUIETLY);
        });
        plan.forEach((off, state) -> {
            BlockPos pos = middle.offset(off);
            BlockState now = sl.getBlockState(pos);
            if (now.isAir() || off.getY() != 0 && old.containsKey(off) && now.getBlock() == old.get(off).getBlock()) sl.setBlock(pos, state, QUIETLY);
        });
        room.putInt(BUILT, sequence);
        OwnerNotes.put(server, BOOK, owner.getUUID(), room);
        return middle;
    }

    /** What it is built of cannot be broken, but for the ground of the open ones. */
    static boolean keeps(ServerLevel sl, BlockPos pos) {
        if (!Pocket.is(sl) || !(owner(sl, Vec3.atCenterOf(pos)) instanceof UUID owner)) return false;
        BlockState state = sl.getBlockState(pos), planned = PLANS.computeIfAbsent(built(sl.getServer(), owner), Rooms::plan).get(pos.subtract(Pocket.of(sl.getServer(), ROOM + owner)));
        return planned != null && !planned.isAir() && !planned.is(Blocks.GRASS_BLOCK) && !planned.is(Blocks.DIRT) && planned.getBlock() == state.getBlock();
    }

    private static final Map<Integer, Map<BlockPos, BlockState>> PLANS = new HashMap<>();

    // ---------- Another World (Sequence 0) ----------

    static boolean has(ServerPlayer player) { return kept(player.level().getServer(), player.getUUID()).contains(BUILT); }

    /** The room stands around you for as long as your kingdom does. */
    static void comesOut(ServerPlayer player, ServerLevel sl, Vec3 centre, double radius, int ticks) {
        BlockPos middle = Pocket.of(sl.getServer(), ROOM + player.getUUID());
        BorrowedBlocks.lend(player, sl, centre, radius, Pocket.level(sl.getServer()), Vec3.atBottomCenterOf(middle.above()), ticks);
    }

    static void forget(UUID who) { HURT.remove(who); }

    static void stops() {
        HURT.clear();
        LATELY.clear();
    }
}
