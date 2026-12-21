package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.DoublePredicate;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntBiFunction;

/**
 * How the Mist Sphere's Chaos, Uncertainty and Accusation powers of round 2 (part B) weigh a target: through the
 * Sequence gap (SequenceGap, part A's shared helper). A target of a lower Sequence than the holder gives way more, one
 * of a higher Sequence resists more; at a big enough gap the other way it shrugs the power off (scale 0).
 *
 *   MistOdds.gap(player, target)                    // SequenceGap.of: + when the holder is the stronger
 *   MistOdds.scale(player, target)                  // SequenceGap.scale(gap), never below 0
 *   MistOdds.chance(0.2, player, target)            // 20% x scale x the sphere's power (1 held, 0.5 carried), capped
 *   MistOdds.ticks(4, player, target)               // 4 s x scale, clamped to [ODDS_MIN_TIME_SCALE, ODDS_MAX_TIME_SCALE]
 *   MistOdds.roll(chance)                           // the dice (a test fixes them through Hooks.roll)
 *   MistOdds.resists(player, target)                // true when scale is 0: the power never touches it
 *   MistOdds.holds(player)    MistOdds.power(player)    MistOdds.gray(player, 2)
 *
 * Every part B class goes through here (never through SequenceGap or ChaosMist directly), so game tests can fix the gap,
 * the holder and the dice in one place, and a change in how the gap counts touches one file. Numbers: ChaosMistTuning
 * (Round 2 part B, ODDS_*).
 */
public final class MistOdds {
    private MistOdds() {}

    /** Test seams. The join leaves them as they are; game tests swap them and put them back. */
    public static final class Hooks {
        private Hooks() {}

        /** The Sequence gap between holder and target (part A's SequenceGap.of). */
        public static ToIntBiFunction<Player, LivingEntity> gap = SequenceGap::of;
        /** What a gap is worth as a multiplier (part A's SequenceGap.scale). */
        public static IntToDoubleFunction scale = SequenceGap::scale;
        /** True while this player has the Mist Sphere on them (awake or dormant). */
        public static Predicate<ServerPlayer> holds = ChaosMist::carries;
        /** 1 held, 0.5 carried, 0 not on them. */
        public static ToDoubleFunction<Player> power = ChaosMist::power;
        /** Gray for a part B deed (GrayBar.add: times the holder's rate). */
        public static BiConsumer<ServerPlayer, Double> gray = (player, amount) -> GrayBar.add(player, amount);
        /** Decides a roll of this chance (true = it happens). */
        public static DoublePredicate roll = chance -> chance > 0 && ThreadLocalRandom.current().nextDouble() < chance;
    }

    /** The Sequence gap: positive when the holder is of a stronger (lower-numbered) Sequence than the target. */
    public static int gap(Player player, @Nullable LivingEntity target) {
        if (player == null || target == null) return 0;
        return Hooks.gap.applyAsInt(player, target);
    }

    /** The gap as a multiplier on the power's strength, never below 0. */
    public static double scale(Player player, @Nullable LivingEntity target) {
        return Math.max(0, Hooks.scale.applyAsDouble(gap(player, target)));
    }

    /** True when the target is so far above the holder that the power never touches it. */
    public static boolean resists(Player player, @Nullable LivingEntity target) {
        return scale(player, target) <= 0;
    }

    /** base x scale x power, never above ODDS_CHANCE_CAP. */
    public static double chance(double base, Player player, @Nullable LivingEntity target) {
        double c = base * scale(player, target) * power(player);
        return Math.clamp(c, 0, Math.max(0, ChaosMistTuning.ODDS_CHANCE_CAP));
    }

    /** A time in ticks: 'seconds' x scale, the scale held between ODDS_MIN_TIME_SCALE and ODDS_MAX_TIME_SCALE. 0 if it resists. */
    public static int ticks(double seconds, Player player, @Nullable LivingEntity target) {
        double s = scale(player, target);
        if (s <= 0 || seconds <= 0) return 0;
        s = Math.clamp(s, ChaosMistTuning.ODDS_MIN_TIME_SCALE, Math.max(ChaosMistTuning.ODDS_MIN_TIME_SCALE, ChaosMistTuning.ODDS_MAX_TIME_SCALE));
        return Math.max(1, (int) Math.round(seconds * 20 * s));
    }

    /** An amount (damage, a share) x scale, the scale held at most ODDS_MAX_TIME_SCALE. */
    public static double amount(double base, Player player, @Nullable LivingEntity target) {
        return base * Math.min(scale(player, target), Math.max(0, ChaosMistTuning.ODDS_MAX_TIME_SCALE));
    }

    public static boolean roll(double chance) {
        return Hooks.roll.test(chance);
    }

    public static boolean holds(@Nullable Player player) {
        return player instanceof ServerPlayer sp && Hooks.holds.test(sp);
    }

    public static double power(@Nullable Player player) {
        return player == null ? 0 : Hooks.power.applyAsDouble(player);
    }

    static void gray(ServerPlayer player, double amount) {
        if (player != null && amount > 0) Hooks.gray.accept(player, amount);
    }
}
