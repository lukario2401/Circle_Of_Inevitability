package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Uncertainty, system 9 of the Chaos Mist (/mnt/project-files/chaos-mist/CONTRACT.md). Two halves:
 *
 *  1. An uncertain blow. Once every UNCERTAIN_EVERY_SECONDS (a minute), a blow that would take at least
 *     UNCERTAIN_HIT_SHARE (half) of the bearer's health (and at least UNCERTAIN_MIN_DAMAGE) becomes uncertain. Then a
 *     coin: UNCERTAIN_NEVER_CHANCE (half) of the time it never happened (the attack is cancelled whole: no damage, no
 *     knockback, no sound of it landing). Otherwise Hooks.shift may still move it elsewhere (part 4's Shifting Blame:
 *     onto the most guilty mob near), and if nothing takes it, it lands as usual. The minute is spent either way.
 *     Carried rather than held, the coin comes up "never happened" half as often (dormant = half strength).
 *  2. Uncertain arrows. An arrow (any AbstractArrow: arrows, spectral arrows, tridents) about to hit the bearer takes a
 *     new, uncertain path UNCERTAIN_ARROW_CHANCE of the time (times power): it passes through them and flies on, at the
 *     same speed, either at another of their foes within UNCERTAIN_ARROW_FOE_RANGE (UNCERTAIN_ARROW_TO_FOE of the time,
 *     never back at its shooter: that is Graft's trick, not this one) or off in a random direction away from them. Each
 *     arrow is rolled once per bearer, and one that turned never hits that bearer afterwards.
 *
 *   Uncertainty.ready(player)   cooldownLeft(player)          // the uncertain blow's minute (HUD)
 *   Uncertainty.Hooks.shift = (player, source, amount) -> ...  // part 4: move a blow that did happen; true = moved
 *   Uncertainty.onOutcome((player, outcome, source, amount) -> ...)   // part 9's look, sounds, tests
 *
 * Neither half touches /kill, the void, a strike that pierces wards (Spells.isPiercing) or a blow the game would ignore
 * anyway (Substitute.isRealHit). Sheltering mist (MistForm.untouchable) takes nothing to begin with, so neither half rolls
 * then; inside the Vortex's look-only mist both work as usual.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Uncertainty {

    /** The uncertain blow's cooldown key. */
    static final String COOLDOWN = "chaos_mist_uncertainty";
    /** On an arrow: the bearer (UUID) it was rolled for, and the bearer it turned away from. */
    static final String ROLLED = "circle_of_inevitability_chaos_mist_uncertain_rolled";
    static final String TURNED_FROM = "circle_of_inevitability_chaos_mist_uncertain_from";

    /** What came of an uncertain moment. */
    public enum Outcome {
        /** An uncertain blow that never happened. */
        NEVER_HAPPENED,
        /** An uncertain blow that happened, moved onto someone else (Hooks.shift). */
        SHIFTED,
        /** An uncertain blow that happened and landed. */
        LANDED,
        /** An arrow that took a new path. */
        ARROW_TURNED
    }

    /** Hears every uncertain moment. 'amount' is the blow's (or 0 for an arrow). */
    @FunctionalInterface
    public interface OutcomeListener {
        void uncertain(ServerPlayer player, Outcome outcome, @Nullable DamageSource source, float amount);
    }

    /** Moves a blow that did happen onto someone else. True: it was moved (the bearer takes none of it). */
    @FunctionalInterface
    public interface Shift {
        boolean moved(ServerPlayer player, DamageSource source, float amount);
    }

    /** Hooks the other parts fill in ChaosMistWiring. The defaults do nothing. */
    public static final class Hooks {
        /** Part 4's Shifting Blame: a blow the coin let happen may still go to the most guilty mob near. */
        public static Shift shift = (player, source, amount) -> false;

        private Hooks() {}
    }

    private static final List<OutcomeListener> LISTENERS = new CopyOnWriteArrayList<>();

    private Uncertainty() {}

    // =========================
    // API
    // =========================

    /** True when the uncertain blow is ready: the sphere is on them and the minute has passed. */
    public static boolean ready(ServerPlayer player) {
        return player != null && ChaosMist.power(player) > 0 && Cooldowns.left(player, COOLDOWN) <= 0;
    }

    /** Ticks until the next blow can be uncertain (0 = ready). */
    public static int cooldownLeft(ServerPlayer player) {
        return player == null ? 0 : Cooldowns.left(player, COOLDOWN);
    }

    /** Adds a listener for every uncertain moment (once). */
    public static void onOutcome(OutcomeListener listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    /** True when a blow of 'amount' on 'player' is big enough to be uncertain: half their health and the floor. */
    public static boolean big(ServerPlayer player, float amount) {
        float health = player.getHealth() + player.getAbsorptionAmount();
        return amount >= ChaosMistTuning.UNCERTAIN_MIN_DAMAGE && amount >= health * ChaosMistTuning.UNCERTAIN_HIT_SHARE;
    }

    /** The chance an uncertain blow never happened for this player now (held: the full chance; carried: times power). */
    public static double neverChance(ServerPlayer player) {
        return ChaosMistTuning.UNCERTAIN_NEVER_CHANCE * ChaosMist.power(player);
    }

    /** The chance an arrow at this player takes a new path now. */
    public static double arrowChance(ServerPlayer player) {
        return ChaosMistTuning.UNCERTAIN_ARROW_CHANCE * ChaosMist.power(player);
    }

    /**
     * The uncertain blow's whole decision for a blow of 'amount' from 'source', with 'roll' as the coin (0..1; below
     * neverChance = never happened). Spends the minute when the blow is uncertain. Returns the outcome, or null when the
     * blow is not uncertain (not ready, too small, not a real hit, a piercing strike). Tests call it with a fixed roll.
     */
    public static @Nullable Outcome decide(ServerPlayer player, DamageSource source, float amount, double roll) {
        if (player == null || MistForm.untouchable(player) || !ready(player)) return null;
        if (!Substitute.isRealHit(player, source, amount) || Spells.isPiercing(player) || !big(player, amount)) return null;
        Cooldowns.start(player, COOLDOWN, (int) Math.round(ChaosMistTuning.UNCERTAIN_EVERY_SECONDS * 20));
        Outcome outcome;
        if (roll < neverChance(player)) outcome = Outcome.NEVER_HAPPENED;
        else if (Hooks.shift.moved(player, source, amount)) outcome = Outcome.SHIFTED;
        else outcome = Outcome.LANDED;
        show(player, outcome);
        for (OutcomeListener l : LISTENERS) l.uncertain(player, outcome, source, amount);
        return outcome;
    }

    // =========================
    // Half 1: the uncertain blow
    // =========================

    /**
     * LOW: after Concealment, Invulnerable, mist and every other "it does not land" have had their say, before the Gray
     * Fog's paper substitute (LOWEST). True cancels the attack: it never happened (or went to someone else).
     */
    @SubscribeEvent(priority = Priority.LOW)
    public static boolean onUncertainBlow(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return false;
        Outcome outcome = decide(player, event.getSource(), event.getAmount(), player.getRandom().nextDouble());
        return outcome == Outcome.NEVER_HAPPENED || outcome == Outcome.SHIFTED;
    }

    private static void show(ServerPlayer player, Outcome outcome) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        Vec3 at = player.position().add(0, player.getBbHeight() * .55, 0);
        switch (outcome) {
            case NEVER_HAPPENED -> {
                sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 16, .4, .5, .4, .02);
                Spells.sound(sl, at, SoundEvents.AMETHYST_BLOCK_RESONATE, .8f, 1.6f);
                player.sendOverlayMessage(Component.literal("Uncertain: that blow never happened.").withStyle(ChatFormatting.GRAY));
            }
            case SHIFTED -> {
                sl.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 20, .4, .5, .4, .03);
                player.sendOverlayMessage(Component.literal("Uncertain: the blow found someone else.").withStyle(ChatFormatting.GRAY));
            }
            case LANDED -> {
                sl.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 8, .3, .4, .3, .01);
                player.sendOverlayMessage(Component.literal("Uncertain: it happened after all.").withStyle(ChatFormatting.DARK_GRAY));
            }
            default -> {}
        }
    }

    // =========================
    // Half 2: uncertain arrows
    // =========================

    @SubscribeEvent(priority = Priority.LOW)
    public static void onUncertainArrow(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide() || !(shot instanceof AbstractArrow)
                || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer player)) return;
        String id = player.getUUID().toString();
        if (id.equals(shot.getPersistentData().getStringOr(TURNED_FROM, ""))) {     // it turned away from them once
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            return;
        }
        if (id.equals(shot.getPersistentData().getStringOr(ROLLED, ""))) return;     // rolled for them already: it lands
        if (shot.getOwner() == player || MistForm.untouchable(player) || ChaosMist.power(player) <= 0 || Spells.isPiercing(player)) return;
        shot.getPersistentData().putString(ROLLED, id);
        if (player.getRandom().nextDouble() >= arrowChance(player)) return;
        if (turnArrow(shot, player)) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    /**
     * Sends 'shot' off on a new path from 'player': at another foe of theirs (not its shooter), or away in a random
     * direction. It comes out just past their body, at its old speed, and never hits them afterwards. True when it turned.
     */
    public static boolean turnArrow(Projectile shot, ServerPlayer player) {
        if (shot == null || shot.isRemoved() || !(shot.level() instanceof ServerLevel sl)) return false;
        RandomSource random = player.getRandom();
        Vec3 body = player.position().add(0, player.getBbHeight() * .5, 0);
        double speed = Math.max(.6, shot.getDeltaMovement().length());

        Vec3 way = null;
        if (random.nextDouble() < ChaosMistTuning.UNCERTAIN_ARROW_TO_FOE) {
            LivingEntity foe = newTarget(player, sl, shot.getOwner(), random);
            if (foe != null) way = foe.position().add(0, foe.getBbHeight() * .5, 0).subtract(body);
        }
        if (way == null || way.lengthSqr() < 1.0E-4) way = randomAway(body, shot.position(), random);
        way = way.normalize();

        Vec3 exit = body.add(way.scale(player.getBbWidth() / 2 + .8));
        shot.getPersistentData().putString(TURNED_FROM, player.getUUID().toString());
        shot.setPos(exit.x, exit.y - shot.getBbHeight() / 2, exit.z);
        shot.shoot(way.x, way.y, way.z, (float) speed, 0f);
        shot.hurtMarked = true;
        sl.sendParticles(ParticleTypes.CLOUD, exit.x, exit.y, exit.z, 6, .1, .1, .1, .01);
        Spells.sound(sl, exit, SoundEvents.BREEZE_WHIRL, .5f, 1.8f);
        for (OutcomeListener l : LISTENERS) l.uncertain(player, Outcome.ARROW_TURNED, null, 0);
        return true;
    }

    /** A random foe of the player within the range, never the shooter; null when there is none. */
    private static @Nullable LivingEntity newTarget(ServerPlayer player, ServerLevel sl, @Nullable net.minecraft.world.entity.Entity shooter,
                                                    RandomSource random) {
        List<LivingEntity> foes = new java.util.ArrayList<>(Spells.foesAround(player, sl, player.position(), ChaosMistTuning.UNCERTAIN_ARROW_FOE_RANGE));
        foes.removeIf(foe -> foe == shooter || MistForm.untouchable(foe));
        return foes.isEmpty() ? null : foes.get(random.nextInt(foes.size()));
    }

    /** A random direction that leads away from where the shot came from (never back into the body). */
    private static Vec3 randomAway(Vec3 body, Vec3 shotAt, RandomSource random) {
        Vec3 from = shotAt.subtract(body);
        for (int i = 0; i < 8; i++) {
            Vec3 v = new Vec3(random.nextGaussian(), random.nextGaussian() * .35, random.nextGaussian());
            if (v.lengthSqr() < 1.0E-4) continue;
            if (from.lengthSqr() > 1.0E-4 && v.dot(from) > 0) v = v.scale(-1);      // the far side of the body
            return v;
        }
        return new Vec3(1, 0, 0);
    }
}
