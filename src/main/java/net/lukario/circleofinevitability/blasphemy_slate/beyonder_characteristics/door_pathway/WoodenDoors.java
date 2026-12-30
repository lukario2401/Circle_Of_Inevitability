package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Anchors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Wooden Doors: real doors that lead to a Coordinate, kept with the world until somebody breaks them. */
final class WoodenDoors {

    static final GrowthList.Numbers MOST = GrowthList.from(2, 3, 6, 12);
    static final float HEALTH = 6;
    static final int SHOWS = 100;

    record Made(UUID owner, String world, BlockPos pos, Coordinates.Coordinate to, @Nullable UUID friend, @Nullable Coordinates.Coordinate enemies) {}

    /** Who has just stepped out of one: not in again at once. */
    private static final Map<UUID, Long> PASSED = new HashMap<>();

    private WoodenDoors() {}

    static final class Kept extends SavedData {
        static final SavedDataType<Kept> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "door_wooden_doors"),
                Kept::new, CompoundTag.CODEC.xmap(Kept::read, Kept::write), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        final List<Made> all = new ArrayList<>();

        static Kept of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

        CompoundTag write() {
            ListTag list = new ListTag();
            for (Made one : all) {
                CompoundTag tag = new CompoundTag();
                tag.putString("owner", one.owner.toString());
                tag.putString("world", one.world);
                tag.putLong("pos", one.pos.asLong());
                tag.put("to", Coordinates.write(one.to));
                if (one.friend != null) tag.putString("friend", one.friend.toString());
                if (one.enemies != null) tag.put("enemies", Coordinates.write(one.enemies));
                list.add(tag);
            }
            CompoundTag tag = new CompoundTag();
            tag.put("doors", list);
            return tag;
        }

