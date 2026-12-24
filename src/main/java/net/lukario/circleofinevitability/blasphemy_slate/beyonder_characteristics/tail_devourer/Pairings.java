package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Soaked;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Pairing (key 3): what two harmful things on one creature make of each other. Both are used up by it, unless it says otherwise.
 * The first pairing whose two harms are both there happens; when none fits, any two make a plain one.
 *
 *   pair("steam", (caster, target, sl) -> ..., Harm.BURNING, Harm.WET);      // one more pairing: the look, what it does, the two harms
 *   Harm.X(test, remove)                                                      // one more thing that counts as harm
 */
final class Pairings {

    static final float STEAM = 14, PLAIN = 5;
    static final double STEAM_RADIUS = 3, FUMES_RADIUS = 5, OWN_SIDE = 16;
    static final int STEAM_BLIND = 60, FUMES_LEAST = 100;
    /** Poisoned and bleeding: this share of its max health in so many seconds. */
    static final float DRAIN = 0.15f, DRAIN_BOSS = 0.03f;
    static final int DRAIN_SECONDS = 5;
    static final int SLEEP_TICKS = 60, TURNED_TICKS = 100;
    private static final float WILD_SWINGS = 0.5f;
    /** On a friend. */
    static final int FRIEND_TICKS = 400;
    /** Good things that have no levels: a higher one would do nothing. */
    private static final Set<Holder<MobEffect>> FLAT = Set.of(MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING, MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY,
            MobEffects.SLOW_FALLING, MobEffects.DOLPHINS_GRACE, MobEffects.CONDUIT_POWER, MobEffects.HERO_OF_THE_VILLAGE);

    /** Something harmful a creature can carry: whether it does, and how it is taken off. */
    enum Harm {
        BURNING(one -> one.isOnFire() || TailDevourerGourmet.spiceOn(one).equals(TailDevourerGourmet.CHILI), one -> {
            one.clearFire();
            if (TailDevourerGourmet.spiceOn(one).equals(TailDevourerGourmet.CHILI)) TailDevourerGourmet.unseason(one);
        }),
        WET(Soaked::isSoaked, Soaked::clear),
        COLD(one -> one.getTicksFrozen() > 0 || Freeze.isFrozen(one) || TailDevourerGourmet.spiceOn(one).equals(TailDevourerGourmet.ICE), one -> {
            one.setTicksFrozen(0);
            Freeze.thaw(one);
            if (TailDevourerGourmet.spiceOn(one).equals(TailDevourerGourmet.ICE)) TailDevourerGourmet.unseason(one);
        }),
        POISONED(MobEffects.POISON),
        BLEEDING(Bleeding::isBleeding, Bleeding::remove),
        SLOWED(MobEffects.SLOWNESS),
        WEAKENED(MobEffects.WEAKNESS),
        BLIND(one -> Blind.isBlind(one) || one.hasEffect(MobEffects.BLINDNESS) || one.hasEffect(MobEffects.DARKNESS), one -> {
            Blind.remove(one);
            one.removeEffect(MobEffects.BLINDNESS);
            one.removeEffect(MobEffects.DARKNESS);
        }),
        AFRAID(Fear::isAfraid, Fear::end),
        WITHERING(MobEffects.WITHER),
        CORRODING(Corrosion::isCorroding, Corrosion::remove),
        FESTERING(NoHeal::isApplied, NoHeal::remove),
        VULNERABLE(one -> Vulnerable.extra(one) > 0, Vulnerable::remove),
        UNLUCKY(one -> Misfortune.level(one) > 0, Misfortune::clear);

        final Predicate<LivingEntity> on;
        final Consumer<LivingEntity> off;

        Harm(Predicate<LivingEntity> on, Consumer<LivingEntity> off) {
            this.on = on;
            this.off = off;
        }

        Harm(Holder<MobEffect> effect) {
            this(one -> one.hasEffect(effect), one -> one.removeEffect(effect));
        }
    }

    private static final Set<Holder<MobEffect>> NAMED = Set.of(MobEffects.POISON, MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.BLINDNESS, MobEffects.DARKNESS, MobEffects.WITHER);

    @FunctionalInterface
    private interface Outcome {
        void happens(LivingEntity caster, LivingEntity target, ServerLevel sl);
    }

    private record Pair(String look, Harm one, Harm other, Outcome outcome) {
        boolean fits(LivingEntity target) {
            return one.on.test(target) && other.on.test(target);
        }
    }

    private static final List<Pair> PAIRS = new ArrayList<>();

    static {
        pair("steam", Pairings::steam, Harm.BURNING, Harm.WET);
        pair("steam", Pairings::steam, Harm.BURNING, Harm.COLD);
        pair("fumes", Pairings::fumes, Harm.BURNING, Harm.POISONED);
        pair("bleed", Pairings::drain, Harm.POISONED, Harm.BLEEDING);
        pair("sleep", Pairings::sleep, Harm.SLOWED, Harm.WEAKENED);
        pair("turn", Pairings::turn, Harm.BLIND, Harm.AFRAID);
    }

