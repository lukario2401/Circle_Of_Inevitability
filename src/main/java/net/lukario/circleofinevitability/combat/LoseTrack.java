package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Mobs losing track of someone: forgetting them, counting how long they have been out of sight, and a short window in
 * which a mob that forgot them will not pick them again. Shared by every "they lose you" power (the Fool's Faceless,
 * Gray Fog, a hiding spell...). docs/HELPERS.md has the short version.
 *
 *   for (Mob mob : LoseTrack.chasing(player, 48)) {
 *       if (LoseTrack.countUnseen(player, mob) < 3) continue;          // once a second: 3 s out of its sight
 *       LoseTrack.forget(mob, player);                                 // it stops chasing
 *       LoseTrack.ignore(mob, player, 20 * 10, 3);                     // and for 10 s does not know them (unless within 3 blocks)
 *   }
 *   LoseTrack.keepUnseen(player, chasing);                             // forget the counters of mobs no longer chasing
 *
 * The ignore window is kept here, so nothing else has to refuse the target: a mob that tries to pick an ignored target
 * is stopped (LivingChangeTargetEvent). It ends early when the target hurts that mob, or (if given) when the target
 * comes within 'recognizeWithin' blocks in its sight. Server side only.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LoseTrack {
    /** Ignore windows kept per mob before old ones are swept out (mobs that unloaded leave theirs behind). */
    private static final int SWEEP_ABOVE = 512;

    /** Seconds out of sight, per target, per mob chasing it. */
    private static final PlayerMap<Map<UUID, Integer>> UNSEEN =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    /** One ignore window: until this game time, and recognized again within this distance (0: never). */
    private record Ignore(long until, double recognizeWithin) {}

    /** Ignore windows, per mob, per target. Forgotten when the mob dies. */
    private static final PlayerMap<Map<UUID, Ignore>> IGNORING = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    private LoseTrack() {}

    // =========================
    // Who chases whom
    // =========================

    /** True when 'mob' has 'target' as its target: its goal target, or the attack target its brain remembers. */
    public static boolean isTargeting(Mob mob, LivingEntity target) {
        if (mob.getTarget() == target) return true;
        var brain = mob.getBrain();
        return brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == target;
    }

    /** Every living mob within 'radius' of 'target' that has it as its target, nearest first. */
    public static List<Mob> chasing(LivingEntity target, double radius) {
        if (!(target.level() instanceof ServerLevel level)) return List.of();
        List<Mob> found = new ArrayList<>(level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob != target && mob.distanceToSqr(target) <= radius * radius && isTargeting(mob, target)));
        found.sort(java.util.Comparator.comparingDouble(mob -> mob.distanceToSqr(target)));
        return found;
    }

    // =========================
    // Out of sight
    // =========================

    /**
     * Call once a second per mob: one more second when 'mob' cannot see 'target' now, back to 0 when it can. Returns the
     * seconds it has gone without seeing them.
     */
    public static int countUnseen(LivingEntity target, Mob mob) {
        Map<UUID, Integer> counts = UNSEEN.computeIfAbsent(target.getUUID(), id -> new HashMap<>());
        int seconds = mob.hasLineOfSight(target) ? 0 : counts.getOrDefault(mob.getUUID(), 0) + 1;
        counts.put(mob.getUUID(), seconds);
        return seconds;
    }

    /** The seconds 'mob' has gone without seeing 'target' (as last counted), 0 if it was never counted. */
    public static int unseenSeconds(LivingEntity target, Mob mob) {
        Map<UUID, Integer> counts = UNSEEN.get(target.getUUID());
        return counts == null ? 0 : counts.getOrDefault(mob.getUUID(), 0);
    }

    /** Keeps the counters of these mobs only (call with the mobs still chasing, so stale counters go). */
    public static void keepUnseen(LivingEntity target, Collection<? extends Entity> stillCounted) {
        Map<UUID, Integer> counts = UNSEEN.get(target.getUUID());
        if (counts == null) return;
        Set<UUID> keep = new HashSet<>();
        for (Entity each : stillCounted) keep.add(each.getUUID());
        counts.keySet().retainAll(keep);
        if (counts.isEmpty()) UNSEEN.remove(target.getUUID());
    }

    /** Forgets every out-of-sight counter kept for 'target'. */
    public static void resetUnseen(LivingEntity target) {
        UNSEEN.remove(target.getUUID());
    }

    // =========================
    // Forgetting
    // =========================

    /**
     * 'mob' forgets 'target': no target, no attack or anger memory of them, a neutral mob calms down, and it stops
     * walking the path it had (towards them). Its out-of-sight counter for them starts over. Nothing if it was chasing
     * someone else.
     */
    public static void forget(Mob mob, LivingEntity target) {
        boolean wasChasing = isTargeting(mob, target);
        if (mob.getTarget() == target) mob.setTarget(null);
        var brain = mob.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == target)
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        if (brain.hasMemoryValue(MemoryModuleType.ANGRY_AT)
                && target.getUUID().equals(brain.getMemory(MemoryModuleType.ANGRY_AT).orElse(null)))
            brain.eraseMemory(MemoryModuleType.ANGRY_AT);
        if (wasChasing && mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
        if (mob.getLastHurtByMob() == target) mob.setLastHurtByMob(null);
        if (wasChasing) mob.getNavigation().stop();
        Map<UUID, Integer> counts = UNSEEN.get(target.getUUID());
        if (counts != null) counts.remove(mob.getUUID());
    }

    // =========================
    // Not knowing them for a while
    // =========================

    /**
     * For 'ticks', 'mob' will not pick 'target' as its target. It ends early when the target hurts it, or (when
     * 'recognizeWithin' is above 0) when the mob sees the target within that many blocks.
     */
    public static void ignore(Mob mob, LivingEntity target, int ticks, double recognizeWithin) {
        if (IGNORING.size() > SWEEP_ABOVE) sweep(mob.level().getGameTime());
        IGNORING.computeIfAbsent(mob.getUUID(), id -> new HashMap<>())
                .put(target.getUUID(), new Ignore(mob.level().getGameTime() + Math.max(0, ticks), Math.max(0, recognizeWithin)));
    }

    /** True while 'mob' does not know 'target' (an ignore window that has not ended). */
    public static boolean ignoring(Mob mob, LivingEntity target) {
        Map<UUID, Ignore> windows = IGNORING.get(mob.getUUID());
        if (windows == null) return false;
        Ignore window = windows.get(target.getUUID());
        if (window == null) return false;
        if (mob.level().getGameTime() >= window.until()) {
            stopIgnoring(mob, target);
            return false;
        }
        return true;
    }

    /** Ends the ignore window of 'mob' for 'target' at once. */
    public static void stopIgnoring(Mob mob, LivingEntity target) {
        Map<UUID, Ignore> windows = IGNORING.get(mob.getUUID());
        if (windows == null) return;
        windows.remove(target.getUUID());
        if (windows.isEmpty()) IGNORING.remove(mob.getUUID());
    }

    private static void sweep(long now) {
        IGNORING.values().forEach(windows -> windows.values().removeIf(window -> window.until() <= now));
        IGNORING.values().removeIf(Map::isEmpty);
    }

    /** True when the target has come close enough, in the mob's sight, to be recognized (ending the window). */
    private static boolean recognizes(Mob mob, LivingEntity target) {
        Map<UUID, Ignore> windows = IGNORING.get(mob.getUUID());
        Ignore window = windows == null ? null : windows.get(target.getUUID());
        if (window == null || window.recognizeWithin() <= 0) return false;
        double within = window.recognizeWithin();
        return mob.distanceToSqr(target) <= within * within && mob.hasLineOfSight(target);
    }

    // =========================
    // Events
    // =========================

    /** A mob in an ignore window cannot pick that target (unless it recognizes them, which ends the window). */
    @SubscribeEvent
    public static boolean onLoseTrackTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || event.getNewTarget() == null) return false;
        LivingEntity target = event.getNewTarget();
        if (!ignoring(mob, target)) return false;
        if (recognizes(mob, target)) {
            stopIgnoring(mob, target);
            return false;
        }
        return true;
    }

    /** Hurting a mob ends its ignore window for you: it knows who hit it. */
    @SubscribeEvent
    public static void onLoseTrackHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        stopIgnoring(mob, attacker);
    }
}
