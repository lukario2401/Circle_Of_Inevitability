package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Depravity;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Latent fates: what already waits in a creature, made to happen now. A wound that would have opened, ill luck that
 * would have struck, a mind that was about to break. Nothing is invented: only what fits the creature as it is can come,
 * so an ability built on this rewards preparing the enemy first. For any ability, on players and mobs:
 *
 *   List<String> what = LatentFates.magnify(caster, target, sl, 2, 1f);   // two of them happen at most; their ids
 *   LatentFates.waiting(target, sl)             // what waits in it now (never empty: "silence" when nothing else does)
 *   LatentFates.words("wound")                  // "an old wound opens", to tell the player
 *   LatentFates.happen("mind", caster, target, sl, 1f)   // this one, whether it waits or not; false: it did not take hold
 *
 * Which of them come is chance; the same one never comes twice in one call, and one that cannot take hold gives its
 * turn to the next. 'strength' scales their numbers: 1 is ordinary, 2 is twice as much.
 *
 *   wound     below 70% health                               it bleeds
 *   fire      burning, burnt in the last 10 s, or near fire   it burns again, for longer
 *   luck      it carries Misfortune                           one mishap strikes now
 *   mind      angry, unsteady (Falter) or strained (Madness)  strained further; a mob turns on its nearest neighbour,
 *                                                             a player's blows go wide
 *   desire    it holds something                              it lets go of it (a boss only strikes weaker)
 *   sickness  it carries harmful effects                      they last half as long again; one spreads to an enemy near
 *   fear      afraid, or below 30% health                     it is afraid of the caster
 *   fall      in the air                                      it comes down hard
 *   silence   none of the others                              a heavy silence: Weakness and Slowness
 *
 * A new one is one line, once, in a static block (an id, what is said of it, when it waits, what happens):
 *
 *   LatentFates.add("frost", "the cold closes in", (target, sl) -> target.getTicksFrozen() > 0,
 *           (caster, target, sl, strength) -> { target.setTicksFrozen((int) (300 * strength)); return true; });
 *
 * The outcome returns whether it really happened. An id that is there already is replaced. A picture for it, where an
 * ability draws one, goes by the same id.
 *
 * Choosing whom to do it to is the caller's (Spells.aimEnemy, enemiesAround). Holds are shorter on bosses and players
 * (Spells.holdLength), and every status keeps its own immunities. Something nothing can happen to:
 *
 *   LatentFates.addImmunity((caster, target) -> hasNoFate(target));
 *
 * MagnifiedFates is the other one: the misfortune the place around a creature holds, not the creature itself.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LatentFates {

    /** What happens. True when it did; false gives another fate its turn. */
    @FunctionalInterface
    public interface Outcome {
        boolean happen(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength);
    }

    /** One fate: its id, what is said when it happens ("an old wound opens"), when it waits in a creature, what it does. */
    public record Fate(String id, String words, BiPredicate<LivingEntity, ServerLevel> waits, Outcome outcome) {}

    /** The one that comes when nothing waits. */
    public static final String SILENCE = "silence";

    public static final float WOUNDED = 0.7f, DYING = 0.3f;         // shares of max health
    public static final int WOUND_TICKS = 80;
    public static final float WOUND_PER_SECOND = 1.5f;
    public static final int BURNT_LATELY = 200, BURN_TICKS = 100, BURN_MOST = 400;
    public static final double NEIGHBOUR = 8;
    public static final int MIND_TICKS = 80, DESIRE_TICKS = 60, FEAR_TICKS = 80, SILENCE_TICKS = 80;
    public static final int ANGRY_TICKS = 100;                      // a player who struck someone this lately is angry
    public static final float MIND_FALTER = 0.3f, MIND_FALTER_MOST = 0.6f;
    public static final int SICK_MOST = 1200;                       // sickness never makes an effect longer than this
    public static final float FALL_DAMAGE = 4;

    private static final String BURNT = "spellkit_latent_burnt";
    private static final String MIND = "spellkit_latent_mind";

    private static final List<Fate> FATES = new ArrayList<>();
    private static final List<BiPredicate<LivingEntity, LivingEntity>> IMMUNE = new ArrayList<>();
    private static final Fate QUIET = new Fate(SILENCE, "a heavy silence falls on it", (t, sl) -> true, LatentFates::silence);

    static {
        add("wound", "an old wound opens", (t, sl) -> t.getHealth() < t.getMaxHealth() * WOUNDED && !Bleeding.isImmune(t),
                (c, t, sl, s) -> Bleeding.apply(t, c, WOUND_TICKS, WOUND_PER_SECOND * s));
        add("fire", "it burns again", LatentFates::fireWaits, (c, t, sl, s) -> {
            int left = Math.max(0, t.getRemainingFireTicks());
            t.setRemainingFireTicks(Math.max(left, Math.min(BURN_MOST, left + Math.round(BURN_TICKS * s))));
            return true;
        });
        add("luck", "its ill luck strikes", (t, sl) -> Misfortune.level(t) > 0 && !Misfortune.isImmune(t) && !Misfortune.spared(t),
                (c, t, sl, s) -> Misfortune.trigger(t, s >= 2));
        add("mind", "its mind slips", (t, sl) -> Madness.get(t) > 0 || Falter.chance(t) > 0 || angry(t), LatentFates::mindSlips);
        add("desire", "it loses hold of what it holds", (t, sl) -> !t.getMainHandItem().isEmpty() || !t.getOffhandItem().isEmpty(),
                LatentFates::letsGo);
        add("sickness", "its sickness spreads", (t, sl) -> !sicknesses(t).isEmpty(), LatentFates::sickens);
        add("fear", "its fear takes it", (t, sl) -> !Fear.isImmune(t) && (Fear.isAfraid(t) || t.getHealth() < t.getMaxHealth() * DYING),
                (c, t, sl, s) -> Fear.apply(t, c, Spells.holdLength(t, Math.round(FEAR_TICKS * s))));
        add("fall", "the ground calls it", LatentFates::inTheAir, LatentFates::comesDown);
    }

    private LatentFates() {}

    // =========================
    // API
    // =========================

    /** One more fate that can wait in a creature. The same id again replaces the old one. */
    public static void add(String id, String words, BiPredicate<LivingEntity, ServerLevel> waits, Outcome outcome) {
        remove(id);
        FATES.add(new Fate(id, words, waits, outcome));
    }

    /** Takes a fate out again. "silence" always stays. */
    public static void remove(String id) {
        FATES.removeIf(fate -> fate.id.equals(id));
    }

    /** (caster, target): nothing this caster does makes this one's fate happen. */
    public static void addImmunity(BiPredicate<LivingEntity, LivingEntity> rule) {
        IMMUNE.add(rule);
    }

    /** What waits in it now. Never empty: "silence" when nothing else does. */
    public static List<Fate> waiting(LivingEntity target, ServerLevel sl) {
        List<Fate> all = new ArrayList<>();
        for (Fate fate : FATES) if (fate.waits.test(target, sl)) all.add(fate);
        if (all.isEmpty()) all.add(QUIET);
        return all;
    }

    /** Lets up to 'most' of what waits in the target happen now, no fate twice. Returns the ids of those that did. */
    public static List<String> magnify(LivingEntity caster, LivingEntity target, ServerLevel sl, int most, float strength) {
        List<String> happened = new ArrayList<>();
        if (most <= 0 || strength <= 0 || isImmune(caster, target, sl)) return happened;
        List<Fate> waiting = new ArrayList<>(waiting(target, sl));
        for (int i = waiting.size() - 1; i > 0; i--) Collections.swap(waiting, i, caster.getRandom().nextInt(i + 1));
        for (Fate fate : waiting) {
            if (happened.size() >= most || !target.isAlive() || target.level() != sl) break;
            if (fate.outcome.happen(caster, target, sl, strength)) happened.add(fate.id);
        }
        if (happened.isEmpty() && target.isAlive() && target.level() == sl && !waiting.contains(QUIET)
                && QUIET.outcome.happen(caster, target, sl, strength)) happened.add(SILENCE);
        return happened;
    }

    /**
     * This one fate happens now, whether it waits in the target or not: for an ability that names it. True when it did; false
     * when it could not take hold, the target is immune, or nobody knows the id.
     */
    public static boolean happen(String id, LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        if (strength <= 0 || isImmune(caster, target, sl)) return false;
        if (id.equals(SILENCE)) return QUIET.outcome.happen(caster, target, sl, strength);
        for (Fate fate : List.copyOf(FATES)) if (fate.id.equals(id)) return fate.outcome.happen(caster, target, sl, strength);
        return false;
    }

    /** What is said when this fate happens: "an old wound opens". Empty for an id nobody knows. */
    public static String words(String id) {
        if (id.equals(SILENCE)) return QUIET.words;
        for (Fate fate : FATES) if (fate.id.equals(id)) return fate.words;
        return "";
    }

    public static boolean isImmune(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (!target.isAlive() || target.level() != sl || caster == target || Invulnerable.isGranted(target)
                || target instanceof Player player && (player.isCreative() || player.isSpectator())) return true;
        for (var rule : IMMUNE) if (rule.test(caster, target)) return true;
        return false;
    }

    // =========================
    // The built-in ones
    // =========================

    private static boolean fireWaits(LivingEntity target, ServerLevel sl) {
        if (target.fireImmune() || target.isInWaterOrRain() || target.hasEffect(MobEffects.FIRE_RESISTANCE)) return false;
        return target.isOnFire() || Timers.active(target, BURNT) || nearFire(target, sl);
    }

    private static boolean nearFire(LivingEntity target, ServerLevel sl) {
        BlockPos at = target.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 1, 2))) {
            BlockState state = sl.getBlockState(pos);
            if (state.is(BlockTags.FIRE) || state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK) || FireSpots.isFlame(state)) return true;
        }
        return false;
    }

    private static boolean angry(LivingEntity target) {
        if (target instanceof Mob mob) return mob.getTarget() != null;
        return target.getLastHurtMob() != null && target.tickCount - target.getLastHurtMobTimestamp() < ANGRY_TICKS;
    }

    private static boolean mindSlips(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        int before = Madness.get(target);
        boolean strained = Madness.add(caster, target, Math.max(1, Math.round(strength))) != before;
        if (!target.isAlive()) return true;
        int ticks = Spells.holdLength(target, MIND_TICKS);
        if (target instanceof Mob mob) {
            List<LivingEntity> near = Spells.enemiesAround(caster, sl, target.position(), NEIGHBOUR);
            near.remove(target);
            LivingEntity neighbour = Spells.nearest(near, target);
            return neighbour != null && Taunt.apply(mob, neighbour, ticks) || strained;
        }
        Falter.apply(target, MIND, Math.min(MIND_FALTER_MOST, MIND_FALTER * strength), ticks);
        return true;
    }

    private static boolean letsGo(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        int ticks = Spells.holdLength(target, Math.round(DESIRE_TICKS * strength * (1 + 0.2f * Depravity.count(caster, target))));
        if (Spells.isBoss(target)) return target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0), caster);
        return Disarm.apply(target, ticks) > 0;
    }

    private static List<MobEffectInstance> sicknesses(LivingEntity target) {
        List<MobEffectInstance> all = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects())
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !effect.isInfiniteDuration()) all.add(effect);
        return all;
    }

    private static boolean sickens(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        List<MobEffectInstance> sick = sicknesses(target);
        boolean any = false;
        for (MobEffectInstance effect : sick) {
            int longer = Math.min(SICK_MOST, Math.round(effect.getDuration() * (1 + 0.5f * strength)));
            if (longer > effect.getDuration()) any |= target.addEffect(copy(effect, longer), caster);
        }
        List<LivingEntity> near = Spells.enemiesAround(caster, sl, target.position(), NEIGHBOUR);
        near.remove(target);
        for (MobEffectInstance effect : sick) {
            near.removeIf(one -> isImmune(caster, one, sl));
            LivingEntity next = Spells.nearest(near.stream().filter(one -> !one.hasEffect(effect.getEffect())).toList(), target);
            if (next != null && next.addEffect(copy(effect, Math.min(SICK_MOST, effect.getDuration())), caster)) return true;
        }
        return any;
    }

    private static MobEffectInstance copy(MobEffectInstance effect, int ticks) {
        return new MobEffectInstance(effect.getEffect(), ticks, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon());
    }

    /** Off the ground by a block or more, and nothing carries it: a jump, a fall, wings. */
    private static boolean inTheAir(LivingEntity target, ServerLevel sl) {
        return !target.onGround() && !target.isPassenger() && !target.isInWater() && !target.isInLava() && !target.onClimbable()
                && sl.noBlockCollision(target, target.getBoundingBox().move(0, -1, 0));
    }

    private static boolean comesDown(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        if (!Spells.cannotBeMoved(target)) {
            Weight.put(target, 1, Spells.holdLength(target, 40));               // no wings and no hovering for a moment
            var moves = target.getDeltaMovement();
            target.setDeltaMovement(moves.x * 0.2, -1.4, moves.z * 0.2);
            target.hurtMarked = true;
        }
        Spells.strike(caster, target, FALL_DAMAGE * strength);
        return true;
    }

    private static boolean silence(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        int ticks = Spells.holdLength(target, SILENCE_TICKS), level = strength >= 2 ? 1 : 0;
        return target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, level), caster)
                | target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, level), caster);
    }

    /** Fire is remembered for a while after it is out. */
    @SubscribeEvent
    public static void onLatentFatesHurt(LivingHurtEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getSource().is(DamageTypeTags.IS_FIRE)) Timers.start(event.getEntity(), BURNT, BURNT_LATELY);
    }
}
