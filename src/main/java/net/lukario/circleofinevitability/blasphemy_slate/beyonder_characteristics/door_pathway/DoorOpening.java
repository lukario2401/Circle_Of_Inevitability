package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Door Opening: look at a wall and walk. What it is used on decides what it does, in this order: something that counts as a Door (Openables), an
 * open passage of yours, a cage, dome or wall of somebody else, a ban on teleporting, a standing Door you look at, a wall, and at last thin air.
 */
final class DoorOpening {

    static final double BEFORE = 2.2;
    static final int FOLLOW = 60, PASS = 200;
    /** Those a ban on teleporting does not hold, until when. */
    private static final Map<UUID, Long> FREE = new HashMap<>();
    private static final Map<UUID, Integer> WALKS = new HashMap<>();

    /** The wall ahead: where it begins, where one comes out, and which way that is. */
    record Through(Vec3 face, Vec3 exit, float yaw) {}

    private DoorOpening() {}

    static void init() {
        Teleport.addPass(one -> !FREE.isEmpty() && FREE.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime() || Everything.opens(one.level()));
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        Eye eye = Eye.of(player);
        BlockPos thing = Openables.aimed(eye, player, DoorGrowth.REACH.at(sequence));
        if (thing != null) return Openables.turn(player, eye.level(), thing) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;

        Passages.Passage way = Passages.aimed(player, player, StandingDoors.WAY, 25, 6, null);
        if (way != null) {
            StandingDoors.closeWay(way);
            return AbilityWheel.Result.FREE;
        }
        if (sequence <= 3) {
            Works.Work work = closed(player, sl);
            if (work != null) return opensWork(player, sl, work);
        }
        if (sequence <= 4 && (Teleport.isStopped(player) || Root.has(player, RootRestriction.TELEPORT))) return opensBan(player, sl);
        if (sequence <= 5) {
            Passages.Passage door = Passages.aimed(player, player, StandingDoors.KIND, 8, 128, null);
            if (door != null && door.middle().distanceTo(player.position()) > 3 && Teleport.canGo(player)) {
                Vec3 from = player.position();
                DoorsFx.stands(Eyes.all(sl), DoorsFx.standing(sequence, from.hashCode()), from, player.getYRot() + 180, 30, "door_leaves_" + player.getId());
                if (!Teleport.of(player).fallGuard(100).go(sl, door.spot(player))) return AbilityWheel.Result.REFUSED;
                Passages.swing(door);
                DoorsFx.comesOut(Eyes.all(sl), player.position());
                return AbilityWheel.Result.DONE;
            }
        }
        Through wall = wall(player, sl, DoorGrowth.THROUGH.at(sequence));
        if (wall != null) return through(player, sl, wall, sequence);
        if (sequence <= 1 && opensHidden(player, sl, eye)) return AbilityWheel.Result.DONE;
        if (sequence <= 4) return enderChest(player, sl);
        return DoorPathway.refuse(player, "There is no wall here to open a Door in, or it is thicker than " + DoorGrowth.THROUGH.intAt(sequence) + " blocks.");
    }

    // ---------- through a wall ----------

