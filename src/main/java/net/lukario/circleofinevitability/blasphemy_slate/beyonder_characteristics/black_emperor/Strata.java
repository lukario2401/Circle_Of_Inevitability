package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Strata, from Sequence 4: the abilities of the weak do not reach you properly. Plain blows and plain shots always do.
 * Somebody of Sequence 5 or weaker, or three Sequences weaker than you: nothing. Two: a quarter. One: 60%. Each point of your own
 * Disorder takes another 2% off what still gets through.
 *
 *   Strata.reaches(you, caster)      // 0 .. 1: the share of an ability of theirs that reaches you
 */
public final class Strata {

    static final float TWO = .25f, ONE = .6f, PER_POINT = .02f;
    private static final Map<UUID, Long> SHOWN = new HashMap<>();

    private Strata() {}

    static void init() {
        Root.addImmunity((one, what) -> isBeneath(one));
        Fear.addImmunity(Strata::isBeneath);
        Slumber.addImmunity(Strata::isBeneath);
        Root.addDurationScale((one, what) -> share(one));
    }

    public static float reaches(LivingEntity you, LivingEntity caster) {
        if (you == caster || !BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.EARL)) return 1;
        int theirs = SequenceGap.sequenceOf(caster), yours = SequenceGap.sequenceOf(you), below = theirs - yours;
        if (below <= 0) return 1;
        if (theirs >= 5 || below >= 3 || yours == 0) return 0;
        return (below == 2 ? TWO : ONE) * Math.max(0, 1 - PER_POINT * DisorderMeter.of(you));
    }

    /** Whoever is casting at you at this moment, if it is an enemy's cast. */
    private static @Nullable LivingEntity casting(LivingEntity you) {
        WhatHit.Use use = WhatHit.now();
        return use == null || !use.isAbility() || use.caster() == you || !Spells.isEnemy(you, use.caster()) ? null : use.caster();
    }

    /** What is laid on you now is laid on you by a cast of somebody who does not reach you at all. */
    static boolean isBeneath(LivingEntity you) {
        if (WhatHit.now() == null || !BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.EARL)) return false;
        LivingEntity by = casting(you);
        return by != null && reaches(you, by) <= 0;
    }

    private static float share(LivingEntity you) {
        if (WhatHit.now() == null || !BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.EARL)) return 1;
        LivingEntity by = casting(you);
        return by == null ? 1 : reaches(you, by);
    }

    /** The potion effect of an ability from below. */
    static boolean refuses(LivingEntity you, MobEffectInstance effect) { return !effect.getEffect().value().isBeneficial() && isBeneath(you); }

    /** The plates that light up under you, one of three heights: for how little gets through. */
    static void show(LivingEntity you, LivingEntity by, float share, ServerLevel sl) {
        Long last = SHOWN.get(you.getUUID());
        if (last != null && sl.getGameTime() - last < 10) return;
        SHOWN.put(you.getUUID(), sl.getGameTime());
        BlackEmperorFx.at(sl, BlackEmperorFx.still("strata", share <= 0 ? 0 : share < .3f ? 1 : 2, 14), you.position().add(by.position().subtract(you.position()).multiply(1, 0, 1).normalize().scale(1.1)),
                BlackEmperorFx.facing(you, by));
        Spells.sound(sl, you.position(), SoundEvents.DEEPSLATE_TILES_HIT, .8f, .6f);
    }

    static void stops() { SHOWN.clear(); }
}
