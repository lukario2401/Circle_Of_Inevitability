package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Guilt: an accusation one entity (the accuser, usually a Chaos Mist holder) has laid on another, in stacks
 * (ChaosMistTuning.GUILT_MAX_STACKS, 3). The Chaos Mist's Accusation puts it on whatever hits its holder; other parts
 * read it (part 3: Overseer's barrier marks the attacker; part 8: two guilty mobs are brokered for free; part 9: the
 * mark over their heads). It is a shared helper: any power may accuse, and docs/SPELL_KIT.md ("Guilt") shows it.
 *
 *   int now = Guilt.mark(attacker, player);          // one more stack of guilt toward 'player', 3 at most
 *   Guilt.mark(attacker, player, 2);                 // two at once
 *   int s = Guilt.stacks(target, player);            // how guilty it is toward this player (0 = innocent)
 *   int s = Guilt.stacks(target);                    // toward anyone: the highest any accuser holds
 *   Guilt.isGuilty(target, player)
 *   Guilt.spend(target, player, 1);                  // one stack paid off (a backfire, a shifted hit)
 *   Guilt.clear(target, player);  Guilt.clear(target);
 *   List<LivingEntity> g = Guilt.guiltyAround(player, sl, player.position(), 12);   // most guilty first
 *   LivingEntity worst = Guilt.mostGuilty(g, player, player);                       // ties: nearest to 'player'
 *   UUID who = Guilt.chiefAccuser(target);           // the accuser it is most guilty toward (null: innocent)
 *   Guilt.onChange((target, accuser, before, after) -> ...);   // a stack gained or lost by a call above
 *   Guilt.age(target, 20 * 20);                      // as if 20 s had passed (one stack fewer)
 *
 * Expiry: every mark makes all of that accuser's stacks fresh again; without a new mark one stack wears off every
 * ChaosMistTuning.GUILT_DROP_SECONDS (20 s), so 3 stacks are gone a minute after the last accusation. Nothing ticks:
 * the time of the last mark is written down and the count worked out when read (as status/Marks does), so wearing off
 * calls no listener.
 *
 * Saved with the entity (its persistent data), one entry per accuser, so two holders never share a mob's guilt.
 */
public final class Guilt {

    private static final String TAG = "circle_of_inevitability_chaos_mist_guilt";   // accuser UUID -> {Count, Since}
    private static final String COUNT = "Count";
    private static final String SINCE = "Since";

    /** A stack gained or lost through mark / spend / clear (not by wearing off). */
    @FunctionalInterface
    public interface Change {
        void changed(LivingEntity target, UUID accuser, int before, int after);
    }

    private static final List<Change> LISTENERS = new CopyOnWriteArrayList<>();

    private Guilt() {}

    /** Once, in a static block or ChaosMistWiring.connect(). */
    public static void onChange(Change listener) {
        LISTENERS.add(listener);
    }

    /** Takes a listener off again (a game test's own). */
    public static void offChange(Change listener) {
        LISTENERS.remove(listener);
    }

    /** The top a mark can reach (ChaosMistTuning.GUILT_MAX_STACKS, at least 1). */
    public static int maxStacks() {
        return Math.max(1, ChaosMistTuning.GUILT_MAX_STACKS);
    }

    /** Ticks for one stack to wear off without a new mark (ChaosMistTuning.GUILT_DROP_SECONDS, at least 1 tick). */
    public static int dropTicks() {
        return Math.max(1, ChaosMistTuning.GUILT_DROP_SECONDS * 20);
    }

    // =========================
    // Marking
    // =========================

    /** One more stack of guilt toward 'by', maxStacks() at most. Returns the stacks now (0 when nothing could be marked). */
    public static int mark(LivingEntity target, @Nullable Entity by) {
        return mark(target, by, 1);
    }

    /** 'amount' more stacks toward 'by' (negative takes some off), maxStacks() at most. Returns the stacks now. */
    public static int mark(LivingEntity target, @Nullable Entity by, int amount) {
        if (target == null || by == null || target == by || target.level().isClientSide()) return 0;
        return set(target, by.getUUID(), stacks(target, by.getUUID()) + amount);
    }

