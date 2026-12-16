package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperorFx;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The shared pieces of the Death Servant's upper abilities (ServantAbilitiesUpper): who counts as a foe, aiming the
 * servant's own body, its blows, the toll Death takes from the owner for the greatest of them, and the dead it raises.
 *
 * The servant is the caster of every blow, so what it hits turns on it (it stands in front). Its foes are the owner's
 * enemies that are monsters, the one it fights, or whoever is attacking the owner or the servant: cows, villagers and
 * passers-by are never caught in its areas.
 */
final class UpperDeathCast {

    private UpperDeathCast() {}

    /** The most raised dead one servant keeps at a time (Nation of the Dead, King of the Dead, Endpoint). */
    static final int MAX_RAISED = 4;
    static final String RAISED = "coi_death_servant_raised";

    // =========================
    // Who
    // =========================

    @Nullable
    static ServerLevel level(LivingEntity servant) {
        return servant.level() instanceof ServerLevel sl ? sl : null;
    }

    /** A foe of the servant: see the class comment. Never the owner, the servant or anything on the owner's side. */
    static boolean foe(Player owner, DeathServant servant, @Nullable LivingEntity one) {
        if (one == null || one == servant || one == owner || !one.isAlive()) return false;
        if (Marionette.isMarionetteOf(one, owner) || !Spells.isEnemy(owner, one)) return false;
        if (one == servant.getTarget()) return true;
        if (attacking(owner, servant, one)) return true;
        return one instanceof Enemy && !(one instanceof Player);
    }

    /** It is going after the owner or the servant, or hit one of them a moment ago. */
    static boolean attacking(Player owner, DeathServant servant, LivingEntity one) {
        if (one instanceof Mob mob && (mob.getTarget() == owner || mob.getTarget() == servant)) return true;
        return owner.getLastHurtByMob() == one || servant.getLastHurtByMob() == one || owner.getLastHurtMob() == one;
    }

