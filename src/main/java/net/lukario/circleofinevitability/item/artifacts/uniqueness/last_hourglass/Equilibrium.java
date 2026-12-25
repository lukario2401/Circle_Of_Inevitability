package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawEnd;
import net.lukario.circleofinevitability.combat.HealthDrop;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Equilibrium (part 5): when a blow takes you below EQUILIBRIUM_BELOW of your health, your health evens out with the
 * enemies within EQUILIBRIUM_RADIUS: you rise to the share you all have on average, and whoever has more comes down to
 * it. Once every EQUILIBRIUM_EVERY_SECONDS. It is the Pathway's own Equilibrium (SecondLawEnd.evenOut), one way only:
 *
 *  - It kills nobody, a boss gives 8% of its max health at most, and a higher Sequence than yours gives less.
 *  - Enemies below the average stay as they are: evenOut gives only to you, One Way or not. You never lose by it.
 *  - What comes to you is not healing but moved health (Healing.transfer): downside 1, the unsealed ban on healing,
 *    Rot and One Way have no say in it.
 *  - If it would not raise you by EQUILIBRIUM_LEAST, it is not spent: it waits, and looks again each second as long as
 *    you are still below.
 *  - Dormant, everyone goes half the way.
 *
 * Great Equilibrium (unsealed): in the same moment your good effects are evened out too. If an enemy near has more of
 * them than you, you get as many of theirs as you are short of (they keep them), capped in level and time.
 *
 * The wait between two and whether it is still owed are kept in the uniqueness's saved state, so a relog changes nothing.
 */
public final class Equilibrium implements UniquenessBoon {
    /** Saved state: when it is ready again, and that a blow has taken them below and it has not helped yet. */
    static final String READY = "equilibrium_ready", OWED = "equilibrium_owed";

    /** The boon on the glass: the tooltip line, and once a second the one that waits. */
    public static final Equilibrium BOON = new Equilibrium();
    private static boolean connected;

    private Equilibrium() {}

    /** Joins it to the blows (HourglassWiring, once). */
    static synchronized void connect() {
        if (connected) return;
        connected = true;
        HealthDrop.below(HourglassTuning.EQUILIBRIUM_BELOW, (victim, source, attacker) -> {
            if (victim instanceof ServerPlayer player && LastHourglass.carries(player)) dropped(wielder(player));
        });
    }

    private static Wielder wielder(ServerPlayer player) {
        return LastHourglass.UNIQUENESS.wielder(player.level(), player, LastHourglass.stack(player));
    }

    /** A blow has just taken them below: now, or as soon as it helps. */
    static void dropped(Wielder w) {
        w.state().putBoolean(OWED, true);
        tryNow(w);
    }

    static boolean isBelow(ServerPlayer player) {
        return player.getHealth() < player.getMaxHealth() * HourglassTuning.EQUILIBRIUM_BELOW;
    }

    /** Ticks until it can come again (0: ready). */
    public static int waits(ServerPlayer player) {
        return LastHourglass.carries(player) ? wielder(player).cooldownLeft(READY) : 0;
    }

    @Override
    public Component describe() {
        return Component.literal("Equilibrium: when a blow takes you below " + Math.round(HourglassTuning.EQUILIBRIUM_BELOW * 100)
                + "% health, your health evens out with the enemies around you. Every " + HourglassTuning.EQUILIBRIUM_EVERY_SECONDS + " s.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.state().getBooleanOr(OWED, false)) return;
        if (!w.player().isAlive() || !isBelow(w.player())) w.state().remove(OWED);
        else tryNow(w);
    }

    /** It happens if it is ready and would raise them. True if it did. */
    static boolean tryNow(Wielder w) {
        ServerPlayer player = w.player();
        float power = LastHourglass.power(player);
        if (power <= 0f || !player.isAlive() || player.isSpectator() || !isBelow(player) || !w.isReady(READY)) return false;
        List<LivingEntity> foes = HourglassFoes.near(player, HourglassTuning.EQUILIBRIUM_RADIUS);
        if (!SecondLawEnd.evenOut(player, w.level(), foes, power, foe -> gives(player, foe), HourglassTuning.EQUILIBRIUM_LEAST * power, HourglassTuning.EQUILIBRIUM_TICKS)) return false;
        w.cooldown(READY, HourglassTuning.EQUILIBRIUM_EVERY_SECONDS * 20);
        boolean great = LastHourglass.unsealed(player);
        if (great) evenEffects(player, foes, power);
        HourglassFx.equilibrium(player, foes, great);
        return true;
    }

    /** How much of its part a foe gives: all of it, but less the further it stands above them in Sequence. */
    private static double gives(ServerPlayer player, LivingEntity foe) {
        return Math.min(1, SequenceGap.scale(SequenceGap.of(player, foe)));
    }

    // =========================
    // Great Equilibrium
    // =========================

    /** The good effects on someone now. */
    static List<MobEffectInstance> goodEffects(LivingEntity one) {
        List<MobEffectInstance> good = new ArrayList<>();
        for (MobEffectInstance effect : one.getActiveEffects()) if (effect.getEffect().value().isBeneficial()) good.add(effect);
        return good;
    }

    /** As many good effects as the one who has the most of them: what they have and the holder has not, the strongest first. Returns how many came. */
    static int evenEffects(ServerPlayer player, List<LivingEntity> foes, float power) {
        LivingEntity richest = richest(foes);
        if (richest == null) return 0;
        List<MobEffectInstance> theirs = goodEffects(richest);
        int missing = theirs.size() - goodEffects(player).size(), came = 0;
        theirs.removeIf(effect -> player.hasEffect(effect.getEffect()));
        theirs.sort(Comparator.comparingInt(MobEffectInstance::getAmplifier).reversed());
        int most = Math.max(20, Math.round(HourglassTuning.GREAT_EFFECT_SECONDS * 20 * power));
        for (MobEffectInstance effect : theirs) {
            if (came >= missing) break;
            int ticks = effect.isInfiniteDuration() ? most : Math.min(most, effect.getDuration());
            if (player.addEffect(new MobEffectInstance(effect.getEffect(), ticks, Math.min(HourglassTuning.GREAT_EFFECT_AMPLIFIER, effect.getAmplifier())))) came++;
        }
        return came;
    }

    private static @Nullable LivingEntity richest(List<LivingEntity> foes) {
        LivingEntity richest = null;
        int most = 0;
        for (LivingEntity foe : foes) {
            int has = goodEffects(foe).size();
            if (has <= most) continue;
            richest = foe;
            most = has;
        }
        return richest;
    }

    /** Great Equilibrium's line. */
    static final class GreatBoon implements UniquenessBoon {
        @Override
        public int minLevel() { return LastHourglass.UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Great Equilibrium: Equilibrium evens out good effects too: yours are never fewer than theirs.");
        }
    }
}
