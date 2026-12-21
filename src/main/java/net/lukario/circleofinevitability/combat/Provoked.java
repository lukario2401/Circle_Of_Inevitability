package net.lukario.circleofinevitability.combat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Who struck a creature, and when, one time for each striker. For "it will not attack you unless you strike first"
 * powers (a pacifying aura, subjects that kneel, a truce): record the strike in a struck() or hurt hook, and ask
 * within(...) with your own window when the creature is about to pick you as its target.
 *
 *   Provoked.by(victim, player);                          // the player struck it just now
 *   Provoked.spread(victim, player, 8);                   // its kind within 8 blocks saw it: they are provoked too
 *   if (!Provoked.within(mob, player, 20 * 60)) ...       // not struck by them in the last minute: it stays calm
 *   Provoked.forgive(mob, player)                         // a truce: as if never struck
 *
 * Saved with the creature (its persistent data), so it outlasts a restart. Each striker has their own time: one
 * player striking a creature never provokes it against another. A creature keeps the last MAX_STRIKERS strikers.
 */
public final class Provoked {
    /** The compound in a creature's persistent data: striker UUID to the game time of their last strike. */
    public static final String TAG = "circle_of_inevitability_provoked";
    /** The most strikers one creature remembers; the oldest is forgotten first. */
    public static final int MAX_STRIKERS = 8;

    private Provoked() {}

    /** 'who' struck 'creature' now. */
    public static void by(LivingEntity creature, Entity who) {
        if (creature == null || who == null || creature == who) return;
        CompoundTag data = creature.getPersistentData();
        CompoundTag strikes = data.getCompoundOrEmpty(TAG).copy();
        strikes.putLong(who.getUUID().toString(), creature.level().getGameTime());
        trim(strikes);
        data.put(TAG, strikes);
    }

    /** The game time 'who' last struck 'creature', or Long.MIN_VALUE when they never did (or were forgiven). */
    public static long lastBy(LivingEntity creature, Entity who) {
        if (creature == null || who == null) return Long.MIN_VALUE;
        return creature.getPersistentData().getCompoundOrEmpty(TAG).getLongOr(who.getUUID().toString(), Long.MIN_VALUE);
    }

    /** True when 'who' struck 'creature' within the last 'ticks'. */
    public static boolean within(LivingEntity creature, Entity who, int ticks) {
        long last = lastBy(creature, who);
        return last != Long.MIN_VALUE && creature.level().getGameTime() - last <= ticks;
    }

    /** Ticks since 'who' last struck 'creature', or Long.MAX_VALUE when never. */
    public static long since(LivingEntity creature, Entity who) {
        long last = lastBy(creature, who);
        return last == Long.MIN_VALUE ? Long.MAX_VALUE : creature.level().getGameTime() - last;
    }

    /**
     * Its own kind (same entity type) within 'radius' of 'creature' saw the strike: they are provoked by 'who' too.
     * Returns how many others were provoked (not counting 'creature').
     */
    public static int spread(LivingEntity creature, Entity who, double radius) {
        if (creature == null || who == null || radius <= 0) return 0;
        List<LivingEntity> kin = creature.level().getEntitiesOfClass(LivingEntity.class, creature.getBoundingBox().inflate(radius),
                e -> e != creature && e != who && e.isAlive() && e.getType() == creature.getType()
                        && e.distanceToSqr(creature) <= radius * radius);
        for (LivingEntity one : kin) by(one, who);
        return kin.size();
    }

    /** As if 'who' never struck 'creature'. */
    public static void forgive(LivingEntity creature, Entity who) {
        if (creature == null || who == null) return;
        CompoundTag data = creature.getPersistentData();
        if (!data.contains(TAG)) return;
        CompoundTag strikes = data.getCompoundOrEmpty(TAG).copy();
        strikes.remove(who.getUUID().toString());
        if (strikes.isEmpty()) data.remove(TAG);
        else data.put(TAG, strikes);
    }

    /** Forgets everyone who struck it. */
    public static void forgiveAll(LivingEntity creature) {
        if (creature != null) creature.getPersistentData().remove(TAG);
    }

    private static void trim(CompoundTag strikes) {
        while (strikes.size() > MAX_STRIKERS) {
            String oldest = null;
            long at = Long.MAX_VALUE;
            for (String key : new ArrayList<>(strikes.keySet())) {
                long t = strikes.getLongOr(key, Long.MIN_VALUE);
                if (t < at) {
                    at = t;
                    oldest = key;
                }
            }
            if (oldest == null) return;
            strikes.remove(oldest);
        }
    }
}
