package net.lukario.circleofinevitability.combat;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * A shot (an arrow, a trident, any Projectile) that was about to hit someone takes a new path instead: it comes out just
 * past their body, along a new direction, at its old speed, and remembers whom it turned from so it never hits them
 * afterwards. For a mist the arrow passes through, a ward that bends shots, a wind that throws them wide.
 *
 *   // in ProjectileImpactEvent, when the shot meets 'who':
 *   if (ShotTurn.turnedFrom(shot, who)) { event.setImpactResult(SKIP_ENTITY); return; }   // it turned from them once
 *   Vec3 way = foe != null ? ShotTurn.toward(who, foe) : ShotTurn.randomAway(who, shot, random);
 *   if (ShotTurn.send(shot, who, way)) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
 *
 * send() marks the shot (TURNED_FROM, who's UUID) but listens to nothing itself: the caller's impact listener skips the
 * one it turned from, as above (the Mist Sphere's Uncertainty does). Graft sends a shot back at its sender; this one
 * goes anywhere but back. Pure placement and maths besides the shot's own movement.
 */
public final class ShotTurn {

    /** On a shot: the UUID of the one it turned away from. */
    public static final String TURNED_FROM = "circle_of_inevitability_chaos_mist_uncertain_from";
    /** A turned shot never flies slower than this (blocks a tick), so a spent arrow still clears the body. */
    public static final double MIN_SPEED = .6;
    /** How far past the edge of the body it comes out. */
    public static final double CLEARANCE = .8;

    private ShotTurn() {}

    /** True when this shot already turned away from 'who'. */
    public static boolean turnedFrom(Projectile shot, Entity who) {
        return shot != null && who != null && who.getUUID().toString().equals(shot.getPersistentData().getStringOr(TURNED_FROM, ""));
    }

    /** The middle of an entity's body. */
    public static Vec3 body(Entity who) {
        return who.position().add(0, who.getBbHeight() * .5, 0);
    }

    /** From the middle of one body to the middle of another. */
    public static Vec3 toward(Entity from, Entity to) {
        return body(to).subtract(body(from));
    }

    /** A random direction away from where the shot came from (never back into the body), a little flattened. */
    public static Vec3 randomAway(Entity who, Projectile shot, RandomSource random) {
        return randomAway(body(who), shot.position(), random);
    }

    /** randomAway with the points given. */
    public static Vec3 randomAway(Vec3 body, Vec3 shotAt, RandomSource random) {
        Vec3 from = shotAt.subtract(body);
        for (int i = 0; i < 8; i++) {
            Vec3 v = new Vec3(random.nextGaussian(), random.nextGaussian() * .35, random.nextGaussian());
            if (v.lengthSqr() < 1.0E-4) continue;
            if (from.lengthSqr() > 1.0E-4 && v.dot(from) > 0) v = v.scale(-1);      // the far side of the body
            return v;
        }
        return new Vec3(1, 0, 0);
    }

    /**
     * Sends the shot off from 'who' along 'way' (any length; a near-zero way is replaced by a random one away), out just
     * past their body, at its old speed (at least MIN_SPEED), marked as turned from them. False if the shot is gone.
     */
    public static boolean send(Projectile shot, Entity who, Vec3 way) {
        if (shot == null || shot.isRemoved() || who == null) return false;
        Vec3 body = body(who);
        double speed = Math.max(MIN_SPEED, shot.getDeltaMovement().length());
        if (way == null || way.lengthSqr() < 1.0E-4) way = randomAway(body, shot.position(), shot.getRandom());
        way = way.normalize();
        Vec3 exit = body.add(way.scale(who.getBbWidth() / 2 + CLEARANCE));
        shot.getPersistentData().putString(TURNED_FROM, who.getUUID().toString());
        shot.setPos(exit.x, exit.y - shot.getBbHeight() / 2, exit.z);
        shot.shoot(way.x, way.y, way.z, (float) speed, 0f);
        shot.hurtMarked = true;
        return true;
    }
}
