package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ties: what binds somebody to what is theirs, and to those on their side. For a seal on a connection, a curse of solitude, a blessing that
 * says "nobody takes this from you". For players and mobs, from any class:
 *
 *   Ties.keep(friend, 2400);          // nothing of theirs can be stolen, taken out of their hands, swapped, shared or possessed
 *   Ties.cut(caster, enemy, 600);     // no master, no servants, no pack: nobody helps it, and nobody fights because of it
 *   Ties.isKept(one)   Ties.isCut(one)   Ties.keepTicksLeft(one)   Ties.cutTicksLeft(one)
 *   Ties.release(one)                 // both over now
 *
 * AN ABILITY THAT TAKES SOMETHING asks once before it does, and says so when it may not:
 *   if (Ties.refuses(target, thief)) return refuse(thief, "Nothing of theirs can be taken.");      // never true for a friend of theirs
 * These ask already: StolenAbilities, Disarm, Confiscated, EffectSwap, DamageLink (both kinds), Parasite, and the thefts and exchanges of
 * the Error and Door Pathways.
 *
 * WHAT A CUT DOES. Nobody else can heal, shield or strengthen it, and it can do that for nobody (combat/Support). Pain it shares or passes on
 * stays with it. A servant that is cut off, and the servants of a master who is, no longer pick a target for the other's sake: only whoever
 * strikes them. Its pack lets go of the caster and their side until they are struck themselves. Milk (status/Cleansing) mends a cut.
 *
 * Saved with the entity. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Ties {

    /** How near its pack and its servants must be to notice (blocks). */
    public static final double REACH = 32;
    private static final String KEPT = "circle_of_inevitability_ties_kept", CUT = "circle_of_inevitability_ties_cut";

    /** Who is cut off from its pack now, and for whose sake. */
    private record Alone(LivingEntity one, @Nullable LivingEntity by) {}
    private static final Map<UUID, Alone> ALONE = new HashMap<>();

    static {
        Support.addBlocker((provider, receiver) -> isCut(provider) || isCut(receiver));
        Parasite.addHostImmunity(Ties::isKept);
        Disarm.addImmunity(Ties::isKept);
        net.lukario.circleofinevitability.combat.Confiscated.addImmunity(Ties::isKept);
        Cleansing.addListener(one -> mend(one));
    }

    private Ties() {}

    // ---------- what is theirs ----------

    /** Nothing of theirs can be taken for so long. A longer time stays. */
    public static void keep(LivingEntity one, int ticks) {
        if (one.level().isClientSide() || ticks <= 0) return;
        one.getPersistentData().putLong(KEPT, Math.max(one.getPersistentData().getLongOr(KEPT, 0), one.level().getGameTime() + ticks));
        if (DamageLink.redirectTarget(one) instanceof LivingEntity bears && !Spells.isFriend(one, bears)) DamageLink.clearRedirect(one);
        if (DamageLink.isShared(one)) DamageLink.unshare(one);
    }

    public static boolean isKept(@Nullable Entity one) { return keepTicksLeft(one) > 0; }

    public static int keepTicksLeft(@Nullable Entity one) { return left(one, KEPT); }

    /** This one's things are kept, and 'taker' (null: nobody in particular) is no friend of theirs. */
    public static boolean refuses(@Nullable LivingEntity one, @Nullable LivingEntity taker) {
        return isKept(one) && (taker == null || taker != one && !Spells.isFriend(one, taker));
    }

    // ---------- those on its side ----------

    /** Cut off from its master, its servants and its pack. 'by' (may be null): whom the pack forgets. */
    public static void cut(@Nullable LivingEntity by, LivingEntity one, int ticks) {
        if (!(one.level() instanceof ServerLevel sl) || ticks <= 0 || !one.isAlive()) return;
        one.getPersistentData().putLong(CUT, Math.max(one.getPersistentData().getLongOr(CUT, 0), sl.getGameTime() + ticks));
        ALONE.put(one.getUUID(), new Alone(one, by));
        DamageLink.clearRedirect(one);
        DamageLink.unshare(one);
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(REACH), Mob::isAlive)) {
            LivingEntity target = mob.getTarget();
            if (target == null || !stays(mob, target)) continue;
            LoseTrack.forget(mob, target);
            if (mob.getTarget() != null) mob.setTarget(null);
        }
    }

    public static boolean isCut(@Nullable Entity one) { return cutTicksLeft(one) > 0; }

    public static int cutTicksLeft(@Nullable Entity one) { return left(one, CUT); }

    /** The cut is over, the keeping is not. */
    public static void mend(LivingEntity one) {
        one.getPersistentData().remove(CUT);
        ALONE.remove(one.getUUID());
    }

    /** Both are over. */
    public static void release(LivingEntity one) {
        mend(one);
        one.getPersistentData().remove(KEPT);
    }

    // ---------- internals ----------

    private static int left(@Nullable Entity one, String what) {
        if (one == null) return 0;
        long until = one.getPersistentData().getLongOr(what, 0);
        return until == 0 ? 0 : (int) Math.max(0, until - one.level().getGameTime());
    }

    /** This one stays out of a fight with 'target', because what would bring it there is cut. */
    private static boolean stays(Mob mob, LivingEntity target) {
        if (mob.getLastHurtByMob() == target) return false;
        LivingEntity master = Organisations.masterOf(mob);
        if (master != null) return isCut(mob) || isCut(master);
        for (Alone alone : ALONE.values()) {
            if (alone.one == mob || alone.by == null || alone.one.level() != mob.level() || alone.one.distanceToSqr(mob) > REACH * REACH) continue;
            if ((target == alone.by || Spells.isFriend(alone.by, target)) && alone.one instanceof Mob lead && MobSpells.isFriend(lead, mob)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static boolean onTiesTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() == null || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return false;
        if (!ALONE.isEmpty()) ALONE.values().removeIf(alone -> !alone.one.isAlive() || alone.one.isRemoved() || !isCut(alone.one));
        return !ALONE.isEmpty() && stays(mob, event.getNewTarget());
    }

    @SubscribeEvent
    public static void onTiesServerStopped(ServerStoppedEvent event) { ALONE.clear(); }
}
