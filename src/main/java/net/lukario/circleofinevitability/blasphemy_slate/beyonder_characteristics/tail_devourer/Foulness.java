package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Everything foul on one body, taken out of it in one piece (Eat Corruption) and put on another later: harmful effects, corrosion, decay,
 * misfortune, madness, curses, the diseases of Second Law and Rot. To add one: a line in FOUL that takes it off and says how it lands.
 */
final class Foulness {

    private static final int CORRODES = 200;

    /** How one foul thing gets onto somebody. length: 1 = as long as it had left. */
    @FunctionalInterface
    private interface Lands {
        void on(LivingEntity target, LivingEntity by, float length);
    }

    /** Each takes its thing off a body and answers how it lands on the next one, or null when it was not there. */
    private static final List<Function<LivingEntity, Lands>> FOUL = List.of(
            one -> {
                if (!Corrosion.isCorroding(one)) return null;
                float each = Corrosion.perSecond(one);
                Corrosion.remove(one);
                return (target, by, length) -> Corrosion.apply(target, by, each, 0, ticks(CORRODES, length));
            },
            one -> {
                if (!Decay.isDecaying(one)) return null;
                int left = Decay.ticksLeft(one);
                float depth = Decay.depth(one);
                Decay.cure(one);
                return (target, by, length) -> Decay.apply(target, ticks(left, length), depth);
            },
            one -> {
                if (!NoHeal.isApplied(one)) return null;
                int left = NoHeal.ticksLeft(one);
                NoHeal.remove(one);
                return (target, by, length) -> NoHeal.apply(target, ticks(left, length));
            },
            one -> {
                float extra = Vulnerable.extra(one);
                if (extra <= 0) return null;
                int left = Vulnerable.ticksLeft(one);
                Vulnerable.remove(one);
                return (target, by, length) -> Vulnerable.add(target, extra, extra, ticks(left, length));
            },
            one -> {
                int level = Misfortune.level(one);
                if (level <= 0) return null;
                int left = Misfortune.ticksLeft(one);
                Misfortune.clear(one);
                return (target, by, length) -> Misfortune.add(target, by, level, level, ticks(left, length));
            },
            one -> {
                int strain = Madness.get(one);
                if (strain <= 0) return null;
                Madness.clear(one);
                return (target, by, length) -> Madness.add(by, target, Math.max(1, Math.round(strain * Math.min(1, length))));
            },
            one -> {
                if (Implanted.in(one).isEmpty()) return null;
                List.copyOf(Implanted.in(one)).forEach(Implanted::remove);
                return (target, by, length) -> {};                       // what was alive in there does not live twice
            });

    private final List<Lands> things = new ArrayList<>();
    /** The Rot that came along: the one thing that leaves the Stomach again when it is digested too early. */
    private float rot;

    private Foulness() {}

    private static int ticks(int left, float length) {
        return Math.max(20, Math.round(left * length));
    }

    /** Is there anything on this one. */
    static boolean isFoul(LivingEntity one) {
        return !Spells.harmfulEffects(one).isEmpty() || Corrosion.isCorroding(one) || Decay.isDecaying(one) || NoHeal.isApplied(one) || Vulnerable.extra(one) > 0
                || Misfortune.level(one) > 0 || Madness.get(one) > 0 || Rot.of(one) > 0 || !Cases.of(one).isEmpty() || !Implanted.in(one).isEmpty();
    }

    /** All of it, out of this body. Null when there was nothing. Whatever else a cleansing takes off is gone too. */
    static Foulness drawnFrom(LivingEntity one) {
        if (!isFoul(one)) return null;
        Foulness foul = new Foulness();
        for (MobEffectInstance effect : Spells.harmfulEffects(one)) {
            one.removeEffect(effect.getEffect());
            foul.things.add((target, by, length) -> target.addEffect(new MobEffectInstance(effect.getEffect(),
                    effect.isInfiniteDuration() ? MobEffectInstance.INFINITE_DURATION : ticks(effect.getDuration(), length), effect.getAmplifier()), by));
        }
        for (Case ill : List.copyOf(Cases.of(one))) {
            LivingEntity owner = ill.owner();
            foul.things.add((target, by, length) -> Cases.infect(target, owner, true));
        }
        Cases.cure(one);
        for (Function<LivingEntity, Lands> kind : FOUL) {
            Lands lands = kind.apply(one);
            if (lands != null) foul.things.add(lands);
        }
        foul.rot = Rot.of(one);
        if (foul.rot > 0) {
            Rot.clear(one);
            foul.things.add((target, by, length) -> Rot.add(target, by, foul.rot * Math.min(1, length)));
        }
        Cleansing.cleanseStatuses(one);
        return foul;
    }

    int size() {
        return things.size();
    }

    String name() {
        return things.size() == 1 ? "Corruption" : "Corruption (" + things.size() + ")";
    }

    /** All of it lands on this one. strength: how long it lasts (1 = as it was). */
    void landOn(LivingEntity target, LivingEntity by, ServerLevel sl, float strength) {
        for (Lands thing : List.copyOf(things)) if (target.isAlive()) thing.on(target, by, strength);
    }

    void leaveRot(LivingEntity eater) {
        if (rot > 0) Rot.add(eater, null, rot);
    }
}
