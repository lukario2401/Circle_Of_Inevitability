package net.lukario.circleofinevitability.combat;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Whether something is behind someone's back: for blows from behind that do more, a weak spot between the shoulders, a guard
 * that only covers the front.
 *
 *   if (Flank.struckFromBehind(victim, event.getSource())) event.setAmount(event.getAmount() * 1.5f);
 *   if (Flank.behind(victim, point)) ...
 *   Vec3 from = Flank.from(victim, source);        // where a blow or shot came from; null: from nowhere (poison, a fall)
 *
 * Behind is more than 110 degrees off the way its BODY faces, seen from above: a mob can turn its head to look at you while its
 * back is still open. Straight above or below is not behind. A shot counts by the way it flies, not by where its archer
 * has walked since; an ability struck from afar by where its caster stands.
 *
 * Harm that is only passed on (combat/PassedOn) came from nowhere in particular: leave it out yourself.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Flank {

    /** The cosine of the angle at which "behind" begins (110 degrees). */
    public static final double BEHIND = -0.342;

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> NO_BACK = new java.util.ArrayList<>();

    private Flank() {}

    /** Once, in a static block: while it says true nobody gets behind this one (eyes on every side). */
    public static void addNoBack(java.util.function.Predicate<LivingEntity> rule) { NO_BACK.add(rule); }

    /** Whether 'point' is behind its back. */
    public static boolean behind(LivingEntity one, Vec3 point) {
        for (var rule : NO_BACK) if (rule.test(one)) return false;
        Vec3 way = point.subtract(one.position()).multiply(1, 0, 1);
        return way.lengthSqr() > 1.0E-4 && Vec3.directionFromRotation(0, one.yBodyRot).dot(way.normalize()) < BEHIND;
    }

    /** Whether this harm came at it from behind. */
    public static boolean struckFromBehind(LivingEntity victim, DamageSource source) {
        Vec3 from = from(victim, source);
        return from != null && behind(victim, from);
    }

    /** A point on the side this harm came from: against the flight of a shot, else where the striker or the blast is. */
    public static @Nullable Vec3 from(LivingEntity victim, DamageSource source) {
        if (source.getDirectEntity() instanceof Projectile shot) {
            Vec3 flight = shot.getDeltaMovement().multiply(1, 0, 1);
            if (flight.lengthSqr() > 1.0E-4) return victim.position().subtract(flight);
        }
        return source.getSourcePosition();
    }
}
