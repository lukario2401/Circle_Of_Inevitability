package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * SinBond: one creature bears the sins of another. For a while, the hits meant for the 'victim' land on the 'bearer'
 * (as plain magic damage, so it works between players with PvP off too), and everything the bearer suffers meanwhile is counted as borne sin, which an ability
 * may later pay back (the Dark Angel's Sin Returned). Usable by any protector ability:
 *
 *   SinBond.bear(ally, player, 1f, 400)      // 20 s: every hit on the ally lands on the player instead
 *   SinBond.isBearing(player)                // while any bond of theirs holds
 *   SinBond.borne(player)                    // the damage counted so far
 *   SinBond.takeBorne(player)                // read it and start again from 0
 *
 * The count is kept on the player (it survives a relog) up to MAX_BORNE, and is lost on death.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SinBond {

    /** The most borne sin that is ever kept. */
    public static float MAX_BORNE = 400f;

    private static final String UNTIL = "circle_of_inevitability_sin_bearing_until";
    private static final String BORNE = "circle_of_inevitability_sin_borne";
    private static final String BEARER = "circle_of_inevitability_sin_bearer";             // on the victim
    private static final String FRACTION = "circle_of_inevitability_sin_fraction";
    private static final String BORNE_UNTIL = "circle_of_inevitability_sin_borne_until";
    private static boolean passing;

    private SinBond() {}

    /** For 'ticks', 'fraction' of every hit on 'victim' lands on 'bearer' instead, and counts as borne sin. */
    public static void bear(LivingEntity victim, LivingEntity bearer, float fraction, int ticks) {
        long now = bearer.level().getGameTime();
        victim.getPersistentData().putString(BEARER, bearer.getUUID().toString());
        victim.getPersistentData().putFloat(FRACTION, Math.max(0f, Math.min(1f, fraction)));
        victim.getPersistentData().putLong(BORNE_UNTIL, now + ticks);
        long until = bearer.level().getGameTime() + ticks;
        bearer.getPersistentData().putLong(UNTIL, Math.max(until, bearer.getPersistentData().getLongOr(UNTIL, 0L)));
    }

    /** Who bears this one's sins right now, or null. */
    public static LivingEntity bearerOf(LivingEntity victim) {
        if (!(victim.level() instanceof net.minecraft.server.level.ServerLevel sl)) return null;
        if (victim.getPersistentData().getLongOr(BORNE_UNTIL, 0L) <= sl.getGameTime()) return null;
        String id = victim.getPersistentData().getStringOr(BEARER, "");
        if (id.isEmpty()) return null;
        return sl.getEntity(java.util.UUID.fromString(id)) instanceof LivingEntity bearer && bearer.isAlive() ? bearer : null;
    }

    public static boolean isBearing(Entity bearer) {
        return bearer.getPersistentData().getLongOr(UNTIL, 0L) > bearer.level().getGameTime();
    }

    public static float borne(Entity bearer) {
        return bearer.getPersistentData().getFloatOr(BORNE, 0f);
    }

    /** The borne sin, and the count starts again from 0. */
    public static float takeBorne(Entity bearer) {
        float borne = borne(bearer);
        bearer.getPersistentData().remove(BORNE);
        return borne;
    }

    /** Adds to the count by hand (a sin taken some other way). */
    public static void addBorne(Entity bearer, float amount) {
        if (amount <= 0f) return;
        bearer.getPersistentData().putFloat(BORNE, Math.min(MAX_BORNE, borne(bearer) + amount));
    }

    /** The victim's hit goes to its bearer. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onSinBondPass(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (passing || !(victim.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        LivingEntity bearer = bearerOf(victim);
        if (bearer == null || bearer == victim || event.getAmount() <= 0f) return;
        float moved = event.getAmount() * victim.getPersistentData().getFloatOr(FRACTION, 1f);
        event.setAmount(event.getAmount() - moved);
        passing = true;
        try {
            bearer.invulnerableTime = 0;
            bearer.hurtServer(sl, sl.damageSources().magic(), moved);
        } finally {
            passing = false;
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSinBondDamage(LivingDamageEvent event) {
        LivingEntity hurt = event.getEntity();
        if (hurt.level().isClientSide() || !isBearing(hurt)) return;
        addBorne(hurt, event.getAmount());
    }

    @SubscribeEvent
    public static void onSinBondDeath(LivingDeathEvent event) {
        event.getEntity().getPersistentData().remove(UNTIL);
        event.getEntity().getPersistentData().remove(BORNE);
        event.getEntity().getPersistentData().remove(BEARER);
        event.getEntity().getPersistentData().remove(BORNE_UNTIL);
    }
}
