package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Pallor: the color drains out of something, a level at a time (1 to MAX_LEVEL). For a world devoid of color, a pale
 * flame, a seal that eats the light. Works from any class/ability, on players and mobs:
 *
 *   Pallor.apply(enemy, 2, 100);            // at least level 2 for 5 seconds
 *   Pallor.gather(enemy, 1, 3, 100);        // one level more, but not past 3 by this (a slow drain)
 *   Pallor.level(entity)   Pallor.ticksLeft(entity)   Pallor.isDeadColor(entity)   Pallor.end(target)
 *   Pallor.addImmunity(entity -> ...)       // some cannot be drained
 *   Pallor.addListener(...)                 // the level changed / it went dead color / it ended: the look
 *
 * Each level slows SLOW_PER_LEVEL, makes it deal CUT_PER_LEVEL less (status/Enfeebled) and makes a player's casts cost
 * COST_PER_LEVEL more (Spells.addCostScale). At MAX_LEVEL it is dead color: held completely for DEAD_TICKS, then it
 * falls back to AFTER_DEAD. Putting it on again keeps the higher level and the later end. Saved with the entity.
 * The Death Pathway's Pale-White Flame, Nation of the Dead, Pale World, Feather Seal and Sovereign of Spirits.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Pallor {

    public static int MAX_LEVEL = 5;
    public static double SLOW_PER_LEVEL = 0.10;
    public static float CUT_PER_LEVEL = 0.08f;
    public static float COST_PER_LEVEL = 0.10f;
    /** Dead color: held this long, then back to AFTER_DEAD. */
    public static int DEAD_TICKS = 30;
    public static int AFTER_DEAD = 2;

    public interface Listener {
        /** It was put on or deepened (it is still pale): its level and the ticks left. */
        default void changed(LivingEntity entity, int level, int ticks) {}

        /** It reached dead color, held for 'ticks'. */
        default void dead(LivingEntity entity, int ticks) {}

        /** It is not pale any more. */
        default void ended(LivingEntity entity) {}
    }

    private static final String TAG = "circle_of_inevitability_pallor";     // {Level, Until, Dead}
    private static final String LEVEL = "Level";
    private static final String UNTIL = "Until";
    private static final String DEAD = "Dead";
    private static final String ENFEEBLED = "pallor";
    private static final String HOLD = "circle_of_inevitability_pallor";
    private static final Identifier SLOW = Physique.id("pallor_slow");

    private static final List<Predicate<LivingEntity>> IMMUNE = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();

    static {
        Spells.addCostScale(player -> 1f + COST_PER_LEVEL * level(player));
    }

    private Pallor() {}

    // =========================
    // API
    // =========================

    /** At least 'level' (1..MAX_LEVEL) for at least 'ticks'. Never lowers the level or shortens what is there. */
    public static void apply(LivingEntity target, int level, int ticks) {
        if (target.level().isClientSide() || ticks <= 0 || level <= 0 || !target.isAlive() || isImmune(target)) return;
        CompoundTag tag = target.getPersistentData().getCompoundOrEmpty(TAG);
        long now = target.level().getGameTime();
        boolean running = tag.getLongOr(UNTIL, 0L) > now;
        int had = running ? tag.getIntOr(LEVEL, 0) : 0;
        int newLevel = Math.min(MAX_LEVEL, Math.max(had, level));
        tag.putInt(LEVEL, newLevel);
        tag.putLong(UNTIL, Math.max(now + ticks, running ? tag.getLongOr(UNTIL, 0L) : 0L));
        boolean deadNow = newLevel >= MAX_LEVEL && had < MAX_LEVEL;
        if (deadNow) tag.putLong(DEAD, now + DEAD_TICKS);
        target.getPersistentData().put(TAG, tag);
        update(target);
        if (deadNow) {
            Root.applyOwned(target, HOLD, DEAD_TICKS, RootRestriction.EVERYTHING);
            for (Listener listener : LISTENERS) listener.dead(target, DEAD_TICKS);
        } else {
            for (Listener listener : LISTENERS) listener.changed(target, newLevel, ticksLeft(target));
        }
    }

    /** 'by' levels more (for at least 'ticks'), but this never takes it past 'upTo'. Returns the level now. */
    public static int gather(LivingEntity target, int by, int upTo, int ticks) {
        int had = level(target);
        int wanted = Math.min(Math.min(MAX_LEVEL, upTo), had + by);
        apply(target, Math.max(had, wanted), ticks);
        return level(target);
    }

    public static int level(Entity entity) {
        if (entity == null || !entity.getPersistentData().contains(TAG)) return 0;
        CompoundTag tag = entity.getPersistentData().getCompoundOrEmpty(TAG);
        return tag.getLongOr(UNTIL, 0L) > entity.level().getGameTime() ? tag.getIntOr(LEVEL, 0) : 0;
    }

    public static boolean isPale(Entity entity) {
        return level(entity) > 0;
    }

    /** True while it is held at dead color. */
    public static boolean isDeadColor(Entity entity) {
        return level(entity) >= MAX_LEVEL;
    }

    public static int ticksLeft(Entity entity) {
        if (entity == null || !entity.getPersistentData().contains(TAG)) return 0;
        long until = entity.getPersistentData().getCompoundOrEmpty(TAG).getLongOr(UNTIL, 0L);
        return (int) Math.max(0, until - entity.level().getGameTime());
    }

    public static void end(LivingEntity target) {
        if (!target.getPersistentData().contains(TAG)) return;
        target.getPersistentData().remove(TAG);
        update(target);
        Root.removeOwned(target, HOLD);
        for (Listener listener : LISTENERS) listener.ended(target);
    }

    public static void addImmunity(Predicate<LivingEntity> immune) {
        IMMUNE.add(immune);
    }

    public static boolean isImmune(LivingEntity entity) {
        for (Predicate<LivingEntity> rule : IMMUNE) if (rule.test(entity)) return true;
        return false;
    }

    /** Once, in a static block: the look of it. */
    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Internals
    // =========================

    private static void update(LivingEntity entity) {
        CompoundTag tag = entity.getPersistentData().getCompoundOrEmpty(TAG);
        long now = entity.level().getGameTime();
        int level = level(entity);
        if (level > 0 && isImmune(entity)) level = 0;
        if (level >= MAX_LEVEL && tag.getLongOr(DEAD, 0L) <= now) {               // dead color passes
            level = AFTER_DEAD;
            tag.putInt(LEVEL, level);
            tag.remove(DEAD);
            entity.getPersistentData().put(TAG, tag);
            Root.removeOwned(entity, HOLD);
            for (Listener listener : LISTENERS) listener.changed(entity, level, ticksLeft(entity));
        }
        boolean had = entity.getPersistentData().contains(TAG);
        if (level == 0) entity.getPersistentData().remove(TAG);
        Physique.keep(entity, Attributes.MOVEMENT_SPEED, SLOW, -SLOW_PER_LEVEL * level,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, level > 0);
        Enfeebled.remove(entity, ENFEEBLED);
        if (level > 0) {
            Enfeebled.apply(entity, ENFEEBLED, CUT_PER_LEVEL * level, Math.max(1, ticksLeft(entity)));
        } else if (had) {
            Root.removeOwned(entity, HOLD);
            for (Listener listener : LISTENERS) listener.ended(entity);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onPallorLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || entity.tickCount % 5 != 0) return;
        if (entity.getPersistentData().contains(TAG) || Physique.has(entity, Attributes.MOVEMENT_SPEED, SLOW)) update(entity);
    }

    @SubscribeEvent
    public static void onPallorDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) end(event.getEntity());
    }
}
