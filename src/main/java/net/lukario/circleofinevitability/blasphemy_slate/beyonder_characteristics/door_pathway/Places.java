package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Exchange, Same Place and Lost: where things are is for you to say. */
final class Places {

    static final double REACH = 64, GROUP = 6, ALL = 24;
    static final int WAITS = 200, LOST = 200, GREAT_LOST = 100, MOST = 6, TURNS = 40;
    static final float BOTH = 90;

    /** What somebody has pointed at first, and for how long that counts. */
    private record Marked(List<Entity> all, long until) {}

    private static final Map<UUID, Marked> EXCHANGE = new HashMap<>(), SAME = new HashMap<>();
    private static final Map<UUID, Long> NOWHERE = new HashMap<>();

    private Places() {}

    /** Somebody, or a thing that lies there. */
    static @Nullable Entity pointed(ServerPlayer player, Eye eye) {
        LivingEntity one = eye.anybody(player, REACH);
        if (one != null) return one;
        Vec3 at = eye.point(player, REACH);
        return Spells.nearest(eye.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(1.5)), at);
    }

    private static List<Entity> marked(Map<UUID, Marked> map, ServerPlayer player, ServerLevel sl) {
        Marked one = map.get(player.getUUID());
        if (one == null || one.until <= sl.getGameTime()) return List.of();
        return one.all.stream().filter(entity -> entity.isAlive() && entity.level() == sl).toList();
    }

    // ---------- Exchange ----------

    static AbilityWheel.Result exchange(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        Entity one = pointed(player, eye);
        if (one == null) one = player;
        if (one instanceof LivingEntity kept && net.lukario.circleofinevitability.status.Ties.refuses(kept, player)) return DoorPathway.refuse(player, "Nothing of theirs can be exchanged.");
        List<Entity> before = marked(EXCHANGE, player, sl);
        if (before.isEmpty() || before.getFirst() == one) {
            EXCHANGE.put(player.getUUID(), new Marked(List.of(one), sl.getGameTime() + WAITS));
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal((one == player ? "You" : one.getName().getString()) + ", and whom? (Look at nobody for yourself.)"));
            return AbilityWheel.Result.FREE;
        }
        EXCHANGE.remove(player.getUUID());
        Entity first = before.getFirst(), second = one;
        PositionFx.exchange(Eyes.all(sl), first, second);
        Later.run(sl, PositionFx.EXCHANGED, () -> {
            if (!first.isAlive() || !second.isAlive() || first.level() != sl || second.level() != sl) return;
            Vec3 there = second.position().subtract(first.position());
            boolean groups = DoorPathway.isDoor(player, 0);
            List<Entity> here = groups ? group(sl, first) : List.of(first), others = groups ? group(sl, second) : List.of(second);
            List<Entity> flying = new ArrayList<>(shots(sl, first)), others2 = new ArrayList<>(shots(sl, second));
            others2.removeAll(flying);
            for (Entity body : here) if (!others.contains(body) || body == first) goes(sl, body, body.position().add(there));
            for (Entity body : others) if (!here.contains(body) || body == second) goes(sl, body, body.position().subtract(there));
            for (Entity shot : flying) goes(sl, shot, shot.position().add(there));
            for (Entity shot : others2) goes(sl, shot, shot.position().subtract(there));
        });
        return AbilityWheel.Result.DONE;
    }

    private static List<Entity> group(ServerLevel sl, Entity one) {
        return new ArrayList<>(sl.getEntities((Entity) null, new AABB(one.position(), one.position()).inflate(GROUP), other -> other == one || (other instanceof LivingEntity || other instanceof ItemEntity) && !other.isPassenger() && !other.isSpectator() && other.distanceTo(one) <= GROUP));
    }

    /** What is flying at them, wherever it is by now. */
    private static List<Projectile> shots(ServerLevel sl, Entity one) {
        return sl.getEntitiesOfClass(Projectile.class, one.getBoundingBox().inflate(24), shot -> shot.getDeltaMovement().lengthSqr() > .01
                && shot.getDeltaMovement().normalize().dot(one.getBoundingBox().getCenter().subtract(shot.position()).normalize()) > .85);
    }

    /** There it is, with the speed it had. */
    static void goes(ServerLevel sl, Entity one, Vec3 there) {
        Vec3 speed = one.getDeltaMovement();
        if (one instanceof LivingEntity body) {
            Vec3 spot = Teleport.fits(body, sl, there) ? there : Teleport.standNear(body, sl, there, 3);
            Vec3 to = spot == null ? there : spot;
            DoorLocks.moves(body, () -> Teleport.of(body).ignoringTeleportRoots().fallGuard(20).go(sl, to));
        } else one.teleportTo(there.x, there.y, there.z);
        one.setDeltaMovement(speed);
        one.hurtMarked = true;
    }

    // ---------- Same Place ----------

    static AbilityWheel.Result samePlace(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        int most = DoorPathway.isDoor(player, 0) ? MOST : 2;
        LivingEntity one = eye.enemy(player, REACH);
        List<Entity> all = new ArrayList<>(marked(SAME, player, sl));
        if (one != null && !all.contains(one)) {
            all.add(one);
            if (all.size() < most) {
                SAME.put(player.getUUID(), new Marked(all, sl.getGameTime() + WAITS));
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(all.size() == 1 ? "And what has the same place? Somebody else, or a wall." : all.size() + " of " + MOST + ". Use it at nobody, or at a wall, to bring them together."));
                return AbilityWheel.Result.FREE;
            }
        }
        BlockHitResult wall = eye.block(player, REACH);
        boolean stone = one == null && wall.getType() == HitResult.Type.BLOCK && wall.getDirection().getAxis().isHorizontal();
        if (all.isEmpty() || all.size() == 1 && !stone) return DoorPathway.refuse(player, all.isEmpty() ? "Point at somebody first." : "Point at somebody else, or at a wall.");
        SAME.remove(player.getUUID());
        Vec3 at = stone ? wall.getLocation().add(Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()).scale(.3)) : all.getFirst().position();
        Vec3 way = all.getLast().position().subtract(all.getFirst().position());
        PositionFx.samePlace(Eyes.all(sl), at, Spells.yawOf(way.lengthSqr() < .01 ? eye.look() : way));
        int others = all.size() - 1 + (stone ? 1 : 0);
        Later.run(sl, PositionFx.ONE_PLACE, () -> {
            if (!player.isAlive()) return;
            for (Entity body : all) if (body instanceof LivingEntity who && who.isAlive() && who.level() == sl) {
                goes(sl, who, Spells.groundAt(who, sl, at));
                DoorLocks.open(player, who, Authority.POSITION);
                DoorPathway.strikeTrue(player, who, BOTH * others);
            }
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- Lost ----------

    static AbilityWheel.Result lost(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        List<LivingEntity> all;
        if (DoorPathway.isDoor(player, 0)) all = Spells.enemiesAround(player, eye.level(), eye.at(), ALL);
        else {
            LivingEntity one = eye.enemy(player, 32);
            all = one == null ? List.of() : List.of(one);
        }
        if (all.isEmpty()) return DoorPathway.refuse(player, "There is nobody to lose their way.");
        for (LivingEntity one : all) {
            DoorLocks.open(player, one, Authority.POSITION);
            int ticks = DoorPathway.holdFor(player, one, "lost", DoorLocks.great(one) ? GREAT_LOST : LOST);
            if (ticks > 0) loses(one, eye.level(), ticks);
        }
        return AbilityWheel.Result.DONE;
    }

    static void loses(LivingEntity one, ServerLevel sl, int ticks) {
        NOWHERE.put(one.getUUID(), sl.getGameTime() + ticks);
        PositionFx.lost(Eyes.all(sl), one, ticks, "door_lost_" + one.getId());
        Taunt.remove(one);
        Later.repeat(sl, 10, ticks, tick -> {
            if (!one.isAlive() || one.level() != sl || !isLost(one)) return false;
            if (one instanceof Mob mob) {
                mob.setTarget(null);
                if (tick % 20 == 0) {
                    Vec3 to = mob.position().add((sl.getRandom().nextDouble() - .5) * 16, 0, (sl.getRandom().nextDouble() - .5) * 16);
                    mob.getNavigation().moveTo(to.x, to.y, to.z, 1);
                }
            } else if (one instanceof ServerPlayer player && tick > 0 && tick % TURNS == 0) player.forceSetRotation(sl.getRandom().nextBoolean() ? 90 : -90, true, 0, true);
            return true;
        });
    }

    static boolean isLost(Entity one) { return !NOWHERE.isEmpty() && NOWHERE.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    /** A shot of theirs flies anywhere. */
    static void shoots(Projectile shot) {
        if (NOWHERE.isEmpty() || shot.getOwner() == null || !isLost(shot.getOwner())) return;
        double speed = Math.max(.6, shot.getDeltaMovement().length());
        var random = shot.level().getRandom();
        shot.setDeltaMovement(new Vec3(random.nextGaussian(), random.nextDouble() * .6, random.nextGaussian()).normalize().scale(speed));
        shot.hurtMarked = true;
    }

    /** Where a teleport of theirs ends instead, or null. */
    static @Nullable Vec3 ends(LivingEntity one) {
        if (!isLost(one) || !(one.level() instanceof ServerLevel sl)) return null;
        return net.lukario.circleofinevitability.combat.SafeSpots.randomStandSpot(sl, one.position(), 8, 24, sl.getRandom());
    }

    static void sweep(long now) { NOWHERE.values().removeIf(until -> until <= now); }

    static void stops() {
        EXCHANGE.clear();
        SAME.clear();
        NOWHERE.clear();
    }
}
