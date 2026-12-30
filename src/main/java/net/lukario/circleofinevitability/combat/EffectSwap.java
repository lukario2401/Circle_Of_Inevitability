package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.SparingWither;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * EffectSwap: two creatures change places in the potion effects on them, the good and the bad (the Fate Spindle's Fatebender).
 *
 *   EffectSwap.Swapped swapped = EffectSwap.swap(player, foe, 1f);     // everything that can move, both ways
 *   EffectSwap.swap(player, foe, 0.5f);                                // half of what is on each, by chance
 *   swapped.toFirst()   swapped.toSecond()                             // what each now has that was on the other
 *   EffectSwap.movable(entity)                                         // what on it could move
 *
 * What moves keeps its strength and the time it has left. What never moves: an effect without an end (a creature's own, gear's), and an
 * ambient one (a beacon's, a Pathway's passive), for whoever gives it would only give it again.
 *
 * What cannot land on the other side stays where it was: a skeleton takes no poison, a ward refuses it (MobEffectEvent.Applicable), a
 * stronger one of the kind is there already, or it could not be taken off to begin with (combat/OneWay). Time that a rule cuts
 * short (status/EffectDuration) is cut on the way. The golden hearts of Absorption go along as they are: used up, they
 * do not come back on the other side.
 *
 * It moves effects and nothing else: health is the caller's. Health Boost changes the maximum, so read shares of health before
 * the swap and set them after it. Conditions of the mod's own (Vulnerable, Bleeding, Misfortune...) are not touched.
 *
 * Its neighbours: combat/Seize (take the good ones, for a while), combat/Rewind (put back what was). Server only.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class EffectSwap {

    /** What changed sides: copies, as they landed on the other one. */
    public record Swapped(List<MobEffectInstance> toFirst, List<MobEffectInstance> toSecond) {
        public boolean isEmpty() {
            return toFirst.isEmpty() && toSecond.isEmpty();
        }
    }

    private static final Swapped NOTHING = new Swapped(List.of(), List.of());

    private EffectSwap() {}

    /** The effects on it that a swap could move (the live ones, not copies). */
    public static List<MobEffectInstance> movable(LivingEntity one) {
        List<MobEffectInstance> all = new ArrayList<>();
        for (MobEffectInstance effect : one.getActiveEffects()) if (!effect.isInfiniteDuration() && !effect.isAmbient()) all.add(effect);
        return all;
    }

    /**
     * What is on each goes over to the other. 'share' of what could move does, on each side, rounded: 1 all of it, 0.5 half, which
     * of them is chance. Nothing happens to the dead or the same one twice.
     */
    public static Swapped swap(LivingEntity first, LivingEntity second, float share) {
        if (first == second || first.level().isClientSide() || !first.isAlive() || !second.isAlive() || share <= 0) return NOTHING;
        if (net.lukario.circleofinevitability.status.Ties.refuses(first, second) || net.lukario.circleofinevitability.status.Ties.refuses(second, first)) return NOTHING;
        float firstHearts = first.getAbsorptionAmount(), secondHearts = second.getAbsorptionAmount();
        boolean firstSpared = SparingWither.isOn(first), secondSpared = SparingWither.isOn(second);
        List<MobEffectInstance> ofFirst = takeOff(first, share), ofSecond = takeOff(second, share);
        List<MobEffectInstance> toSecond = put(ofFirst, second, first, firstHearts, firstSpared);
        List<MobEffectInstance> toFirst = put(ofSecond, first, second, secondHearts, secondSpared);
        return new Swapped(toFirst, toSecond);
    }

    /** Takes a share of them off, and returns copies of those that did come off. */
    private static List<MobEffectInstance> takeOff(LivingEntity one, float share) {
        List<MobEffectInstance> all = movable(one);
        int most = Math.round(all.size() * Math.min(1f, share));
        if (most < all.size()) for (int i = all.size() - 1; i > 0; i--) Collections.swap(all, i, one.getRandom().nextInt(i + 1));
        List<MobEffectInstance> off = new ArrayList<>();
        for (MobEffectInstance effect : List.copyOf(all.subList(0, most))) {
            MobEffectInstance copy = new MobEffectInstance(effect);
            if (one.removeEffect(effect.getEffect())) off.add(copy);
        }
        return off;
    }

    /** Puts them on 'to'; what does not take goes back to 'from'. hearts: the golden ones 'from' had. spared: its Wither was a sparing one, and comes back as one. Returns what took. */
    private static List<MobEffectInstance> put(List<MobEffectInstance> effects, LivingEntity to, LivingEntity from, float hearts, boolean spared) {
        List<MobEffectInstance> landed = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            boolean golden = effect.getEffect() == MobEffects.ABSORPTION;
            float had = to.getAbsorptionAmount();
            LivingEntity on = to;
            if (EffectDuration.add(to, new MobEffectInstance(effect))) landed.add(effect);
            else {
                on = from;
                had = from.getAbsorptionAmount();
                if (spared && effect.is(MobEffects.WITHER)) SparingWither.apply(from, effect.getDuration(), effect.getAmplifier());
                else from.addEffect(new MobEffectInstance(effect));
            }
            if (golden) on.setAbsorptionAmount(Math.min(on.getAbsorptionAmount(), Math.max(had, hearts)));
        }
        return landed;
    }
}
