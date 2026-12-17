package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Leaping clear of a blow: for any power that dodges (the Fool's Danger Intuition backflip, a sidestep, an evasive
 * mob). It decides nothing by chance; the caller rolls, then asks catchable(...) and leap(...).
 *
 *   if (Dodge.catchable(source) && roll && Dodge.leap(player, sl, awayFromFoe, 3.0, .45)) return true;   // cancel the hit
 *
 *   // a projectile that was dodged is skipped once, then may hit again next tick: mark it so it is not rolled again
 *   if (Dodge.dodged(player, shot)) return true;
 *   ... if (dodged) Dodge.remember(player, shot);
 *
 * catchable: a blow or a shot with someone (or something) behind it (Parry.catchable), and never /kill, the void, or a
 * hit that ignores every protection. leap: a hop toward a safe landing spot found in or near the wanted direction
 * (Spells.freeSpotNear: never off a cliff, never into a wall; it turns away step by step when that way is blocked). It
 * pushes through hurtMarked, so a player's client takes the hop, and keeps them from fall damage for a moment
 * (FallGuard). False, and nothing moved, when they are cornered, riding, asleep or held in place (Spells.cannotBeMoved).
 */
public final class Dodge {
    /** Blocks a leap travels per block of wanted distance, per tick of speed: airborne players keep 0.91 of their speed a tick. */
    public static final double AIR_KEEP = 0.91;
    /** Ticks a hop of 'lift' about 0.45 stays in the air (used to size the sideways speed). */
    public static final int AIRTIME_TICKS = 11;
    /** Fastest sideways speed a leap gives (blocks per tick). */
    public static final double MAX_SPEED = 1.0;
    /** Ticks after a leap during which landing does no harm (FallGuard). */
    public static final int LANDING_GRACE_TICKS = 40;
    /** The tag a dodged shot carries: the UUID of who dodged it. */
    public static final String DODGED_BY = "coi_dodged_by";

    private Dodge() {}

    /** True when a dodge could catch this hit: a blow or a shot with someone behind it, never /kill or the void. */
    public static boolean catchable(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;   // /kill, the void
        return Parry.catchable(source);
    }

    /** True when 'who' may leap now: alive, on no mount, not asleep, not a spectator, not held in place. */
    public static boolean free(LivingEntity who) {
        return who.isAlive() && !who.isPassenger() && !who.isSleeping() && !who.isSpectator() && !Spells.cannotBeMoved(who);
    }

    /**
     * Leaps 'who' about 'distance' blocks toward 'away' (only its flat part counts), with 'lift' upward speed, to a spot
     * they can safely land on. True when they leapt; false (nothing moved) when they cannot move or every way is blocked.
     */
    public static boolean leap(LivingEntity who, ServerLevel sl, Vec3 away, double distance, double lift) {
        if (!free(who)) return false;
        Vec3 landing = Spells.freeSpotNear(who, sl, who.position(), away, distance);
        if (landing == null) return false;
        Vec3 flat = new Vec3(landing.x - who.getX(), 0, landing.z - who.getZ());
        double length = flat.length();
        double speed = Math.min(MAX_SPEED, length * (1 - AIR_KEEP) / (1 - Math.pow(AIR_KEEP, AIRTIME_TICKS)));
        Vec3 sideways = length < 1.0E-4 ? Vec3.ZERO : flat.scale(speed / length);
        who.setDeltaMovement(sideways.x, Math.max(lift, landing.y > who.getY() + .5 ? lift + .15 : lift), sideways.z);
        who.hurtMarked = true;                                       // makes a player's client take the hop
        who.fallDistance = 0;
        FallGuard.protect(who, LANDING_GRACE_TICKS);
        return true;
    }

    /** The flat direction from 'from' to 'who' (away from a foe or a shot's origin); their back when they overlap. */
    public static Vec3 awayFrom(LivingEntity who, Vec3 from) {
        Vec3 flat = new Vec3(who.getX() - from.x, 0, who.getZ() - from.z);
        return flat.lengthSqr() < 1.0E-4 ? Spells.flatLook(who).scale(-1) : flat.normalize();
    }

    /** A flat direction across a shot's path (left or right of it, by 'left'), turned a little away from where it came from. */
    public static Vec3 acrossShot(Projectile shot, boolean left) {
        Vec3 path = new Vec3(shot.getDeltaMovement().x, 0, shot.getDeltaMovement().z);
        if (path.lengthSqr() < 1.0E-6) return Vec3.ZERO;
        path = path.normalize();
        Vec3 across = path.cross(Spells.UP).normalize();
        if (left) across = across.scale(-1);
        return across.add(path.scale(.4)).normalize();               // across, and a little along it (away from the shooter)
    }

    /** Marks 'shot' as dodged by 'who', so dodged(who, shot) answers true from now on. */
    public static void remember(Entity who, Projectile shot) {
        shot.getPersistentData().putString(DODGED_BY, who.getUUID().toString());
    }

    /** True when 'who' already dodged this shot (remember(...)): skip it again without a new roll. */
    public static boolean dodged(Entity who, Projectile shot) {
        return who.getUUID().toString().equals(shot.getPersistentData().getStringOr(DODGED_BY, ""));
    }
}