    private static AbilityWheel.Result through(ServerPlayer player, ServerLevel sl, Through wall, int sequence) {
        String model = DoorsFx.standing(sequence, wall.face.hashCode());
        DoorsFx.opening(Eyes.all(sl), model, wall.face, wall.exit, wall.yaw);
        List<LivingEntity> follow = sequence <= 7 ? new ArrayList<>(Spells.alliesAround(player, sl, wall.face, 6)) : List.of();
        Later.run(sl, DoorsFx.PASSES, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            if (!Teleport.of(player).ignoringTeleportRoots().fallGuard(100).go(sl, wall.exit)) return;
            DoorsFx.comesOut(Eyes.all(sl), wall.exit);
            if (sequence <= 2) StandingDoors.way(player, sl, wall.face, wall.exit, wall.yaw);
            else {
                StandingDoors.leave(player, sl, wall.face, wall.yaw + 180);
                StandingDoors.leave(player, sl, wall.exit, wall.yaw);
            }
            Set<LivingEntity> gone = new HashSet<>();
            if (sequence > 2) Later.repeat(sl, 2, FOLLOW, tick -> {
                for (LivingEntity one : follow) if (one.isAlive() && one.level() == sl && !gone.contains(one) && one.position().distanceTo(wall.face) < 1.8) {
                    gone.add(one);
                    Vec3 spot = Teleport.standNear(one, sl, wall.exit, 2);
                    if (spot != null && Teleport.of(one).ignoringTeleportRoots().fallGuard(100).go(sl, spot)) DoorsFx.comesOut(Eyes.all(sl), spot);
                }
                return true;
            });
        });
        return AbilityWheel.Result.DONE;
    }

    /** The wall, floor or ceiling one looks at, no thicker than this. */
    static @Nullable Through wall(ServerPlayer player, ServerLevel sl, double thick) {
        float pitch = player.getXRot();
        if (pitch > 55) return upright(player, sl, thick, -1);
        if (pitch < -55) return upright(player, sl, thick, 1);
        Teleport.WallPass pass = Teleport.throughWall(player, sl, thick, DoorGrowth.REACH.at(DoorPathway.sequenceOf(player)));
        return pass == null ? null : new Through(pass.face(), pass.exit(), player.getYRot());
    }

    private static @Nullable Through upright(ServerPlayer player, ServerLevel sl, double thick, int way) {
        Vec3 feet = player.position();
        double begins = -1;
        for (double far = .25; far <= (way > 0 ? 4 : 1.5); far += .25) if (!Teleport.fits(player, sl, feet.add(0, way * far, 0))) {
            begins = far;
            break;
        }
        if (begins < 0) return null;
        for (double far = begins + .25; far <= begins + thick + 2; far += .25) {
            Vec3 there = feet.add(0, way * far, 0);
            if (!sl.isInWorldBounds(BlockPos.containing(there))) return null;
            if (!Teleport.fits(player, sl, there)) continue;
            Vec3 ground = Spells.groundAt(player, sl, there);
            return new Through(feet, Teleport.fits(player, sl, ground) ? ground : there, player.getYRot());
        }
        return null;
    }

    /** Sequence 0: no cast any more. Every tick, for whoever walks into a wall. */
    static void walks(ServerPlayer player, ServerLevel sl) {
        boolean pushes = player.getLastClientInput().forward() && !player.isShiftKeyDown() && !player.isPassenger() && !player.isSpectator() && !player.getAbilities().flying;
        Vec3 way = Spells.flatLook(player);
        BlockPos head = BlockPos.containing(player.getEyePosition().add(way.scale(.6))), feet = BlockPos.containing(player.position().add(way.scale(.6)).add(0, .3, 0));
        if (!pushes || sl.getBlockState(head).getCollisionShape(sl, head).isEmpty() || sl.getBlockState(feet).getCollisionShape(sl, feet).isEmpty()) {
            WALKS.remove(player.getUUID());
            return;
        }
        if (WALKS.merge(player.getUUID(), 1, Integer::sum) < 6) return;
        WALKS.remove(player.getUUID());
        Teleport.WallPass pass = Teleport.throughWall(player, sl, DoorGrowth.THROUGH.at(0));
        if (pass == null) return;
        DoorsFx.wallOpens(Eyes.all(sl), pass.face(), player.getYRot());
        if (Teleport.of(player).ignoringTeleportRoots().fallGuard(100).go(sl, pass.exit())) DoorsFx.wallOpens(Eyes.all(sl), pass.exit(), player.getYRot() + 180);
    }

    // ---------- what others keep closed ----------

    /** A cage, a dome or a wall of somebody else that you stand in or look at. */
    private static @Nullable Works.Work closed(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(DoorGrowth.REACH.at(DoorPathway.sequenceOf(player))));
        for (Works.Work one : Works.all(sl, owner -> owner != player && !Spells.isFriend(player, owner)))
            if ((one instanceof Dome || one instanceof Wall || one instanceof Enclosure || one instanceof Cages || one instanceof Labyrinth) && (one.covers(player.position()) && !(one instanceof Wall) || one.crossedBy(eye, end))) return one;
        return null;
    }

    private static AbilityWheel.Result opensWork(ServerPlayer player, ServerLevel sl, Works.Work work) {
        if (net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders.isBeyonder(work.owner())
                && net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders.sequenceOf(work.owner()) < DoorPathway.sequenceOf(player) - 1)
            return DoorPathway.refuse(player, "Somebody far stronger has closed this.");
        if (DoorPermissions.keepsSeals(work.owner())) return DoorPathway.refuse(player, "Nobody breaks a seal of a Door.");
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(2)).add(0, -.4, 0);
        DoorsFx.greatKey(Eyes.all(sl), at, player.getYRot());
        Later.run(sl, DoorsFx.KEY_TURNED, () -> {
            if (Spells.casterStillHere(player, sl) && !Everything.shutBy(work.owner())) work.endWork();
        });
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result opensBan(ServerPlayer player, ServerLevel sl) {
        Vec3 at = player.position().add(Spells.flatLook(player).scale(2));
        DoorsFx.banOpens(Eyes.all(sl), at, player.getYRot() + 180, "door_ban_" + player.getId());
        Later.run(sl, DoorsFx.BAN_OPEN, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            List<LivingEntity> free = new ArrayList<>(Spells.alliesAround(player, sl, player.position(), 8));
            free.add(player);
            for (LivingEntity one : free) {
                Root.remove(one, RootRestriction.TELEPORT);
                FREE.put(one.getUUID(), sl.getGameTime() + PASS);
            }
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The ban stands open for 10 seconds."));
        });
        return AbilityWheel.Result.DONE;
    }

    /** Sequence 1: a place somebody has taken out of the world (combat/Seclusion). Or somebody's Concealed Room. */
    private static boolean opensHidden(ServerPlayer player, ServerLevel sl, Eye eye) {
        if (Rooms.follows(player, sl, eye)) return true;
        for (LivingEntity one : eye.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(64), one -> one != player && one.isAlive())) {
            if (!Seclusion.isApart(player, one) || eye.angle(one.getBoundingBox().getCenter()) > 25) continue;
            Vec3 there = Teleport.standNear(player, sl, one.position().add(Spells.flatLook(one).scale(3)), 3);
            if (there == null || !Teleport.of(player).ignoringTeleportRoots().fallGuard(100).go(sl, there)) continue;
            DoorsFx.comesOut(Eyes.all(sl), there);
            return true;
        }
        return false;
    }

    /** Sequence 4: yours, in the air in front of you. */
    private static AbilityWheel.Result enderChest(ServerPlayer player, ServerLevel sl) {
        Vec3 at = player.position().add(Spells.flatLook(player).scale(1.5)).add(0, .6, 0);
        DoorsFx.thingOpens(Eyes.all(sl), at, player.getYRot() + 180);
        player.openMenu(new SimpleMenuProvider((id, inventory, who) -> ChestMenu.threeRows(id, inventory, player.getEnderChestInventory()),
                net.minecraft.network.chat.Component.translatable("container.enderchest")));
        return AbilityWheel.Result.DONE;
    }

    static void forget(UUID who) {
        FREE.remove(who);
        WALKS.remove(who);
    }
}
