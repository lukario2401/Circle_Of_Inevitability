package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * Sending an attack back at whoever made it: a shot turned round onto its shooter, a blow landing on the one who
 * struck. The Fool's Grafting uses it; anything that reflects, mirrors or returns can (a thorns-like boon, a mirror
 * ward). It never asks whether it should: the caller rolls its chance, checks friends, and calls it.
 *
 *   // in a UniquenessBoon.deflects (a shot is about to hit the wielder):
 *   if (shot.getOwner() instanceof LivingEntity shooter && !Graft.grafted(shot) && roll)
 *       return Graft.projectileBack(shot, shooter, w.player());             // true: it is on its way back, skip the hit
 *
 *   // in a UniquenessBoon.taken (a blow lands on the wielder):
 *   if (!Graft.isSentBack(source) && source.getEntity() instanceof LivingEntity attacker && roll) {
 *       Graft.blowBack(w.player(), attacker, amount);                       // the attacker takes it
 *       return 0;                                                            // the wielder takes none
 *   }
 *
 * Loops cannot happen: a shot sent back is marked (grafted) and a blow sent back is a thorns hit (isSentBack), so two
 * wielders never bounce the same attack between them; blowBack also refuses while it is already sending one back.
 */
public final class Graft {
    /** Marks a shot already sent back once (persistent data, boolean). */
    public static final String GRAFTED = "circle_of_inevitability_grafted";
    /** The copy comes out this far (blocks) in front of its shooter, toward the one it was aimed at. */
    public static final double EXIT_GAP = 1.6;
    /** A shot sent back flies at least this fast (blocks per tick)... */
    public static final double MIN_SPEED = 1.2;
    /** ...and never faster than this. */
    public static final double MAX_SPEED = 4.0;
    /** These keep their own owner when sent back (a trident's loyalty, a pearl's teleport). */
    private static final Set<EntityType<?>> KEEP_OWNER = Set.of(EntityTypes.TRIDENT, EntityTypes.ENDER_PEARL);

    /** True while blowBack is hurting someone (a hit sent back is never sent back again from inside it). */
    private static boolean sending;

    private Graft() {}

    // =========================
    // Shots
    // =========================

    /** True for a shot that was already sent back once (by anyone): send it nowhere again. */
    public static boolean grafted(Projectile shot) {
        return shot.getPersistentData().getBooleanOr(GRAFTED, false);
    }

    /**
     * Turns 'shot' round onto 'sender': an exact copy of it (its damage, potion, pierce...) comes out just in front of
     * the sender, aimed at the middle of their body, and the original is gone. Its owner becomes 'newOwner' (the one it
     * was aimed at, so the kill is theirs; null keeps the sender) except a trident or an ender pearl, which keep theirs.
     * The copy is marked grafted. True when it was sent; false (nothing changed) when the sender is gone, in another
     * level, or the shot will not copy. Call it from ProjectileImpactEvent (UniquenessBoon.deflects) and skip the hit.
     */
    public static boolean projectileBack(Projectile shot, Entity sender, @Nullable Entity newOwner) {
        if (shot == null || shot.isRemoved() || !(shot.level() instanceof ServerLevel sl)) return false;
        if (sender == null || !sender.isAlive() || sender.isRemoved() || sender.level() != sl) return false;
        Vec3 target = aimAt(sender);
        Vec3 from = shot.position();
        Vec3 toward = from.subtract(target);
        Vec3 way = toward.lengthSqr() > 1.0E-6 ? toward.normalize() : new Vec3(0, 1, 0);
        Vec3 exit = target.add(way.scale(EXIT_GAP + sender.getBbWidth() / 2));
        if (!sl.hasChunkAt(BlockPos.containing(exit))) return false;

        Projectile copy = copy(sl, shot);
        if (copy == null) return false;
        double speed = Math.clamp(shot.getDeltaMovement().length(), MIN_SPEED, MAX_SPEED);
        shot.discard();
        copy.getPersistentData().putBoolean(GRAFTED, true);
        if (newOwner != null && !KEEP_OWNER.contains(copy.getType())) copy.setOwner(newOwner);
        copy.setPos(exit.x, exit.y - copy.getBbHeight() / 2, exit.z);
        Vec3 aim = target.subtract(exit);
        copy.shoot(aim.x, aim.y, aim.z, (float) speed, 0f);
        copy.hurtMarked = true;
        return sl.addFreshEntity(copy);
    }

    /**
     * An exact copy of the shot with a new id (saved and loaded, as when a chunk unloads, so a potion keeps its potion
     * and an arrow its damage and pierce), not yet in the world. Null if this kind of shot will not copy.
     */
    public static @Nullable Projectile copy(ServerLevel sl, Projectile shot) {
        try {
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
            shot.saveWithoutId(saved);
            Entity made = shot.getType().create(sl, EntitySpawnReason.TRIGGERED);
            if (!(made instanceof Projectile copy)) {
                if (made != null) made.discard();
                return null;
            }
            copy.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), saved.buildResult()));
            copy.setUUID(UUID.randomUUID());
            return copy;
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.warn("Graft could not copy {}", shot.getType(), e);
            return null;
        }
    }

    /** Where to aim at someone: a little above the middle of their body. */
    public static Vec3 aimAt(Entity who) {
        return who.position().add(0, who.getBbHeight() * 0.6, 0);
    }

    // =========================
    // Blows
    // =========================

    /**
     * 'attacker' takes 'amount' as a thorns hit from 'victim' (the victim gets the credit; through the usual hurt
     * cooldown). False when it did not land, the attacker is gone, or a blow is already being sent back right now.
     * The caller then lets the victim take less (usually nothing) itself.
     */
    public static boolean blowBack(LivingEntity victim, LivingEntity attacker, float amount) {
        if (sending || amount <= 0 || attacker == victim || !attacker.isAlive() || attacker.isRemoved()
                || !(attacker.level() instanceof ServerLevel sl) || attacker.level() != victim.level()) return false;
        sending = true;
        try {
            return attacker.hurtServer(sl, sl.damageSources().thorns(victim), amount);
        } finally {
            sending = false;
        }
    }

    /** True for a hit that was itself sent back (a thorns hit): never send it back again. */
    public static boolean isSentBack(DamageSource source) {
        return sending || source.is(DamageTypes.THORNS);
    }

    /**
     * The one who made this attack, when it is a blow or shot aimed at someone: the attacking living thing (the
     * shooter for a shot), alive. Null for falls, fire, explosions, magic from nowhere, and hits already sent back.
     */
    public static @Nullable LivingEntity attackerOf(DamageSource source) {
        if (isSentBack(source) || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) return null;
        return source.getEntity() instanceof LivingEntity attacker && attacker.isAlive() ? attacker : null;
    }
}
