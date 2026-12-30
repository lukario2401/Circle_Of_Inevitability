package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Invisible Hand: it fetches things, throws creatures, catches shots, and takes what somebody holds. */
final class Hands {

    static final double REACH = 24, WIDE = 6, CATCHES = 12;
    static final int LIFTS = 14, HOLDS = 60, WITHOUT = 100, FLIES = 60;
    static final float LANDS = 12, SQUEEZES = 10;

    private Hands() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        int sequence = DoorPathway.sequenceOf(player);
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        double reach = DoorPathway.grownReach(player, 5, REACH);
        if (sequence <= 3 && catches(player, sl, eye, sequence)) return AbilityWheel.Result.DONE;
        List<LivingEntity> targets = targets(player, sl, eye, reach, sequence);
        if (targets.isEmpty()) return fetches(player, sl, eye, reach) ? AbilityWheel.Result.DONE : DoorPathway.refuse(player, "The hand finds nothing to hold.");
        for (LivingEntity target : targets) holds(player, sl, target, sequence);
        return AbilityWheel.Result.DONE;
    }

    private static List<LivingEntity> targets(ServerPlayer player, ServerLevel sl, Eye eye, double reach, int sequence) {
        LivingEntity aimed = eye.enemy(player, reach);
        if (aimed == null && sequence <= 1) aimed = eye.near(player, reach, 6, true).stream().findFirst().orElse(null);
        if (aimed == null) return List.of();
        List<LivingEntity> all = new ArrayList<>(List.of(aimed));
        if (sequence > 4) return all;
        LivingEntity first = aimed;
        List<LivingEntity> more = Spells.enemiesAround(player, sl, aimed.position(), WIDE);
        more.sort(Comparator.comparingDouble(one -> one.distanceToSqr(first)));
        for (LivingEntity one : more) if (!all.contains(one) && Spells.canBeChosen(player, one) && all.size() < (sequence == 0 ? 24 : 2)) all.add(one);
        return all;
    }

    /** A thing comes to you. */
    private static boolean fetches(ServerPlayer player, ServerLevel sl, Eye eye, double reach) {
        Vec3 end = eye.at().add(eye.look().scale(reach));
        ItemEntity best = null;
        double least = 1.5;
        for (ItemEntity one : sl.getEntitiesOfClass(ItemEntity.class, new AABB(eye.at(), end).inflate(2))) {
            Vec3 to = one.position().subtract(eye.at());
            double off = to.subtract(eye.look().scale(to.dot(eye.look()))).length();
            if (off < least && to.length() <= reach && (DoorPathway.isDoor(player, 1) || eye.sees(player, one.position().add(0, .2, 0)))) {
                best = one;
                least = off;
            }
        }
        if (best == null) return false;
        SpaceFx.handFetches(Eyes.all(sl), best.position(), player.getEyePosition());
        ItemEntity thing = best;
        Later.run(sl, SpaceFx.HAND_GRIPS, () -> {
            if (!thing.isAlive() || player.level() != sl) return;
            thing.teleportTo(player.getX(), player.getY() + .3, player.getZ());
            thing.setDeltaMovement(Vec3.ZERO);
            thing.setNoPickUpDelay();
        });
        return true;
    }

    /** From Sequence 3 on they catch what flies at you and throw it back. */
    private static boolean catches(ServerPlayer player, ServerLevel sl, Eye eye, int sequence) {
        List<Projectile> shots = sl.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(CATCHES), shot -> shot.isAlive() && shot.getOwner() instanceof LivingEntity owner && Spells.isEnemy(player, owner)
                && shot.getDeltaMovement().lengthSqr() > .01 && shot.getDeltaMovement().dot(player.getEyePosition().subtract(shot.position())) > 0);
        shots.sort(Comparator.comparingDouble(one -> one.distanceToSqr(player)));
        for (Projectile shot : shots.subList(0, Math.min(shots.size(), sequence == 0 ? 24 : 2))) {
            Entity back = shot.getOwner();
            double speed = Math.max(1, shot.getDeltaMovement().length());
            shot.setOwner(player);
            shot.setDeltaMovement(back.getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(speed));
            shot.hurtMarked = true;
            SpaceFx.handArm(Eyes.all(sl), player.getEyePosition(), shot.position(), 10);
        }
        return !shots.isEmpty();
    }

    // ---------- somebody ----------

    private static void holds(ServerPlayer player, ServerLevel sl, LivingEntity target, int sequence) {
        String tag = Space.tag("hand", target);
        Eyes eyes = Eyes.all(sl);
        int ticks = sequence <= 1 ? HOLDS : LIFTS;
        SpaceFx.hand(eyes, player, target, ticks + 4, tag);
        SpaceFx.handArm(eyes, player.getEyePosition(), target.getBoundingBox().getCenter(), ticks);
        Later.run(sl, SpaceFx.HAND_GRIPS, () -> {
            if (!target.isAlive() || !Spells.casterStillHere(player, sl) || target.level() != sl) return;
            if (sequence <= 2) Confiscated.take(target, Confiscated.HANDS, WITHOUT, player.position());
            if (Spells.cannotBeMoved(target)) {                                              // too heavy to lift: it closes instead
                DoorPathway.strike(player, target, Space.grown(player, 5, LANDS), false);
                DoorLocks.open(player, target, Authority.SPACE);
                return;
            }
            DoorLocks.open(player, target, Authority.SPACE);
            double up = target.getY() + 2.5, far = Math.max(4, target.distanceTo(player));
            Later.repeat(sl, 1, ticks, tick -> {
                if (!target.isAlive() || target.level() != sl || !Spells.casterStillHere(player, sl)) return false;
                Vec3 to = sequence <= 1 && tick > LIFTS ? player.getEyePosition().add(player.getLookAngle().scale(far)).subtract(0, target.getBbHeight() / 2, 0) : new Vec3(target.getX(), up, target.getZ());
                Vec3 way = to.subtract(target.position());
                target.setDeltaMovement(way.length() > .6 ? way.normalize().scale(.6) : way);
                target.hurtMarked = true;
                target.fallDistance = 0;
                if (sequence <= 1 && tick > 0 && tick % 20 == 0) DoorPathway.strike(player, target, Space.grown(player, 1, SQUEEZES), false);
                return true;
            }, () -> { if (target.isAlive() && target.level() == sl && Spells.casterStillHere(player, sl)) throwsAway(player, sl, target, tag); });
        });
    }

    private static void throwsAway(ServerPlayer player, ServerLevel sl, LivingEntity target, String tag) {
        Vec3 way = player.getLookAngle();
        SpaceFx.handThrows(Eyes.all(sl), target, way, tag);
        target.setDeltaMovement(way.scale(1.8).add(0, .25, 0));
        target.hurtMarked = true;
        FallGuard.protect(target, FLIES);                                                   // the landing is the blow
        boolean[] landed = {false};
        Later.repeat(sl, 1, FLIES, tick -> {
            if (!target.isAlive() || target.level() != sl) return false;
            if (tick < 4 || !target.onGround() && !target.horizontalCollision && !target.isInWater()) return true;
            landed[0] = true;
            DoorPathway.strike(player, target, Space.grown(player, 5, LANDS), false);
            return false;
        });
    }
}
