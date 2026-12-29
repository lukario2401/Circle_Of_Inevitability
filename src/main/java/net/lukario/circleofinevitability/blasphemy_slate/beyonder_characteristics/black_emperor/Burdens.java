package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Everything bad that can be laid on somebody and goes over to somebody else (Wrong Address).
 *
 * One more, once, in a static block:
 *
 *   Burdens.add("my curse", MyCurse::isOn, (from, to, you) -> { MyCurse.lay(to, you, MyCurse.ticksLeft(from)); MyCurse.lift(from); });
 */
public final class Burdens {

    /** Takes it off 'from' and lays it on 'to'. 'you': whose doing it is now. */
    @FunctionalInterface
    public interface Move {
        void move(LivingEntity from, LivingEntity to, LivingEntity you);
    }

    private record Burden(String name, Predicate<LivingEntity> isOn, Move move) {}

    private static final List<Burden> ALL = new ArrayList<>();

    public static void add(String name, Predicate<LivingEntity> isOn, Move move) { ALL.add(new Burden(name, isOn, move)); }

    static {
        // whoever sits in a head and whoever sleeps first: what they hold in place goes with them
        add("whoever sat in your head", Parasite::isHost, (from, to, you) -> Parasite.moveOn(from, to));
        add("sleep", Slumber::isAsleep, (from, to, you) -> {
            int ticks = Slumber.ticksLeft(from);
            Slumber.Kind kind = Slumber.kind(from);
            Slumber.wake(from);
            Slumber.put(to, held(to, ticks), kind == Slumber.Kind.ETERNAL ? Slumber.Kind.DEEP : kind);
        });
        add("ice", Freeze::isFrozen, (from, to, you) -> {
            int ticks = Freeze.ticksLeft(from);
            Freeze.thaw(from);
            Freeze.apply(to, held(to, ticks));
        });
        add("a hold", Root::isRooted, (from, to, you) -> {
            Map<RootRestriction, Integer> holds = new EnumMap<>(RootRestriction.class);
            for (RootRestriction one : RootRestriction.values()) if (Root.ticksLeft(from, one) > 0) holds.put(one, Root.ticksLeft(from, one));
            Root.remove(from);
            holds.forEach((one, ticks) -> Root.apply(to, held(to, ticks), one));
        });
        add("fear", Fear::isAfraid, (from, to, you) -> {
            int ticks = Fear.ticksLeft(from);
            Fear.end(from);
            Fear.apply(to, you, held(to, ticks));
        });
        add("a taunt", Taunt::isTaunted, (from, to, you) -> {
            int ticks = Taunt.ticksLeft(from);
            LivingEntity at = Taunt.targetOf(from);
            Taunt.remove(from);
            if (at != null && at != to) Taunt.apply(to, at, ticks);
        });
        add("an open wound", Bleeding::isBleeding, (from, to, you) -> {
            int ticks = Bleeding.ticksLeft(from);
            float each = Bleeding.perSecond(from);
            Bleeding.remove(from);
            Bleeding.apply(to, you, ticks, each);
        });
        add("corrosion", Corrosion::isCorroding, (from, to, you) -> {
            float each = Corrosion.perSecond(from);
            Corrosion.remove(from);
            Corrosion.apply(to, you, each, 0, 200);
        });
        add("rot", Decay::isDecaying, (from, to, you) -> {
            int ticks = Decay.ticksLeft(from);
            float depth = Decay.depth(from);
            Decay.cure(from);
            Decay.apply(to, ticks, depth);
        });
        add("blindness", Blind::isBlind, (from, to, you) -> {
            int ticks = Blind.ticksLeft(from);
            Blind.remove(from);
            Blind.apply(to, ticks);
        });
        add("ill luck", one -> Misfortune.level(one) > 0, (from, to, you) -> {
            int level = Misfortune.level(from), ticks = Misfortune.ticksLeft(from);
            Misfortune.clear(from);
            Misfortune.add(to, you, level, level, Math.max(20, ticks));
        });
        add("a wound that does not heal", NoHeal::isApplied, (from, to, you) -> {
            int ticks = NoHeal.ticksLeft(from);
            NoHeal.remove(from);
            NoHeal.apply(to, ticks);
        });
        add("fire", one -> one.getRemainingFireTicks() > 0, (from, to, you) -> {
            to.setRemainingFireTicks(Math.max(to.getRemainingFireTicks(), Math.max(60, from.getRemainingFireTicks())));
            from.clearFire();
        });
        add("poison and sickness", one -> !Spells.harmfulEffects(one).isEmpty(), (from, to, you) -> {
            for (MobEffectInstance effect : Spells.harmfulEffects(from)) {
                from.removeEffect(effect.getEffect());
                to.addEffect(new MobEffectInstance(effect), you);
            }
        });
    }

    private Burdens() {}

    private static int held(LivingEntity to, int ticks) { return Spells.holdLength(to, Math.max(1, ticks)); }

    public static boolean any(LivingEntity one) {
        for (Burden burden : ALL) if (burden.isOn.test(one)) return true;
        return false;
    }

    /** All of it goes over. What it was, in words. */
    static List<String> pass(LivingEntity from, LivingEntity to, LivingEntity you) {
        List<String> passed = new ArrayList<>();
        for (Burden burden : ALL) if (burden.isOn.test(from)) {
            burden.move.move(from, to, you);
            passed.add(burden.name);
        }
        return passed;
    }
}
