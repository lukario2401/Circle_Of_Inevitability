package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.SparingWither;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rewind: what happened to an entity in the last few seconds can be undone. Something calls remember(entity) once a
 * second (a boon's second(), an ability's tick); restore(entity, seconds) puts back its health, absorption, hunger,
 * effects, fire and air as they were that many seconds ago. Not its place: it stays where it stands.
 *
 *   Rewind.remember(player, 10);           // keep the last 10 seconds
 *   Rewind.restore(player, 5)              // true if there was a moment that old to go back to
 *   Rewind.forget(player)
 *
 *   Rewind.Moment then = Rewind.now(player);     // one moment to keep yourself (a mark, a save)
 *   Rewind.put(player, then);                    // back to it, the dying too; asks nobody: ask OneWay.stops(player, null) first
 *
 * Kept in memory only (a restart forgets it), as the Black Emperor's Annulment uses it. Nothing here touches items,
 * experience or blocks.
 */
public final class Rewind {
    /** One moment: what it was then. sparing: its Wither is one that never kills (status/SparingWither), and comes back as one. */
    public record Moment(long time, float health, float absorption, int food, float saturation, List<MobEffectInstance> effects,
                         boolean sparing, int fire, int air) {}

    private static final Map<UUID, Deque<Moment>> PAST = new ConcurrentHashMap<>();

    private Rewind() {}

    /** Remembers this moment, keeping the last 'keepSeconds' of them. */
    public static void remember(LivingEntity entity, int keepSeconds) {
        Deque<Moment> past = PAST.computeIfAbsent(entity.getUUID(), id -> new ArrayDeque<>());
        past.addLast(now(entity));
        while (past.size() > Math.max(1, keepSeconds + 1)) past.removeFirst();
    }

    /** What it is at this moment. Not kept here: hold on to it and give it to put(...). */
    public static Moment now(LivingEntity entity) {
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance effect : entity.getActiveEffects()) effects.add(new MobEffectInstance(effect));
        int food = 0;
        float saturation = 0;
        if (entity instanceof ServerPlayer player) {
            food = player.getFoodData().getFoodLevel();
            saturation = player.getFoodData().getSaturationLevel();
        }
        return new Moment(entity.level().getGameTime(), entity.getHealth(), entity.getAbsorptionAmount(), food, saturation,
                effects, SparingWither.isOn(entity), entity.getRemainingFireTicks(), entity.getAirSupply());
    }

    /** The moment closest to 'seconds' ago (never newer than that), or null if nothing that old is remembered. */
    public static Moment moment(LivingEntity entity, int seconds) {
        Deque<Moment> past = PAST.get(entity.getUUID());
        if (past == null || past.isEmpty()) return null;
        long wanted = entity.level().getGameTime() - seconds * 20L;
        Moment best = null;
        for (Moment moment : past) if (moment.time() <= wanted + 10) best = moment;      // latest at or before then
        return best != null ? best : past.peekFirst();
    }

    /** Puts the entity back as it was 'seconds' ago. False if nothing is remembered. */
    public static boolean restore(LivingEntity entity, int seconds) {
        WhatHit.Use now = WhatHit.now();
        if (now != null && now.caster() != entity && isImmune(entity)) return false;
        Moment then = moment(entity, seconds);
        if (then == null || !entity.isAlive() || OneWay.stops(entity, null)) return false;
        put(entity, then);
        PAST.remove(entity.getUUID());                     // what came after is undone: start remembering afresh
        return true;
    }

    /**
     * Makes it what it was at that moment, whatever has happened since: at least 1 health, so one who is dying stands again. It
     * asks nobody (OneWay, Decree): the caller has.
     */
    public static void put(LivingEntity entity, Moment then) {
        if (entity.getHealth() <= 0) entity.setHealth(1);  // whoever hears of the effects below finds somebody there
        entity.removeAllEffects();
        for (MobEffectInstance effect : then.effects()) {
            if (then.sparing() && effect.is(MobEffects.WITHER)) SparingWither.apply(entity, effect.getDuration(), effect.getAmplifier());
            else entity.addEffect(new MobEffectInstance(effect));
        }
        // after the effects: Health Boost gives room for the health, and Absorption coming back would fill up its hearts
        entity.setHealth(Math.max(1, Math.min(entity.getMaxHealth(), then.health())));
        entity.setAbsorptionAmount(then.absorption());
        entity.setRemainingFireTicks(then.fire());
        entity.setAirSupply(then.air());
        if (entity instanceof ServerPlayer player) {
            player.getFoodData().setFoodLevel(then.food());
            player.getFoodData().setSaturation(then.saturation());
        }
    }

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> IMMUNE = new java.util.ArrayList<>();

    /** Once, in a static block: while it says true nobody else sends this one back with restore. */
    public static void addImmunity(java.util.function.Predicate<LivingEntity> rule) { IMMUNE.add(rule); }

    /** Ask it before put. */
    public static boolean isImmune(LivingEntity entity) {
        for (var rule : IMMUNE) if (rule.test(entity)) return true;
        return false;
    }

    public static void forget(LivingEntity entity) {
        PAST.remove(entity.getUUID());
    }
}