        static Kept read(CompoundTag from) {
            Kept kept = new Kept();
            for (var entry : from.getListOrEmpty("doors")) if (entry instanceof CompoundTag tag) {
                String friend = tag.getStringOr("friend", "");
                kept.all.add(new Made(UUID.fromString(tag.getStringOr("owner", new UUID(0, 0).toString())), tag.getStringOr("world", ""), BlockPos.of(tag.getLongOr("pos", 0)),
                        Coordinates.read(tag.getCompoundOrEmpty("to")), friend.isEmpty() ? null : UUID.fromString(friend), tag.contains("enemies") ? Coordinates.read(tag.getCompoundOrEmpty("enemies")) : null));
            }
            return kept;
        }
    }

    /** The list of where it can lead comes first; it is set down and paid for when the place is chosen. */
    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        BlockPos pos = BlockPos.containing(Spells.aimGround(player, sl, 5));
        if (!sl.getBlockState(pos).canBeReplaced() || !sl.getBlockState(pos.above()).canBeReplaced() || !sl.getBlockState(pos.below()).isFaceSturdy(sl, pos.below(), Direction.UP))
            return DoorPathway.refuse(player, "A door does not stand here.");
        if (player.getHealth() <= HEALTH) return DoorPathway.refuse(player, "You have not enough of yourself left for a door.");
        List<Coordinates.Coordinate> places = Coordinates.all(player).stream().filter(one -> sequence <= 1 || one.isIn(sl)).toList();
        List<ServerPlayer> friends = sequence > 1 ? List.of() : player.level().getServer().getPlayerList().getPlayers().stream().filter(one -> one != player && Spells.isFriend(player, one)).toList();
        if (places.isEmpty() && friends.isEmpty()) return DoorPathway.refuse(player, "It needs a Coordinate to lead to" + (sequence > 1 ? " in this world" : "") + ". The Crystal Ball's \"Where was I?\" can write one down.");
        var list = net.lukario.circleofinevitability.menu.AbilityList.create("door_wooden").title("Where does it lead?");
        for (var one : places) list.row(DoorPathway.icon("coordinate"), one.name(), one.where());
        for (ServerPlayer one : friends) list.row(DoorPathway.icon("wooden_door"), "To " + one.getScoreboardName(), "wherever they are");
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            int k = picks.getFirst();
            UUID friend = k < places.size() ? null : friends.get(k - places.size()).getUUID();
            Coordinates.Coordinate to = friend == null ? places.get(k) : new Coordinates.Coordinate(friends.get(k - places.size()).getScoreboardName(), Anchors.dimensionOf(sl), you.position(), 0);
            if (sequence == 0 && Coordinates.choose(you, "And where does it lead your enemies?", one -> true, foes -> makes(you, sl, pos, to, friend, foes))) return;
            makes(you, sl, pos, to, friend, null);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    static boolean makes(ServerPlayer player, ServerLevel sl, BlockPos pos, Coordinates.Coordinate to, @Nullable UUID friend, @Nullable Coordinates.Coordinate enemies) {
        AbilityWheel.Entry entry = DoorPathway.entry("wooden_door");
        if (entry == null || player.level() != sl || !sl.getBlockState(pos).canBeReplaced() || !Spells.paySpirituality(player, entry.costFor(player, 1))) return false;
        player.setHealth(Math.max(1, player.getHealth() - HEALTH));
        Direction way = player.getDirection();
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, way);
        sl.setBlock(pos, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
        sl.setBlock(pos.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        Kept kept = Kept.of(sl.getServer());
        List<Made> mine = kept.all.stream().filter(one -> one.owner.equals(player.getUUID())).toList();
        for (int i = 0; i <= mine.size() - MOST.intAt(DoorPathway.sequenceOf(player)); i++) kept.all.remove(mine.get(i));
        kept.all.add(new Made(player.getUUID(), Anchors.dimensionOf(sl), pos.immutable(), to, friend, enemies));
        kept.setDirty();
        DoorsFx.woodenDoorMade(Eyes.all(sl), Vec3.atBottomCenterOf(pos), way.getOpposite().toYRot(), SHOWS, tag(pos));
        return true;
    }

    private static String tag(BlockPos pos) { return "door_wooden_" + pos.asLong(); }

    static @Nullable Made at(ServerLevel sl, BlockPos pos) {
        Kept kept = Kept.of(sl.getServer());
        if (kept.all.isEmpty()) return null;
        String world = Anchors.dimensionOf(sl);
        for (Made one : kept.all) if ((one.pos.equals(pos) || one.pos.above().equals(pos)) && one.world.equals(world)) return one;
        return null;
    }

    /** Somebody breaks it. False: nobody can. */
    static boolean breaks(ServerLevel sl, BlockPos pos, @Nullable Entity by) {
        Made one = at(sl, pos);
        if (one == null) return true;
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(one.owner);
        if (owner != null && owner != by && DoorPathway.isDoor(owner, 0)) return false;
        Kept kept = Kept.of(sl.getServer());
        kept.all.remove(one);
        kept.setDirty();
        Eyes.all(sl).clear(Vec3.atBottomCenterOf(one.pos), tag(one.pos));
        return true;
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 4 != 0) return;
        Kept kept = Kept.of(server);
        long now = server.getTickCount();
        PASSED.values().removeIf(until -> until <= now);
        for (Made one : List.copyOf(kept.all)) {
            ServerLevel sl = Teleport.levelNamed(server, one.world);
            if (sl == null || !sl.isLoaded(one.pos)) continue;
            BlockState state = sl.getBlockState(one.pos);
            if (!(state.getBlock() instanceof DoorBlock)) {
                breaks(sl, one.pos, null);
                continue;
            }
            Vec3 at = Vec3.atBottomCenterOf(one.pos);
            float yaw = state.getValue(DoorBlock.FACING).getOpposite().toYRot();
            if (now % 80 == 0) DoorsFx.woodenDoor(Eyes.all(sl), at, yaw, SHOWS, tag(one.pos));
            if (!state.getValue(DoorBlock.OPEN)) continue;
            if (now % 20 == 0) DoorsFx.woodenDoorOpens(Eyes.all(sl), at, yaw, SHOWS, tag(one.pos));
            for (LivingEntity who : sl.getEntitiesOfClass(LivingEntity.class, new AABB(one.pos).expandTowards(0, 1, 0).deflate(.1), LivingEntity::isAlive))
                if (!PASSED.containsKey(who.getUUID()) && !who.isPassenger()) leads(server, one, who);
        }
    }

    private static void leads(MinecraftServer server, Made door, LivingEntity who) {
        ServerPlayer owner = server.getPlayerList().getPlayer(door.owner), friend = door.friend == null ? null : server.getPlayerList().getPlayer(door.friend);
        PASSED.put(who.getUUID(), (long) server.getTickCount() + 60);
        if (owner != null && DoorPermissions.SPACE.holds(owner)) DoorLocks.moves(who, () -> leads(server, door, who, owner, friend));       // it is their own door: nobody is held back by them
        else leads(server, door, who, owner, friend);
    }

    private static void leads(MinecraftServer server, Made door, LivingEntity who, @Nullable ServerPlayer owner, @Nullable ServerPlayer friend) {
        Coordinates.Coordinate to = door.enemies != null && owner != null && Spells.isEnemy(owner, who) ? door.enemies : door.to;
        if (to == door.to && door.friend != null) {
            if (friend == null) {
                Spells.tell(who, Component.literal("There is nobody at the other end."));
                return;
            }
            Portals.goes(who, friend.level(), friend.position());
            return;
        }
        ServerLevel there = Teleport.levelNamed(server, to.dimension());
        if (there != null) Portals.goes(who, there, to.at());
    }
}
