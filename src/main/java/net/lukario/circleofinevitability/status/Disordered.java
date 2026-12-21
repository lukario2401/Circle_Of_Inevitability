package net.lukario.circleofinevitability.status;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Disordered: an entity's mind (or power) is in disorder for a while. The mark itself does nothing; the power that lays
 * it decides what disorder means (the Chaos Mist turns a disordered mob on its neighbour, makes its blows go wide, trips
 * it, scrambles its powers more easily and makes it burst into mist when it dies). Any power may read it: "is it in
 * disorder?", "who sowed it?", "what kind?". Works on players and mobs, from any class:
 *
 *   Disordered.apply(target, by, 80, "turned")      // 4 s of disorder sown by 'by', of the kind "turned"; true if laid
 *   Disordered.isDisordered(e)    Disordered.ticksLeft(e)    Disordered.kind(e)    Disordered.sower(e)
 *   Disordered.clear(e)
 *   Disordered.onApply((target, by, ticks, kind) -> ...)   // every disorder laid (looks, sounds, other powers)
 *   Disordered.addImmunity(e -> ...)                       // a mind no chaos reaches
 *
 * Laying it again keeps the longer time and takes the newest kind and sower. Nothing ticks: the end time is written
 * down and read (as Vulnerable does). Saved with the entity. The guide: docs/SPELL_KIT.md ("Disordered").
 */
public final class Disordered {

    private static final String TAG = "circle_of_inevitability_disordered";    // {Until, Kind, By}
    private static final String UNTIL = "Until";
    private static final String KIND = "Kind";
    private static final String BY = "By";

    /** A disorder that was laid. */
    @FunctionalInterface
    public interface Listener {
        void laid(LivingEntity target, @Nullable Entity by, int ticks, String kind);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<LivingEntity>> IMMUNE = new CopyOnWriteArrayList<>();

    private Disordered() {}

    // =========================
    // API
    // =========================

    /** 'target' is in disorder for 'ticks' (the longer of this and what it had). False: immune, dead, client side. */
    public static boolean apply(LivingEntity target, @Nullable Entity by, int ticks, String kind) {
        if (target == null || target.level().isClientSide() || ticks <= 0 || !target.isAlive() || isImmune(target)) return false;
        long now = target.level().getGameTime();
        long until = Math.max(now + ticks, isDisordered(target) ? until(target) : 0L);
        CompoundTag tag = new CompoundTag();
        tag.putLong(UNTIL, until);
        tag.putString(KIND, kind == null ? "" : kind);
        if (by != null) tag.putString(BY, by.getUUID().toString());
        target.getPersistentData().put(TAG, tag);
        for (Listener l : LISTENERS) l.laid(target, by, ticks, kind == null ? "" : kind);
        return true;
    }

    public static boolean isDisordered(@Nullable Entity entity) {
        return ticksLeft(entity) > 0;
    }

    /** Ticks of disorder left (0 = none). */
    public static int ticksLeft(@Nullable Entity entity) {
        if (entity == null || !entity.getPersistentData().contains(TAG)) return 0;
        long left = until(entity) - entity.level().getGameTime();
        return left <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, left);
    }

    /** The kind of the disorder it is in now ("" when none). */
    public static String kind(@Nullable Entity entity) {
        if (!isDisordered(entity)) return "";
        return entity.getPersistentData().getCompoundOrEmpty(TAG).getStringOr(KIND, "");
    }

    /** Who sowed the disorder it is in now (null when none, or nobody). */
    public static @Nullable UUID sower(@Nullable Entity entity) {
        if (!isDisordered(entity)) return null;
        String id = entity.getPersistentData().getCompoundOrEmpty(TAG).getStringOr(BY, "");
        if (id.isEmpty()) return null;
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** True when 'by' sowed the disorder it is in now. */
    public static boolean sownBy(@Nullable Entity entity, @Nullable Entity by) {
        UUID who = sower(entity);
        return who != null && by != null && who.equals(by.getUUID());
    }

    /** No more disorder. */
    public static void clear(@Nullable Entity entity) {
        if (entity != null) entity.getPersistentData().remove(TAG);
    }

    /** Once, in a static block or a Uniqueness's wiring. */
    public static void onApply(Listener listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    /** Takes a listener off again (a game test's own). */
    public static void offApply(Listener listener) {
        LISTENERS.remove(listener);
    }

    /** Some cannot be disordered (a mind no chaos reaches). */
    public static void addImmunity(Predicate<LivingEntity> immune) {
        if (immune != null) IMMUNE.add(immune);
    }

    public static boolean isImmune(LivingEntity entity) {
        for (Predicate<LivingEntity> rule : IMMUNE) if (rule.test(entity)) return true;
        return false;
    }

    private static long until(Entity entity) {
        return entity.getPersistentData().getCompoundOrEmpty(TAG).getLongOr(UNTIL, 0L);
    }
}
