package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Wounds: what everybody has suffered lately, creatures and players, whoever did it to them. For anything that opens old wounds, pays pain back or asks how a
 * fight has gone:
 *
 *   Wounds.suffered(target, 400)          // health lost in the last 20 seconds (at most KEEP ticks back)
 *   Wounds.sinceFightBegan(target)        // since the fight began: a fight is over when nothing has hurt them for REST ticks
 *   Wounds.kinds(target, 400)             // what kinds of wounds these were: Kind.BURN, POISON, FALL, FROST, OTHER
 *   Wounds.forget(target)                 // as if they had never been hurt
 *
 * It counts what has really arrived, after armour and shields. Healing changes nothing here: compare with their missing health if only open wounds count. One more
 * kind: a value in Kind and a line in kindOf. Not saved. (combat/History knows where players were, combat/DamageTotals who did how much.)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Wounds {

    /** How far back single wounds are remembered, and how long nothing may hurt them until the fight is over. */
    public static final int KEEP = 1200, REST = 400;
    private static final int MOST = 200;

    public enum Kind { BURN, POISON, FALL, FROST, OTHER }

    private record Wound(long time, float amount, Kind kind) {}

    private static final class Body {
        final ArrayDeque<Wound> wounds = new ArrayDeque<>();
        float fight;
        long last;
    }

    private static final Map<UUID, Body> BODIES = new HashMap<>();

    private Wounds() {}

    public static float suffered(LivingEntity who, int ticks) {
        Body body = BODIES.get(who.getUUID());
        if (body == null) return 0;
        long from = who.level().getGameTime() - ticks;
        float all = 0;
        for (Wound wound : body.wounds) if (wound.time >= from) all += wound.amount;
        return all;
    }

    public static float sinceFightBegan(LivingEntity who) { return BODIES.get(who.getUUID()) instanceof Body body && who.level().getGameTime() - body.last <= REST ? body.fight : 0; }

    public static Set<Kind> kinds(LivingEntity who, int ticks) {
        Set<Kind> all = EnumSet.noneOf(Kind.class);
        Body body = BODIES.get(who.getUUID());
        long from = who.level().getGameTime() - ticks;
        if (body != null) for (Wound wound : body.wounds) if (wound.time >= from) all.add(wound.kind);
        return all;
    }

    public static void forget(LivingEntity who) { BODIES.remove(who.getUUID()); }

    private static Kind kindOf(LivingEntity who, DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE)) return Kind.BURN;
        if (source.is(DamageTypeTags.IS_FALL)) return Kind.FALL;
        if (source.is(DamageTypeTags.IS_FREEZING)) return Kind.FROST;
        if (source.is(DamageTypes.WITHER) || source.is(DamageTypes.MAGIC) && source.getEntity() == null && who.hasEffect(MobEffects.POISON)) return Kind.POISON;
        return Kind.OTHER;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onWoundsDamage(LivingDamageEvent event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide() || event.getAmount() <= 0) return;
        long now = who.level().getGameTime();
        Body body = BODIES.computeIfAbsent(who.getUUID(), id -> new Body());
        if (now - body.last > REST || now < body.last) body.fight = 0;
        body.last = now;
        float amount = Math.min(event.getAmount(), who.getMaxHealth());                                  // the void and /kill are not worth more than a life
        body.fight += amount;
        body.wounds.add(new Wound(now, amount, kindOf(who, event.getSource())));
        while (body.wounds.size() > MOST || body.wounds.getFirst().time < now - KEEP) body.wounds.removeFirst();
    }

    @SubscribeEvent
    public static void onWoundsTick(TickEvent.ServerTickEvent.Post event) {
        if (event.server().getTickCount() % 600 != 0 || BODIES.isEmpty()) return;
        long now = event.server().overworld().getGameTime();
        BODIES.values().removeIf(body -> now - body.last > KEEP);
    }

    @SubscribeEvent
    public static void onWoundsStopped(ServerStoppedEvent event) { BODIES.clear(); }
}
