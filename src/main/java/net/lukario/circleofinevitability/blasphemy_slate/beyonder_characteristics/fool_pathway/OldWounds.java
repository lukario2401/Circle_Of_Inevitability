package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wounds;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** Old Wounds: whatever the target has suffered lately (combat/Wounds) opens again, on top of a blow of its own. One more thing a wound remembers: a line in AGAIN. */
final class OldWounds {

    static final double REACH = 32;
    static final int LATELY = 400, AGAIN_TICKS = 100;

    interface Again { void hurts(LivingEntity you, LivingEntity target); }
    /** From Sequence 2 on the wound remembers how it was made. */
    static final Map<Wounds.Kind, Again> AGAIN = new EnumMap<>(Wounds.Kind.class);

    static {
        AGAIN.put(Wounds.Kind.BURN, (you, target) -> target.igniteForSeconds(AGAIN_TICKS / 20f));
        AGAIN.put(Wounds.Kind.POISON, (you, target) -> target.addEffect(new MobEffectInstance(MobEffects.POISON, AGAIN_TICKS, 1), you));
        AGAIN.put(Wounds.Kind.FROST, (you, target) -> Tempo.apply(target, "fool_old_frost", .67, AGAIN_TICKS));
        AGAIN.put(Wounds.Kind.FALL, (you, target) -> {
            int ticks = FoolPathway.hold(you, target, "broken_leg", 3, 60);
            if (ticks <= 0) return;
            Tempo.apply(target, "fool_broken_leg", .4, ticks);
            Root.applyOwned(target, "fool_broken_leg", ticks, Set.of(RootRestriction.JUMP));
        });
    }

    private OldWounds() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FoolPathway.grownReach(player, 3, REACH));
        if (target == null) return FoolPathway.refuse(player, "Look at an enemy");
        opens(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    /** What counts of what they have suffered: what has not healed, and at Sequence 0 everything since the fight began. */
    static float counts(LivingEntity one, int sequence) {
        return sequence == 0 ? Math.max(Wounds.sinceFightBegan(one), Wounds.suffered(one, LATELY)) : Math.min(Wounds.suffered(one, LATELY), one.getMaxHealth() - one.getHealth());
    }

    static float opensFor(LivingEntity one, int sequence) {
        float first = FoolGrowth.WOUNDS.floatAt(sequence);
        return Math.min(first * 2, counts(one, sequence) * FoolGrowth.WOUNDS_SHARE.floatAt(sequence));
    }

    static void opens(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = FoolPathway.sequenceOf(you);
        LivingEntity whose = target;
        // from Sequence 1 on the wounds of whoever has suffered most open on this one
        if (sequence <= 1) for (LivingEntity one : FoolPathway.foes(you, sl, target.position(), REACH)) if (counts(one, sequence) > counts(whose, sequence)) whose = one;
        if (whose != target) HistoryFx.woundsSeen(Eyes.all(sl), whose, HistoryFx.WOUNDS_OPEN * 2, FoolPathway.tag("wounds_given", whose));
        HistoryFx.oldWounds(Eyes.all(sl), target);
        LivingEntity from = whose;
        Later.run(sl, HistoryFx.WOUNDS_OPEN, () -> {
            if (!you.isAlive() || !target.isAlive() || target.level() != sl) return;
            float more = opensFor(from, sequence);
            Set<Wounds.Kind> kinds = Wounds.kinds(from, sequence == 0 ? Wounds.KEEP : LATELY);
            FoolPathway.strike(you, target, FoolGrowth.WOUNDS.floatAt(sequence) + more, FoolPathway.How.PLAIN);
            if (sequence <= 2 && target.isAlive()) for (Wounds.Kind kind : kinds) if (AGAIN.get(kind) instanceof Again again) again.hurts(you, target);
        });
    }
}
