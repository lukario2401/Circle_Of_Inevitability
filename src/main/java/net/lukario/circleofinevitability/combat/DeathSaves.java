package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What every "a killing blow does not kill you" save shares: a paper figurine, a marionette that takes your place,
 * a miracle, a resurrection, a door that opens under you. Use it from a boon's savesFromDeath or a LivingDeathEvent
 * listener, so every save in the mod refuses the same things and undoes the blow the same way.
 *
 *   DeathSaves.Check save = DeathSaves.check(player, source)       // what killed them
 *           .price(w.uniqueness())                                 // a uniqueness's own price is never waived
 *           .voidToo()                                             // this save may catch a fall out of the world
 *           .rules(Decree.Rule.STAND_INS);                         // a Decree against stand-ins forbids it
 *   if (!save.ok()) return false;                                  // nothing counted, nothing spent
 *   ... find where they go, what it costs ...
 *   if (!save.claim()) return false;                               // a Decree forbids it here: counted as a Violation
 *   DeathSaves.undoBlow(player);                                   // back to the health they had before the blow
 *   DeathSaves.grace(player, 20);                                  // the rest of the volley does not land
 *
 *   if (DeathSaves.allowed(player, source, false) && DeathSaves.spend(player)) ...   // short form: a resurrection
 *
 * What a save never catches (Check.ok answers false): no one (null or dead and removed), spectators, /kill
 * (GENERIC_KILL), damage that ignores every protection (BYPASSES_INVULNERABILITY: the void, /kill) unless voidToo()
 * and it is the void, a strike made to pierce wards (Spells.isPiercing), a uniqueness's own price (price(u)), and
 * anything a Decree forbids where they stand (rules(...); forbids is asked in ok(), the Violation is counted in claim()).
 *
 * The blow: for players, the health they had just before the damage that killed them and how much that damage was
 * are noted at LivingDamageEvent LOWEST (after every armour, ward and boon has changed the amount), so a save can
 * put them back exactly where the blow found them (healthBefore, lethalAmount, undoBlow). A death with no damage
 * event in the same tick (a kill() from code) has no blow noted: healthBefore answers the fallback, lethalAmount 0.
 * Absorption is not given back.
 *
 * The grace: grace(who, ticks) lets no attack land on them for 'ticks' (LivingAttackEvent, HIGH), except /kill and
 * damage that ignores every protection, so the next arrow of a volley does not finish what the save stopped.
 * Kept on the entity (Timers), so it ends on death and with the ticks; inGrace asks, endGrace ends it early.
 *
 * Moved here from what the Door's Last Exit, the Loophole and the Gray Fog coat each did by hand; first used by the
 * Fool's Paper Figurine Substitute and Marionette Interchange (item/artifacts/fool).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DeathSaves {

    private DeathSaves() {}

    /** The usual grace after a save: one second. */
    public static final int GRACE = 20;
    /** Without a noted blow, undoBlow leaves them at this share of their max health. */
    public static final float FALLBACK_SHARE = .2f;

    static final String GRACE_UNTIL = "circle_of_inevitability_death_save_grace";

    /** The last damage a player took: when, the health they had before it, and how much it was. */
    private record Blow(long at, float healthBefore, float amount) {}

    private static final PlayerMap<Blow> LAST_BLOW = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DIMENSION);

    // =========================
    // May a save catch this death?
    // =========================

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> FORFEIT = new java.util.ArrayList<>();

    /** Once, in a static block: while it says true nothing keeps this one alive: every save that asks here is refused, and no Totem works. */
    public static void addForfeit(java.util.function.Predicate<LivingEntity> rule) { FORFEIT.add(rule); }

    public static boolean isForfeit(LivingEntity who) {
        for (var rule : FORFEIT) if (rule.test(who)) return true;
        return false;
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onDeathSavesTotem(net.minecraftforge.event.entity.living.LivingUseTotemEvent event) { return !event.getEntity().level().isClientSide() && isForfeit(event.getEntity()); }

    /** Starts the questions for a save of 'who' from 'source' (may be null: no source known). */
    public static Check check(@Nullable LivingEntity who, @Nullable DamageSource source) {
        return new Check(who, source);
    }

    /** One save's questions: set what applies, then ok() (only asks) and claim() (asks and counts Violations). */
    public static final class Check {
        private final @Nullable LivingEntity who;
        private final @Nullable DamageSource source;
        private final List<Decree.Rule> rules = new ArrayList<>();
        private @Nullable Uniqueness price;
        private boolean voidToo;

        private Check(@Nullable LivingEntity who, @Nullable DamageSource source) {
            this.who = who;
            this.source = source;
        }

        /** This uniqueness's own damage (its price) is never caught. */
        public Check price(@Nullable Uniqueness uniqueness) {
            this.price = uniqueness;
            return this;
        }

        /** This save may catch a fall out of the world (it must then put them somewhere safe itself). */
        public Check voidToo() {
            this.voidToo = true;
            return this;
        }

        /** A Decree that forbids any of these where they stand forbids this save. */
        public Check rules(Decree.Rule... forbiddenBy) {
            rules.addAll(List.of(forbiddenBy));
            return this;
        }

        /** True when the save may catch this death. Asks only: no Violation is counted. */
        public boolean ok() {
            if (who == null || who.isRemoved() || who.isSpectator() || !(who.level() instanceof ServerLevel)) return false;
            if (source != null) {
                if (source.is(DamageTypes.GENERIC_KILL)) return false;
                if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !(voidToo && source.is(DamageTypes.FELL_OUT_OF_WORLD)))
                    return false;
                if (price != null && source.is(price.damageType())) return false;
            }
            if (Spells.isPiercing(who) || isForfeit(who)) return false;
            for (Decree.Rule rule : rules) if (Decree.forbids(who, rule)) return false;
            return true;
        }

        /**
         * ok(), and then each Decree that forbids one of its rules counts a Violation (Decree.violate). True: the save
         * goes ahead. Call it once, just before the save happens, when nothing else can refuse it any more.
         */
        public boolean claim() {
            if (!ok()) return false;
            boolean forbidden = false;
            for (Decree.Rule rule : rules) forbidden |= Decree.violate(who, rule);
            return !forbidden;
        }
    }

    /**
     * The short form for a save that counts as a resurrection: check(who, source).rules(RESURRECTION), with
     * voidToo() when 'allowVoid', then ok(). Call spend(who) just before the save happens.
     */
    public static boolean allowed(@Nullable LivingEntity who, @Nullable DamageSource source, boolean allowVoid) {
        Check check = check(who, source).rules(Decree.Rule.RESURRECTION);
        if (allowVoid) check.voidToo();
        return check.ok();
    }

    /** The other half of allowed(...): counts a Decree against Resurrection here. True: the save goes ahead. */
    public static boolean spend(LivingEntity who) {
        return !Decree.violate(who, Decree.Rule.RESURRECTION);
    }

    // =========================
    // The blow that killed them
    // =========================

    /**
     * The health 'who' had just before the damage that is killing them now (noted this tick or the one before), or
     * 'fallback' when no such damage was noted (not a player, or a death that came without damage).
     */
    public static float healthBefore(LivingEntity who, float fallback) {
        Blow blow = recent(who);
        return blow == null ? fallback : blow.healthBefore();
    }

    /** healthBefore(who, FALLBACK_SHARE of their max health). */
    public static float healthBefore(LivingEntity who) {
        return healthBefore(who, who.getMaxHealth() * FALLBACK_SHARE);
    }

    /** How much the damage that is killing 'who' now was (after armour and wards), or 0 if none was noted. */
    public static float lethalAmount(LivingEntity who) {
        Blow blow = recent(who);
        return blow == null ? 0f : blow.amount();
    }

    /**
     * Puts 'who' back at the health they had before the blow (at least 1, at most their max health); without a noted
     * blow, at FALLBACK_SHARE of their max health. Returns the health they now have.
     */
    public static float undoBlow(LivingEntity who) {
        float health = Math.clamp(healthBefore(who, who.getMaxHealth() * FALLBACK_SHARE), 1f, who.getMaxHealth());
        who.setHealth(health);
        LAST_BLOW.remove(who.getUUID());
        return health;
    }

    private static @Nullable Blow recent(LivingEntity who) {
        Blow blow = LAST_BLOW.get(who.getUUID());
        if (blow == null) return null;
        long now = who.level().getGameTime();
        return now - blow.at() <= 1 ? blow : null;
    }

    /** Notes the blow for tests and for saves that hurt someone themselves (what the damage listener does). */
    public static void noteBlow(LivingEntity who, float healthBefore, float amount) {
        if (who instanceof Player) LAST_BLOW.put(who.getUUID(), new Blow(who.level().getGameTime(), healthBefore, amount));
    }

    /** LOWEST: after every listener that changes the amount, so it is the damage that really lands. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeathSavesDamage(LivingDamageEvent event) {
        LivingEntity who = event.getEntity();
        if (!(who instanceof Player) || who.level().isClientSide()) return;
        noteBlow(who, who.getHealth(), event.getAmount());
    }

    // =========================
    // The moment after
    // =========================

    /** No attack lands on 'who' for 'ticks' (except /kill and damage that ignores every protection). */
    public static void grace(LivingEntity who, int ticks) {
        Timers.extend(who, GRACE_UNTIL, ticks);
    }

    /** True while a save's grace holds for 'who'. */
    public static boolean inGrace(LivingEntity who) {
        return Timers.active(who, GRACE_UNTIL);
    }

    /** Ends the grace at once. */
    public static void endGrace(LivingEntity who) {
        Timers.clear(who, GRACE_UNTIL);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDeathSavesGrace(LivingAttackEvent event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide() || !inGrace(who)) return false;
        DamageSource source = event.getSource();
        return !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** For tests: forgets the noted blow of this one. */
    public static void forget(UUID who) {
        LAST_BLOW.remove(who);
    }
}
