package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Open and Shut: what is closed opens, and an open door closes for good. The room behind a door that was shut this way is sealed for a
 * minute, for everyone but the one who shut it: nobody goes in or out, nobody teleports, nothing of it breaks, and nobody outside hears it.
 * From Sequence 4 a wall in thin air will do, and at Sequence 1 (sneaking) 32 blocks around are cut off from the world.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class Doors {

    static final double REACH = 16, WORLD = 32;
    static final int WIDEST = 16, SEALED = 1200, OPEN = 100, MOST_TILES = 24;
    private static final String WALL = "black_emperor_door", APART = "black_emperor_closed_world";

    /** A sealed room. */
    static final class Room {
        final LivingEntity owner;
        final ServerLevel sl;
        final BlockPos door;
        final Set<BlockPos> air, shell;
        final Vec3 before;
        final long until;
        /** Until when it stands open. */
        long openUntil;
        private final AABB bounds;
        private final Set<UUID> inside = new HashSet<>();
        private final Map<UUID, Vec3> last = new HashMap<>();

        Room(LivingEntity owner, ServerLevel sl, BlockPos door, Set<BlockPos> air, Set<BlockPos> shell, Vec3 before) {
            this.owner = owner;
            this.sl = sl;
            this.door = door;
            this.air = air;
            this.shell = shell;
            this.before = before;
            this.until = sl.getGameTime() + SEALED;
            AABB box = new AABB(door);
            for (BlockPos pos : air) box = box.minmax(new AABB(pos));
            this.bounds = box.inflate(2);
            takeStock();
        }

        private void takeStock() {
            inside.clear();
            last.clear();
            for (LivingEntity one : around()) {
                if (covers(one)) inside.add(one.getUUID());
                last.put(one.getUUID(), one.position());
            }
        }

        boolean covers(Vec3 at) { return air.contains(BlockPos.containing(at)); }

        boolean covers(LivingEntity one) { return covers(one.position().add(0, .3, 0)) || covers(one.getBoundingBox().getCenter()); }

        boolean isShut() { return sl.getGameTime() >= openUntil; }

        private List<LivingEntity> around() {
            return sl.getEntitiesOfClass(LivingEntity.class, bounds, one -> one.isAlive() && one != owner && !one.isSpectator());
        }

        private void tick() {
            if (!isShut()) {
                takeStock();
                return;
            }
            for (LivingEntity one : around()) {
                boolean in = covers(one), was = inside.contains(one.getUUID());
                if (in && !was && one.tickCount < 20) inside.add(one.getUUID());      // it was made in there
                else if (in == was) last.put(one.getUUID(), one.position());
                else if (!was) back(one, last.getOrDefault(one.getUUID(), before));
            }
            for (UUID id : List.copyOf(inside)) {
                if (!(sl.getEntity(id) instanceof LivingEntity one) || !one.isAlive()) inside.remove(id);
                else if (!covers(one) && one.position().distanceToSqr(last.getOrDefault(id, one.position())) > .01) back(one, last.get(id));
            }
        }

        private void back(LivingEntity one, Vec3 to) {
            one.teleportTo(to.x, to.y, to.z);
            one.setDeltaMovement(Vec3.ZERO);
            one.hurtMarked = true;
            if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("The door is closed."));
        }

        private void show() {
            Vec3 at = Vec3.atBottomCenterOf(door);
            Vec3 out = before.subtract(at).multiply(1, 0, 1).normalize();         // on the outside, where whoever wants in can see it
            BlackEmperorFx.at(sl, BlackEmperorFx.still("closed_door", 4, 42), at.add(out.scale(.56)), out.lengthSqr() < .1 ? yawOf(sl.getBlockState(door)) : Spells.yawOf(out));
            int step = Math.max(1, shell.size() / MOST_TILES), k = 0;
            for (BlockPos wall : shell) {
                if (k++ % step != 0) continue;
                for (Direction side : Direction.Plane.HORIZONTAL) if (air.contains(wall.relative(side))) {
                    Vec3 face = Vec3.atCenterOf(wall).add(new Vec3(side.getStepX(), 0, side.getStepZ()).scale(.53)).add(0, -.5, 0);
                    ParticleShapes.model(sl, BlackEmperorModels.of("sealed_tile").glow().lifetime(42).fade(3, 3), face, side.toYRot(), 0f, 0f);
                    break;
                }
            }
        }
    }

    static final List<Room> ROOMS = new ArrayList<>();

    private Doors() {}

    static void init() {
        Teleport.addStop(one -> {
            for (Room room : ROOMS) if (room.sl == one.level() && one != room.owner && room.isShut() && room.covers(one)) return true;
            return false;
        });
    }

    // ---------- the ability ----------

    static AbilityWheel.Result openAndShut(ServerPlayer player, ServerLevel sl) {
        if (player.isShiftKeyDown() && BlackEmperorPathway.isBlackEmperor(player, 1)) {
            Seclusion.at(player.position(), WORLD).lasts(SEALED).open(player, sl, APART);
            BlackEmperorFx.at(sl, BlackEmperorFx.run("closed_door", 30), player.position().add(Spells.flatLook(player).scale(2)), player.getYRot() + 180);
            BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.DOOR, 1.2f, 1f);
            return AbilityWheel.Result.DONE;
        }
        BlockPos door = aimedDoor(player, sl);
        if (door != null) return sl.getBlockState(door).getValue(BlockStateProperties.OPEN) ? shut(player, sl, door) : open(player, sl, door);
        if (opensPowers(player, sl)) return AbilityWheel.Result.DONE;
        if (!BlackEmperorPathway.isBlackEmperor(player, 4)) return BlackEmperorPathway.refuse(player, "There is no door here, and nothing that is closed.");
        Vec3 at = Spells.aimGround(player, sl, REACH);
        float yaw = player.getYRot() + 180;
        Wall.at(at, player.getYRot(), 7, 4).lasts(SEALED).stopsProjectiles().raise(player, sl, WALL);
        long raised = WALLS.merge(player.getUUID(), 1L, Long::sum);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("door_wall", 14), at, yaw);
        Later.repeat(sl, 40, SEALED, tick -> {
            if (!Wall.isRaised(player, WALL) || WALLS.getOrDefault(player.getUUID(), 0L) != raised) return false;
            if (!Wall.isWeakened(player, WALL)) BlackEmperorFx.at(sl, BlackEmperorFx.still("door_wall", 2, 43), at, yaw);
            return true;
        });
        Later.run(sl, 11, () -> BlackEmperorFx.at(sl, BlackEmperorFx.still("door_wall", 2, 32), at, yaw));
        BlackEmperorSounds.play(sl, at, BlackEmperorSounds.DOOR, 1.2f, 1f);
        return AbilityWheel.Result.DONE;
    }

    /** Which of their walls is the last one somebody raised. */
    private static final Map<UUID, Long> WALLS = new HashMap<>();

    static boolean isDoor(BlockState state) {
        return state.hasProperty(BlockStateProperties.OPEN) && (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES));
    }

    /** The first door on the line of sight; of a tall one its lower half. An open one is met where its frame stands. */
    private static @Nullable BlockPos aimedDoor(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition(), way = player.getLookAngle();
        for (double far = 0; far <= REACH; far += .2) {
            BlockPos pos = BlockPos.containing(eye.add(way.scale(far)));
            BlockState state = sl.getBlockState(pos);
            if (isDoor(state)) return state.hasProperty(DoorBlock.HALF) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            if (state.isSolidRender()) return null;
        }
        return null;
    }

    private static float yawOf(BlockState state) {
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : 0;
    }

    private static void turn(ServerLevel sl, BlockPos door, boolean open) {
        BlockState state = sl.getBlockState(door);
        if (isDoor(state)) sl.setBlock(door, state.setValue(BlockStateProperties.OPEN, open), 3);
    }

    // ---------- open ----------

    static AbilityWheel.Result open(ServerPlayer player, ServerLevel sl, BlockPos door) {
        for (Room room : ROOMS) if (room.sl == sl && (room.door.equals(door) || room.shell.contains(door))) room.openUntil = sl.getGameTime() + OPEN;
        turn(sl, door, true);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("opened", 18), Vec3.atBottomCenterOf(door), player.getYRot() + 180);
        Spells.sound(sl, Vec3.atCenterOf(door), SoundEvents.IRON_DOOR_OPEN, 1f, .8f);
        Later.run(sl, OPEN, () -> {
            boolean stays = ROOMS.stream().anyMatch(room -> room.sl == sl && room.door.equals(door) && room.isShut());
            if (!stays && sl.isLoaded(door)) turn(sl, door, false);
        });
        return AbilityWheel.Result.DONE;
    }

    /** Whatever somebody else keeps closed by power: on the line of sight, or around you. */
    private static boolean opensPowers(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(REACH)), at = null;
        for (Wall.Raised one : Wall.crossedBy(sl, eye, end)) if (one.owner() != player) {
            Wall.weaken(one.owner(), one.name(), OPEN);
            at = eye.add(player.getLookAngle().scale(2));
        }
        Set<Dome.Raised> domes = new HashSet<>(Dome.crossedBy(sl, eye, end));
        domes.addAll(Dome.raisedAt(sl, player.position()));
        for (Dome.Raised one : domes) if (one.owner() != player) {
            Dome.weaken(one.owner(), one.name(), OPEN);
            at = eye.add(player.getLookAngle().scale(2));
        }
        if (Enclosure.closeNear(sl, player.position(), REACH, owner -> Spells.isEnemy(player, owner)) > 0) at = eye.add(player.getLookAngle().scale(2));
        if (at == null) return false;
        BlackEmperorFx.at(sl, BlackEmperorFx.run("opened", 18), at.add(0, -1.5, 0), player.getYRot() + 180);
        Spells.sound(sl, at, SoundEvents.IRON_DOOR_OPEN, 1f, .8f);
        return true;
    }

    // ---------- shut ----------

    static AbilityWheel.Result shut(ServerPlayer player, ServerLevel sl, BlockPos door) {
        turn(sl, door, false);
        Room room = roomAt(player, sl, door);
        if (room == null) {
            turn(sl, door, true);
            return BlackEmperorPathway.refuse(player, "There is no room behind this door, or it is wider than " + WIDEST + " blocks.");
        }
        ROOMS.removeIf(one -> one.sl == sl && one.door.equals(door));
        ROOMS.add(room);
        room.show();
        BlackEmperorSounds.play(sl, Vec3.atCenterOf(door), BlackEmperorSounds.DOOR, 1.2f, 1f);
        player.sendOverlayMessage(Component.literal("The door is closed, and only you know the way out."));
        return AbilityWheel.Result.DONE;
    }

    /** The room on the far side of the door, or else the one you stand in. */
    private static @Nullable Room roomAt(ServerPlayer player, ServerLevel sl, BlockPos door) {
        List<Direction> sides = new ArrayList<>();
        BlockState state = sl.getBlockState(door);
        if (state.is(BlockTags.TRAPDOORS)) sides.addAll(List.of(Direction.DOWN, Direction.UP));
        else {
            Direction front = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : player.getDirection();
            boolean far = Vec3.atCenterOf(door).subtract(player.position()).dot(new Vec3(front.getStepX(), 0, front.getStepZ())) > 0;
            sides.addAll(List.of(far ? front : front.getOpposite(), far ? front.getOpposite() : front));
        }
        for (Direction side : sides) {
            Set<BlockPos> air = new HashSet<>(), shell = new HashSet<>();
            BlockPos behind = door.relative(side);
            if (stands(sl, behind) && state.is(BlockTags.DOORS)) behind = behind.above();      // a step up behind the door
            if (flood(sl, behind, air, shell)) return new Room(player, sl, door, air, shell, Vec3.atBottomCenterOf(door.relative(side.getOpposite())));
        }
        return null;
    }

    /** Fills the room from here. False: it has no end within its widest. */
    static boolean flood(ServerLevel sl, BlockPos from, Set<BlockPos> air, Set<BlockPos> shell) {
        if (stands(sl, from)) return false;
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(from));
        air.add(from);
        int minX = from.getX(), maxX = minX, minY = from.getY(), maxY = minY, minZ = from.getZ(), maxZ = minZ;
        while (!next.isEmpty()) {
            BlockPos pos = next.poll();
            for (Direction way : Direction.values()) {
                BlockPos beside = pos.relative(way);
                if (air.contains(beside) || shell.contains(beside)) continue;
                if (stands(sl, beside)) {
                    shell.add(beside);
                    continue;
                }
                minX = Math.min(minX, beside.getX());
                maxX = Math.max(maxX, beside.getX());
                minY = Math.min(minY, beside.getY());
                maxY = Math.max(maxY, beside.getY());
                minZ = Math.min(minZ, beside.getZ());
                maxZ = Math.max(maxZ, beside.getZ());
                if (maxX - minX >= WIDEST || maxY - minY >= WIDEST || maxZ - minZ >= WIDEST) return false;
                air.add(beside);
                next.add(beside);
            }
        }
        return true;
    }

    private static boolean stands(ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        return isDoor(state) || !state.getCollisionShape(sl, pos).isEmpty();
    }

    /** Somewhere behind a sealed door? */
    static @Nullable Room roomOf(LivingEntity one) {
        for (Room room : ROOMS) if (room.sl == one.level() && room.isShut() && room.covers(one)) return room;
        return null;
    }

    private static boolean holds(ServerLevel sl, BlockPos pos, @Nullable LivingEntity who) {
        for (Room room : ROOMS) if (room.sl == sl && room.isShut() && room.owner != who && (room.door.equals(pos) || room.door.above().equals(pos) || room.shell.contains(pos))) return true;
        return false;
    }

    // ---------- time and the world ----------

    static void tick() {
        if (ROOMS.isEmpty()) return;
        ROOMS.removeIf(room -> room.sl.getGameTime() >= room.until || !room.owner.isAlive() || room.owner.level() != room.sl);
        for (Room room : List.copyOf(ROOMS)) {
            room.tick();
            if (room.isShut() && (room.until - room.sl.getGameTime()) % 40 == 0) room.show();
        }
    }

    static void stops() {
        ROOMS.clear();
        WALLS.clear();
    }

    @SubscribeEvent
    public static boolean onSealedBlockBroken(BlockEvent.BreakEvent event) {
        return !ROOMS.isEmpty() && event.getLevel() instanceof ServerLevel sl && holds(sl, event.getPos(), event.getPlayer());
    }

    @SubscribeEvent
    public static boolean onSealedBlockDestroyed(LivingDestroyBlockEvent event) {
        return !ROOMS.isEmpty() && event.getEntity().level() instanceof ServerLevel sl && holds(sl, event.getPos(), event.getEntity());
    }

    @SubscribeEvent
    public static void onSealedBlast(ExplosionEvent.Detonate event) {
        if (!ROOMS.isEmpty() && event.getLevel() instanceof ServerLevel sl) event.getAffectedBlocks().removeIf(pos -> holds(sl, pos, null));
    }

    @SubscribeEvent
    public static boolean onSealedDoorUsed(PlayerInteractEvent.RightClickBlock event) {
        if (ROOMS.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl) || !isDoor(sl.getBlockState(event.getPos())) || !holds(sl, event.getPos(), event.getEntity())) return false;
        if (event.getEntity() instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("The door is closed."));
        return true;
    }

    /** Nothing strikes through the walls of it, except for whoever shut it. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onSealedAttack(LivingAttackEvent event) {
        if (ROOMS.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity() || event.getEntity().level().isClientSide()) return false;
        Room his = roomOf(by), its = roomOf(event.getEntity());
        return his != its && !(his != null && (his.owner == by || his.owner == event.getEntity())) && !(its != null && (its.owner == by || its.owner == event.getEntity()));
    }

    /** What makes a noise in there is only heard in there. */
    @SubscribeEvent
    public static boolean onSealedSound(PlayLevelSoundEvent event) {
        if (ROOMS.isEmpty() || !(event.getLevel() instanceof ServerLevel sl) || event.getSound() == null) return false;
        Vec3 at = event instanceof PlayLevelSoundEvent.AtPosition spot ? spot.getPosition() : event instanceof PlayLevelSoundEvent.AtEntity on && on.getEntity() != null ? on.getEntity().position().add(0, .3, 0) : null;
        if (at == null) return false;
        for (Room room : ROOMS) {
            if (room.sl != sl || !room.isShut() || !room.covers(at)) continue;
            long seed = sl.getRandom().nextLong();
            for (ServerPlayer one : sl.players()) if (room.covers(one) || one == room.owner && one.position().distanceToSqr(at) < 256)
                one.connection.send(new ClientboundSoundPacket(event.getSound(), event.getSource(), at.x, at.y, at.z, event.getNewVolume(), event.getNewPitch(), seed));
            return true;
        }
        return false;
    }
}