    static List<LivingEntity> foesAround(DeathServant servant, Player owner, ServerLevel sl, Vec3 center, double radius) {
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity one : Spells.enemiesAround(owner, sl, center, radius)) if (foe(owner, servant, one)) result.add(one);
        return result;
    }

    static List<LivingEntity> foesInCone(DeathServant servant, Player owner, ServerLevel sl, Vec3 from, Vec3 direction,
                                         double length, double halfAngle) {
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity one : Spells.enemiesInCone(owner, sl, from, direction, length, halfAngle)) if (foe(owner, servant, one)) result.add(one);
        return result;
    }

    /** The nearest foe within 'radius' that the servant can see, or null. */
    @Nullable
    static LivingEntity nearestFoe(DeathServant servant, Player owner, ServerLevel sl, double radius) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity one : foesAround(servant, owner, sl, servant.position(), radius)) {
            if (!servant.hasLineOfSight(one)) continue;
            double distance = one.distanceToSqr(servant);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = one;
            }
        }
        return best;
    }

    /** The target if it is a foe in reach and in sight, else null. */
    @Nullable
    static LivingEntity inReach(DeathServant servant, Player owner, @Nullable LivingEntity target, double range) {
        if (target == null || !foe(owner, servant, target)) return null;
        if (target.distanceTo(servant) > range || !servant.hasLineOfSight(target)) return null;
        return target;
    }

    /** A mob, not a player and not a boss, with up to 'most' max health. */
    static boolean weakMob(LivingEntity one, float most) {
        return one instanceof Mob && !(one instanceof Player) && !Spells.isBoss(one) && one.getMaxHealth() <= most;
    }

    // =========================
    // Aim
    // =========================

    /** Turns the servant's head and body to look at 'point' (the Pale Emperor's looks follow the caster's look). */
    static void face(LivingEntity servant, Vec3 point) {
        Vec3 eye = servant.getEyePosition();
        Vec3 d = point.subtract(eye);
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, flat));
        servant.setYRot(yaw);
        servant.setXRot(pitch);
        servant.setYHeadRot(yaw);
        servant.setYBodyRot(yaw);
        servant.yRotO = yaw;
        servant.xRotO = pitch;
    }

    static void face(LivingEntity servant, LivingEntity target) {
        face(servant, target.getBoundingBox().getCenter());
    }

    static Vec3 toward(LivingEntity servant, LivingEntity target) {
        return target.getBoundingBox().getCenter().subtract(servant.getEyePosition()).normalize();
    }

    // =========================
    // Blows
    // =========================

    static void hit(DeathServant servant, LivingEntity target, float damage) {
        Spells.strike(servant, target, damage);
    }

    /** Past shields and wards. */
    static void hitThrough(DeathServant servant, LivingEntity target, float damage) {
        Spells.strikeThrough(servant, target, damage);
    }

    /** Past armor too: a decree. */
    static void hitTrue(DeathServant servant, LivingEntity target, float damage) {
        Spells.strikeTrue(servant, target, damage);
    }

    /** Death takes it (past wards). */
    static void kill(DeathServant servant, LivingEntity target) {
        hitThrough(servant, target, target.getMaxHealth() * 4f + 100f);
        if (target.isAlive() && target.level() instanceof ServerLevel sl) target.kill(sl);
    }

    /** Lengths shrink while the lantern is sealed (power 0.5 -> 75%). */
    static int ticks(DeathServant servant, int ticks) {
        return Math.max(1, Math.round(ticks * (0.5f + 0.5f * Math.max(0f, Math.min(1f, servant.power())))));
    }

    // =========================
    // The toll on the owner
    // =========================

    /**
     * Whether the owner can pay what Death asks for the greatest abilities: 'share' of their max spirituality, or, for one
     * without enough of it (not a Beyonder, or spent), 'blood' health that never takes them below 'blood' * 2.
     */
    static boolean canPay(Player owner, float share, float blood) {
        if (owner.isCreative()) return true;
        float max = Spells.maxSpiritualityOf(owner);
        if (max > 0f && Spells.spiritualityOf(owner) >= max * share) return true;
        return owner.getHealth() > blood * 2f + 0.5f;
    }

    /** Takes the toll canPay allowed, and shows it on the owner. */
    static void pay(Player owner, float share, float blood) {
        if (owner.isCreative()) return;
        float max = Spells.maxSpiritualityOf(owner);
        if (max > 0f && Spells.spiritualityOf(owner) >= max * share && Spells.paySpirituality(owner, max * share)) return;
        Spells.payBlood(owner, blood, blood * 2f);
        if (owner.level() instanceof ServerLevel sl) PaleEmperorFx.withering(sl, owner);
    }

    // =========================
    // The raised dead
    // =========================

    /** The servant's raised dead still standing. */
    static int raised(Player owner) {
        int count = 0;
        for (Mob mob : Marionette.of(owner)) if (mob.isAlive() && mob.getPersistentData().getBooleanOr(RAISED, false)) count++;
        return count;
    }

    static int roomToRaise(Player owner) {
        return Math.max(0, MAX_RAISED - raised(owner));
    }

    /** One fallen body stands up for the owner as a summon for 'ticks' (no drops when it fades). Null if it cannot. */
    @Nullable
    static Mob raise(Player owner, ServerLevel sl, Fallen.Body body, int ticks) {
        if (roomToRaise(owner) <= 0) return null;
        Mob risen = Fallen.rise(body, owner, sl, ticks);
        if (risen == null) return null;
        risen.getPersistentData().putBoolean(RAISED, true);
        PaleEmperorFx.rise(sl, risen);
        return risen;
    }

    /** What just died ('id', at 'where') stands up for the owner a moment later, while there is room. */
    static void raiseWhenFallen(Player owner, ServerLevel sl, java.util.UUID id, Vec3 where, int ticks,
                                java.util.function.BiConsumer<ServerLevel, LivingEntity> look) {
        net.lukario.circleofinevitability.combat.Later.run(sl, 4, () -> {
            if (!Spells.casterStillHere(owner, sl) || roomToRaise(owner) <= 0) return;
            for (Fallen.Body body : Fallen.near(sl, where, 3, 40)) {
                if (!body.id().equals(id)) continue;
                Mob risen = raise(owner, sl, body, ticks);
                if (risen != null) look.accept(sl, risen);
                return;
            }
        });
    }
}
