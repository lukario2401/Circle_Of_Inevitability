package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Pallor;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Weight;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * UseWard: one use of an ability or a weapon comes to nothing (or to less) on ONE creature, and works on everybody else as
 * ever. For a cast that simply fails against somebody, a trick they have seen too often, a weapon that no longer bites:
 *
 *   UseWard.add(new UseWard.Ward() {                                              // once, in a static block or a setUp
 *       public boolean guards(LivingEntity victim) { return isMine(victim); }     // asked for every hit: keep it cheap
 *       public float through(LivingEntity victim, LivingEntity by, WhatHit.Use use) {
 *           return use.isAbility() && victim.getRandom().nextFloat() < 0.2f ? 0 : 1;
 *       }
 *   });
 *
 * through(...) is asked ONCE for each use (WhatHit.Use: one cast, one blow, one volley), at the moment it is cast at them or
 * first reaches them, and its answer holds for all that use still does: 1 all of it lands, 0 nothing, 0.3 three tenths. Wards are asked
 * in the order they were added, their answers multiply, and after a 0 nobody else is asked. reached(...) is told once
 * for each use that did reach them, stopped or not. A blow that FiledDamage holds back is judged when it strikes and keeps
 * that answer when it lands.
 *
 * What is held off (and Fear, Blind, Slumber, Disordered, AbilityLock, Bleeding... through their addImmunity):
 *   0      damage is cancelled before anything is used up (no ward, dodge or shield answers it), a projectile flies through them,
 *          ice, pushes and harmful effects do not take and a root lasts one tick. A mob's cast at them with none of its other enemies within
 *          ALONE blocks of them does not happen at all: it is paid for and cools down, and nothing comes of it
 *   less   damage, roots and harmful effects come to that share; ice, pushes and projectiles as ever
 *
 * Not held off: a condition of the mod's own (Vulnerable, Falter, Tempo...) that a cast lays on several at once, unless its
 * code asks UseWard.refuses(target). Damage that bypasses invulnerability (the void, /kill) always lands. Who counts as an enemy is the
 * ward's to say. Nothing is saved; the answers are forgotten with the victim's death and logout.
 *
 * Its neighbours: status/InVain (whatever ONE creature does next fails, for everybody), status/DamageWard (damage by its source).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class UseWard {

    /** A mob's cast is aimed at them alone when none of its other enemies is this near to them (blocks). */
    public static double ALONE = 8;
    /** A thrown thing that bursts reaches this far (blocks). */
    private static final double BURST = 6;

    public interface Ward {
        /** Whether it protects this one now. Asked for every hit in the world. */
        boolean guards(LivingEntity victim);

        /** How much of this use gets through to them: 1 all, 0 nothing. Asked once for each use. */
        float through(LivingEntity victim, LivingEntity by, WhatHit.Use use);

        /** This use has reached them (once for each use). through: what all the wards together let through. */
        default void reached(LivingEntity victim, LivingEntity by, WhatHit.Use use, float through) {}
    }

    private static final class Answer {
        final float through;
        final long time;
        boolean reached;

        Answer(float through, long time) {
            this.through = through;
            this.time = time;
        }
    }

    /** What flew against something last, for the effects that it bursts into in the same tick. */
    private record Burst(WhatHit.Use use, Projectile shot, long time) {}

    private static final List<Ward> WARDS = new CopyOnWriteArrayList<>();
    /** By the use's number. */
    private static final PlayerMap<Map<Long, Answer>> ANSWERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static @Nullable Burst burst;

    static {
        MobCasting.addFizzle(UseWard::fizzles);
        MobCasting.addWatcher(new MobCasting.CastWatcher() {
            @Override public void after(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, boolean wentOff) {
                if (!wentOff || !isAimedAt(ability, target)) return;
                WhatHit.Use use = WhatHit.lastBegun(mob);
                if (use != null) through(target, use);                                  // a cast at them has reached them, whatever it does
            }
        });
        Root.addDurationScale((entity, restriction) -> held(entity));
        Freeze.addImmunity(UseWard::refuses);
        Fear.addImmunity(UseWard::refuses);
        Blind.addImmunity(UseWard::refuses);
        Slumber.addImmunity(UseWard::refuses);
        Disordered.addImmunity(UseWard::refuses);
        AbilityLock.addImmunity(UseWard::refuses);
        Bleeding.addImmunity(UseWard::refuses);
        Weight.addImmunity(UseWard::refuses);
        Decay.addImmunity(UseWard::refuses);
        Corrosion.addImmunity(UseWard::refuses);
        Deafened.addImmunity(UseWard::refuses);
        Pallor.addImmunity(UseWard::refuses);
        Madness.addImmunity(UseWard::refuses);
        Shock.addImmunity(UseWard::refuses);
        Spells.addMoveImmunity(UseWard::refuses);
        EffectDuration.addRule((entity, effect) -> {
            float through = effect.getEffect().value().isBeneficial() ? 1 : heldEffect(entity);
            return through <= 0 ? 1 : through;                                          // nothing of it: refused below, not shortened
        });
    }

    private UseWard() {}

    // =========================
    // API
    // =========================

    /** One more ward. The first added is asked first. */
    public static void add(Ward ward) {
        WARDS.add(ward);
    }

    /** Takes a ward off again (a game test's own). */
    public static void remove(Ward ward) {
        WARDS.remove(ward);
    }

    /**
     * True if the cast at work right now (WhatHit.now) comes to nothing on this one: for whatever lays a condition of its own
     * on somebody.   if (UseWard.refuses(target)) return;
     */
    public static boolean refuses(LivingEntity target) {
        return held(target) <= 0;
    }

    /** How much of this use gets through to them. This counts as the use reaching them. */
    public static float through(LivingEntity victim, WhatHit.Use use) {
        if (FiledDamage.isLanding()) {                                                  // judged when it struck, and never again
            Map<Long, Answer> given = ANSWERS.get(victim.getUUID());
            Answer then = given == null ? null : given.get(use.number());
            return then == null ? 1 : then.through;
        }
        Answer answer = answer(victim, use);
        if (answer == null) return 1;
        if (!answer.reached) {
            answer.reached = true;
            for (Ward ward : WARDS) if (ward.guards(victim)) ward.reached(victim, use.caster(), use, answer.through);
        }
        return answer.through;
    }

    // =========================
    // Internals
    // =========================

    private static boolean isGuarded(@Nullable LivingEntity victim) {
        if (WARDS.isEmpty() || victim == null || victim.level().isClientSide()) return false;
        for (Ward ward : WARDS) if (ward.guards(victim)) return true;
        return false;
    }

    /** What the wards say of this use; null: none of them has a say. */
    private static @Nullable Answer answer(LivingEntity victim, WhatHit.Use use) {
        if (!isGuarded(victim) || use.caster().getUUID().equals(victim.getUUID())) return null;
        long time = victim.level().getGameTime();
        Map<Long, Answer> answers = ANSWERS.computeIfAbsent(victim.getUUID(), id -> new HashMap<>());
        Answer known = answers.get(use.number());
        if (known != null) return known;
        if (answers.size() > 64) answers.values().removeIf(old -> time - old.time > WhatHit.LASTS * 2L);
        float through = 1;
        for (Ward ward : WARDS) if (through > 0 && ward.guards(victim)) through *= Math.clamp(ward.through(victim, use.caster(), use), 0f, 1f);
        Answer answer = new Answer(through, time);
        answers.put(use.number(), answer);
        return answer;
    }

    /** The share of a hold laid on this one right now that takes. */
    private static float held(LivingEntity target) {
        WhatHit.Use use = WhatHit.now();
        return use == null ? 1 : through(target, use);
    }

    /** The same for a potion effect, which a thrown thing may bring as well. */
    private static float heldEffect(LivingEntity target) {
        WhatHit.Use use = WhatHit.now();
        if (use == null && burst != null && burst.time == target.level().getGameTime() && burst.shot.level() == target.level()
                && burst.shot.distanceToSqr(target) <= BURST * BURST) use = burst.use;
        return use == null ? 1 : through(target, use);
    }

    // =========================
    // Casts of mobs
    // =========================

    private static boolean isAimedAt(MobAbility ability, @Nullable LivingEntity target) {
        return ability.range() > 0 && !ability.isSupport() && isGuarded(target);
    }

    private static boolean fizzles(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
        WhatHit.Use use = WhatHit.now();
        if (use == null || !isAimedAt(ability, target)) return false;
        Answer answer = answer(target, use);
        if (answer == null || answer.through > 0) return false;
        for (LivingEntity other : Spells.enemiesAround(mob, sl, target.position(), ALONE)) if (other != target) return false;
        return true;
    }

    // =========================
    // Events
    // =========================

    private static boolean cannotBeHurt(LivingEntity victim, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(victim.level() instanceof ServerLevel sl) || !victim.isAlive()
                || victim.isInvulnerableTo(sl, source) || victim instanceof Player player && player.getAbilities().invulnerable;
    }

    /** HIGHEST: nothing that would answer the blow is used up by one that comes to nothing. True: it does not land. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onUseWardAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!isGuarded(victim) || cannotBeHurt(victim, event.getSource())) return false;
        WhatHit.Use use = WhatHit.by(event.getSource(), victim);
        if (use == null) return false;
        // still safe from the last blow (a slime's touch comes every tick): this one never reached them. If it hurts after all, onUseWardHurt counts it
        if (!FiledDamage.isLanding() && victim.invulnerableTime > 10 && !event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            Answer answer = answer(victim, use);
            return answer != null && answer.through <= 0;
        }
        return through(victim, use) <= 0;
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static void onUseWardHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!isGuarded(victim) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        WhatHit.Use use = WhatHit.by(event.getSource(), victim);
        float through = use == null ? 1 : through(victim, use);
        if (through < 1) event.setAmount(event.getAmount() * through);
    }

    /** One that comes to nothing goes on through them. */
    @SubscribeEvent
    public static void onUseWardShot(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (WARDS.isEmpty() || shot.level().isClientSide()) return;
        WhatHit.Use use = WhatHit.of(shot);
        if (use == null) return;
        burst = new Burst(use, shot, shot.level().getGameTime());
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity victim && isGuarded(victim)
                && victim.isAlive() && !(victim instanceof Player player && player.getAbilities().invulnerable) && through(victim, use) <= 0)
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)                      // before EffectDuration would shorten what is refused
    public static void onUseWardEffect(MobEffectEvent.Applicable event) {
        LivingEntity victim = event.getEntity();
        MobEffectInstance effect = event.getEffectInstance();
        if (!effect.getEffect().value().isBeneficial() && isGuarded(victim) && heldEffect(victim) <= 0) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onUseWardServerStopped(ServerStoppedEvent event) {
        ANSWERS.clear();
        burst = null;
    }
}
