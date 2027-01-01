package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * How far apart two beings stand in Sequence, for powers that should bite harder on the weak and be resisted by the
 * strong (the Mist Sphere's deals and Words of Order; luka, 2026-12-21: "higher the sequence difference better the terms
 * i get, and less they can resist").
 *
 *   int gap = SequenceGap.of(player, mob);   // > 0: the player is the stronger (lower-numbered) Sequence
 *   double x = SequenceGap.scale(gap);       // 1 at an even gap, more when ahead, less when behind
 *
 * Sequences run 9 (weakest) to 0 (strongest). Anyone with no Sequence (a plain mob, a player with no Pathway) counts as
 * NO_PATHWAY (10, one below the weakest Beyonder). gap = their Sequence - yours: a Sequence 5 player against a plain
 * zombie is +5, against a Sequence 3 Beyonder -2.
 *
 * scale(gap) = 1 + PER_SEQUENCE x gap, kept within MIN_SCALE..MAX_SCALE. The numbers are plain statics so a Uniqueness
 * can tune them in one place.
 *
 * Built on scale (part A, the deals):
 *   SequenceGap.longer(200, gap)        // a duration or count scaled by the gap (never below 1 if base was 1+)
 *   SequenceGap.cheaper(price, gap)     // a price or cost that falls as you stand higher (base / scale)
 *   SequenceGap.odds(.2, gap)           // THEIR chance (resist, refuse, swindle): base / scale, 0..1
 *   SequenceGap.resists(random, .2, gap)
 *   SequenceGap.chance(.25, gap)        // YOUR chance (land, bind): base x scale, 0..1
 *   SequenceGap.label(gap)              // "3 Sequences above" / "level" / "2 Sequences below"
 *
 * Where the two great gaps of the Pathways should count (between Sequence 5 and 4, and between 1 and 0), weigh the steps:
 *   SequenceGap.weighted(7, 5)          // -2: two steps behind, as with of
 *   SequenceGap.weighted(4, 5)          // +3: one step ahead, and it weighs BIG_STEP (the Spirit Forge, SmithHelp)
 *
 * (Stub written by Chaos Mist round 2 part C; part A added the helpers built on scale.)
 */
public final class SequenceGap {

    /** The Sequence of anyone who has none: one below the weakest Beyonder. */
    public static int NO_PATHWAY = 10;
    /** scale: this much more per Sequence ahead (less per Sequence behind)... */
    public static double PER_SEQUENCE = .15;
    /** ...never under this... */
    public static double MIN_SCALE = .4;
    /** ...nor over this. */
    public static double MAX_SCALE = 2;
    /** weighted: what the step from Sequence 5 to 4 and the one from 1 to 0 count for. Every other step is 1. */
    public static double BIG_STEP = 3;

    private SequenceGap() {}

    /** The Sequence of 'who': a player's (NO_PATHWAY with no Pathway), a Beyonder mob's, else NO_PATHWAY. */
    public static int sequenceOf(@Nullable LivingEntity who) {
        int own = ownSequenceOf(who);
        if (who == null || !Timers.active(who, LEVELLED)) return own;
        return Math.max(own, who.getPersistentData().getIntOr(LEVELLED_TO, own));
    }

    private static final String LEVELLED = "sequence_gap_levelled", LEVELLED_TO = "circle_of_inevitability_levelled_to";

    /** For 'ticks' it counts as no stronger than this Sequence (what it can cast does not change). */
    public static void level(LivingEntity who, int sequence, int ticks) {
        who.getPersistentData().putInt(LEVELLED_TO, sequence);
        Timers.start(who, LEVELLED, ticks);
    }

    /** For 'ticks' it counts as this many Sequences weaker than it is. Again and again does not add up: the greater one stays. */
    public static void lower(LivingEntity who, int by, int ticks) {
        level(who, Math.min(NO_PATHWAY, Math.max(ownSequenceOf(who) + by, sequenceOf(who))), ticks);
    }

    private static int ownSequenceOf(@Nullable LivingEntity who) {
        if (who instanceof Player player) {
            String pathway = SoulCore.getPathway(player);
            if (pathway == null || pathway.isEmpty() || pathway.equalsIgnoreCase("none")) return NO_PATHWAY;
            return SoulCore.getSequence(player);
        }
        if (who == null) return NO_PATHWAY;
        int own = BeyonderMobs.sequence(who);
        return own < 0 ? NO_PATHWAY : own;
    }

    /** Their Sequence minus yours: > 0 when 'you' are the stronger, < 0 when 'them' is. */
    public static int of(@Nullable LivingEntity you, @Nullable LivingEntity them) {
        return sequenceOf(them) - sequenceOf(you);
    }

    /** How high a Sequence stands when each step has its weight: 9 is 0, 5 is 4, 4 is 7, 1 is 10 and 0 is 13. Weaker than 9 is below 0. */
    public static double height(int sequence) {
        return 9 - sequence + (sequence <= 4 ? BIG_STEP - 1 : 0) + (sequence <= 0 ? BIG_STEP - 1 : 0);
    }

    /** How far apart two Sequences are in weighted steps: > 0 when yours is the stronger. */
    public static double weighted(int yours, int theirs) { return height(yours) - height(theirs); }

    /** A strength multiplier for this gap: 1 even, up to MAX_SCALE ahead, down to MIN_SCALE behind. */
    public static double scale(int gap) {
        return Math.clamp(1 + PER_SEQUENCE * gap, MIN_SCALE, MAX_SCALE);
    }

    /** scale(gap) with a curve of your own: 1 + perSequence x gap, kept within min..max. */
    public static double scale(int gap, double perSequence, double min, double max) {
        return Math.clamp(1 + perSequence * gap, min, max);
    }

    /** True when 'them' is a higher (stronger) Sequence than 'you'. */
    public static boolean stronger(@Nullable LivingEntity them, @Nullable LivingEntity you) {
        return of(you, them) < 0;
    }

    /** 1 / scale(gap): for what should shrink as you stand higher (a cost, a cooldown, their odds). */
    public static double inverse(int gap) {
        return 1 / scale(gap);
    }

    /** A duration or count (ticks, hearts, how many) scaled by the gap, rounded; never below 1 if base was 1 or more. */
    public static int longer(int base, int gap) {
        if (base <= 0) return base;
        return Math.max(1, (int) Math.round(base * scale(gap)));
    }

    /** A price or cost that falls as the gap grows: base / scale(gap), never below 0. */
    public static double cheaper(double base, int gap) {
        return Math.max(0, base * inverse(gap));
    }

    /** THEIR chance (to resist, refuse, swindle), smaller when you stand higher: base / scale(gap), within 0..1. */
    public static double odds(double base, int gap) {
        return Math.clamp(base * inverse(gap), 0, 1);
    }

    /** Rolls odds(base, gap): true when they resist. */
    public static boolean resists(RandomSource random, double base, int gap) {
        return random.nextDouble() < odds(base, gap);
    }

    /** YOUR chance (to land, to bind), bigger when you stand higher: base x scale(gap), within 0..1. */
    public static double chance(double base, int gap) {
        return Math.clamp(base * scale(gap), 0, 1);
    }

    /** "3 Sequences above", "1 Sequence above", "level", "2 Sequences below": the first side's standing, for a HUD or ledger. */
    public static String label(int gap) {
        if (gap == 0) return "level";
        int n = Math.abs(gap);
        return n + (n == 1 ? " Sequence " : " Sequences ") + (gap > 0 ? "above" : "below");
    }
}