    /** Takes 'amount' stacks toward 'by' off (a debt paid). Returns the stacks left. */
    public static int spend(LivingEntity target, @Nullable Entity by, int amount) {
        if (target == null || by == null || amount <= 0) return by == null ? 0 : stacks(target, by);
        return set(target, by.getUUID(), stacks(target, by.getUUID()) - amount);
    }

    /** No more guilt toward 'by'. */
    public static void clear(LivingEntity target, @Nullable Entity by) {
        if (target == null || by == null) return;
        set(target, by.getUUID(), 0);
    }

    /** No more guilt toward anyone. */
    public static void clear(LivingEntity target) {
        if (target == null || target.level().isClientSide()) return;
        CompoundTag all = target.getPersistentData().getCompoundOrEmpty(TAG);
        for (String key : Set.copyOf(all.keySet())) {
            UUID accuser = parse(key);
            if (accuser != null) set(target, accuser, 0);
        }
        target.getPersistentData().remove(TAG);
    }

    /** Sets the stacks toward 'accuser' (clamped 0..maxStacks), fresh from now. Returns them. */
    public static int set(LivingEntity target, UUID accuser, int stacks) {
        if (target == null || accuser == null || target.level().isClientSide()) return 0;
        int before = stacks(target, accuser);
        int now = Math.clamp(stacks, 0, maxStacks());
        CompoundTag data = target.getPersistentData();
        if (now <= 0) {
            if (data.contains(TAG)) {
                CompoundTag all = data.getCompoundOrEmpty(TAG);
                all.remove(accuser.toString());
                if (all.isEmpty()) data.remove(TAG);
            }
        } else {
            if (!data.contains(TAG)) data.put(TAG, new CompoundTag());
            CompoundTag all = data.getCompoundOrEmpty(TAG);
            forgetWornOff(target, all);
            CompoundTag entry = new CompoundTag();
            entry.putInt(COUNT, now);
            entry.putLong(SINCE, target.level().getGameTime());
            all.put(accuser.toString(), entry);
        }
        if (before != now) {
            for (Change listener : LISTENERS) listener.changed(target, accuser, before, now);
        }
        return now;
    }

    // =========================
    // Reading
    // =========================

    /** How guilty 'target' is toward 'by' right now (0 = not at all). */
    public static int stacks(@Nullable Entity target, @Nullable Entity by) {
        return target == null || by == null ? 0 : stacks(target, by.getUUID());
    }

    /** How guilty 'target' is toward the accuser with this UUID right now. */
    public static int stacks(@Nullable Entity target, @Nullable UUID accuser) {
        if (target == null || accuser == null) return 0;
        CompoundTag all = target.getPersistentData().getCompoundOrEmpty(TAG);
        if (all.isEmpty()) return 0;
        return count(target, all.getCompoundOrEmpty(accuser.toString()));
    }

    /** The highest stacks any accuser holds on 'target' (0 = innocent of everything). */
    public static int stacks(@Nullable Entity target) {
        if (target == null) return 0;
        CompoundTag all = target.getPersistentData().getCompoundOrEmpty(TAG);
        int best = 0;
        for (String key : all.keySet()) best = Math.max(best, count(target, all.getCompoundOrEmpty(key)));
        return best;
    }

    public static boolean isGuilty(@Nullable Entity target, @Nullable Entity by) {
        return stacks(target, by) > 0;
    }

    public static boolean isGuilty(@Nullable Entity target) {
        return stacks(target) > 0;
    }

    /** Every accuser 'target' is still guilty toward. */
    public static List<UUID> accusers(@Nullable Entity target) {
        List<UUID> out = new ArrayList<>();
        if (target == null) return out;
        CompoundTag all = target.getPersistentData().getCompoundOrEmpty(TAG);
        for (String key : all.keySet()) {
            UUID accuser = parse(key);
            if (accuser != null && count(target, all.getCompoundOrEmpty(key)) > 0) out.add(accuser);
        }
        return out;
    }

    /** The accuser 'target' is most guilty toward (the first on a tie), or null when it is innocent. */
    public static @Nullable UUID chiefAccuser(@Nullable Entity target) {
        UUID best = null;
        int most = 0;
        for (UUID accuser : accusers(target)) {
            int s = stacks(target, accuser);
            if (s > most) {
                most = s;
                best = accuser;
            }
        }
        return best;
    }