    private Pairings() {}

    private static void pair(String look, Outcome outcome, Harm one, Harm other) {
        PAIRS.add(new Pair(look, one, other, outcome));
    }

    // =========================
    // On an enemy
    // =========================

    /** Two harmful things on it react. False: there are no two. */
    static boolean pair(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        for (Pair pair : PAIRS) {
            if (!pair.fits(target)) continue;
            TailDevourerFx.pairing(caster, target, sl, pair.look);
            pair.outcome.happens(caster, target, sl);
            return true;
        }
        int harms = harms(target);
        if (harms < 2) return false;
        TailDevourerFx.pairing(caster, target, sl, "plain");
        useUpTwo(target);
        Spells.strike(caster, target, PLAIN * harms * TailDevourer.growth(caster, TailDevourer.GOURMET));
        return true;
    }

    /** How many harmful things it carries. */
    static int harms(LivingEntity target) {
        int harms = 0;
        for (Harm harm : Harm.values()) if (harm.on.test(target)) harms++;
        return harms + others(target).size();
    }

    private static List<MobEffectInstance> others(LivingEntity target) {
        return Spells.harmfulEffects(target).stream().filter(effect -> !NAMED.contains(effect.getEffect())).toList();
    }

    private static void useUpTwo(LivingEntity target) {
        int left = 2;
        for (Harm harm : Harm.values()) {
            if (left == 0) return;
            if (!harm.on.test(target)) continue;
            harm.off.accept(target);
            left--;
        }
        for (MobEffectInstance effect : others(target)) if (left-- > 0) target.removeEffect(effect.getEffect());
    }

    private static void useUp(LivingEntity target, Harm... harms) {
        for (Harm harm : harms) harm.off.accept(target);
    }

    private static void steam(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        useUp(target, Harm.BURNING, Harm.WET, Harm.COLD);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, target.getBoundingBox().getCenter(), STEAM_RADIUS)) {
            Spells.strike(caster, one, STEAM * TailDevourer.growth(caster, TailDevourer.GOURMET));
            if (one.isAlive()) Blind.apply(one, Spells.holdLength(one, STEAM_BLIND));
        }
    }

    /** The fire is used up, the poison is not: everyone near has it too. */
    private static void fumes(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        MobEffectInstance poison = target.getEffect(MobEffects.POISON);
        useUp(target, Harm.BURNING);
        if (poison == null) return;
        int ticks = Math.max(FUMES_LEAST, poison.getDuration());
        for (LivingEntity one : Spells.enemiesAround(caster, sl, target.getBoundingBox().getCenter(), FUMES_RADIUS))
            one.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, poison.getAmplifier()), caster);
    }

    private static void drain(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        useUp(target, Harm.POISONED, Harm.BLEEDING);
        float each = target.getMaxHealth() * (Spells.isBoss(target) ? DRAIN_BOSS : DRAIN) / DRAIN_SECONDS;
        Later.times(sl, 20, 20, DRAIN_SECONDS, i -> {
            if (Spells.casterStillHere(target, sl)) TailDevourerGourmet.eats(caster, target, sl, each);
        });
    }

    private static void sleep(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        useUp(target, Harm.SLOWED, Harm.WEAKENED);
        Slumber.put(target, Spells.holdLength(target, SLEEP_TICKS), Slumber.Kind.SLEEP);
    }

    /** It strikes its own side. A player's hands obey nobody else: half of their blows go wide instead, and so do those of a mob that stands alone. */
    private static void turn(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        useUp(target, Harm.BLIND, Harm.AFRAID);                    // it has to see whom it strikes
        int ticks = Spells.holdLength(target, TURNED_TICKS);
        LivingEntity friend = Spells.enemiesAround(caster, sl, target.position(), OWN_SIDE).stream().filter(one -> one != target)
                .min(Comparator.comparingDouble(target::distanceToSqr)).orElse(null);
        if (friend == null || !(target instanceof Mob) || !Taunt.apply(target, friend, ticks)) Falter.apply(target, "tail_devourer_turned", WILD_SWINGS, ticks);
    }

    // =========================
    // On a friend
    // =========================

    /** Its two longest good effects go up a level for 20 seconds, and are what they were afterwards. False: it has no two. */
    static boolean friend(LivingEntity caster, LivingEntity friend, ServerLevel sl) {
        List<MobEffectInstance> good = friend.getActiveEffects().stream().filter(effect -> effect.getEffect().value().isBeneficial() && !FLAT.contains(effect.getEffect()))
                .sorted(Comparator.comparingInt((MobEffectInstance effect) -> effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration()).reversed()).limit(2).toList();
        if (good.size() < 2) return false;
        TailDevourerFx.pairing(caster, friend, sl, "friend");
        for (MobEffectInstance effect : good) friend.addEffect(new MobEffectInstance(effect.getEffect(), FRIEND_TICKS, effect.getAmplifier() + 1), caster);
        return true;
    }
}