    /** That accuser as a player online in the target's world, or null. */
    public static @Nullable ServerPlayer chiefAccuserPlayer(@Nullable Entity target) {
        UUID id = chiefAccuser(target);
        if (id == null || !(target.level() instanceof ServerLevel sl)) return null;
        return sl.getServer().getPlayerList().getPlayer(id);
    }

    /** Ticks until 'target' loses its next stack toward 'by' (0 = it has none). */
    public static int ticksToNextDrop(@Nullable Entity target, @Nullable Entity by) {
        if (stacks(target, by) <= 0) return 0;
        CompoundTag entry = target.getPersistentData().getCompoundOrEmpty(TAG).getCompoundOrEmpty(by.getUUID().toString());
        long passed = Math.max(0L, target.level().getGameTime() - entry.getLongOr(SINCE, 0L));
        int every = dropTicks();
        return (int) (every - passed % every);
    }

    /** Ticks until all of 'target's guilt toward 'by' is gone, if nobody accuses it again (0 = none). */
    public static int ticksLeft(@Nullable Entity target, @Nullable Entity by) {
        int s = stacks(target, by);
        if (s <= 0) return 0;
        return ticksToNextDrop(target, by) + (s - 1) * dropTicks();
    }

    /**
     * Moves every accuser's last mark 'ticks' into the past, so the stacks wear off as if that time had passed
     * (a time power, or a game test). Calls no listener.
     */
    public static void age(@Nullable Entity target, int ticks) {
        if (target == null || ticks <= 0) return;
        CompoundTag all = target.getPersistentData().getCompoundOrEmpty(TAG);
        for (String key : Set.copyOf(all.keySet())) {
            CompoundTag entry = all.getCompoundOrEmpty(key);
            entry.putLong(SINCE, entry.getLongOr(SINCE, 0L) - ticks);
        }
        forgetWornOff(target, all);
        if (all.isEmpty()) target.getPersistentData().remove(TAG);
    }

    // =========================
    // Finding the guilty
    // =========================

    /** Every live entity guilty toward 'by' with its feet within 'radius' of 'center' ('by' never), most guilty first. */
    public static List<LivingEntity> guiltyAround(Entity by, ServerLevel sl, Vec3 center, double radius) {
        double r2 = radius * radius;
        List<LivingEntity> found = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                e -> e != by && e.isAlive() && e.distanceToSqr(center) <= r2 && isGuilty(e, by)));
        found.sort((a, b) -> {
            int byStacks = Integer.compare(stacks(b, by), stacks(a, by));
            return byStacks != 0 ? byStacks : Double.compare(a.distanceToSqr(center), b.distanceToSqr(center));
        });
        return found;
    }

    /** The most guilty toward 'by' among these (ties: the nearest to 'near'), or null when none is guilty. */
    public static <T extends LivingEntity> @Nullable T mostGuilty(Collection<T> among, Entity by, Entity near) {
        T best = null;
        int most = 0;
        double bestDist = Double.MAX_VALUE;
        for (T e : among) {
            int s = stacks(e, by);
            if (s <= 0) continue;
            double d = e.distanceToSqr(near);
            if (s > most || (s == most && d < bestDist)) {
                best = e;
                most = s;
                bestDist = d;
            }
        }
        return best;
    }

    // =========================
    // Internals
    // =========================

    private static int count(Entity target, CompoundTag entry) {
        if (entry.isEmpty()) return 0;
        long now = target.level().getGameTime();
        long dropped = Math.max(0L, now - entry.getLongOr(SINCE, now)) / dropTicks();
        return (int) Math.clamp(entry.getIntOr(COUNT, 0) - dropped, 0, maxStacks());
    }

    private static void forgetWornOff(Entity target, CompoundTag all) {
        for (String key : Set.copyOf(all.keySet())) {
            if (count(target, all.getCompoundOrEmpty(key)) <= 0) all.remove(key);
        }
    }

    private static @Nullable UUID parse(String key) {
        try {
            return UUID.fromString(key);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
